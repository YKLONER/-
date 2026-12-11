package app.iosdialer

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.CallLog
import android.provider.ContactsContract
import android.telecom.TelecomManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.iosdialer.data.CallLogRepository
import app.iosdialer.data.CallRecord
import app.iosdialer.data.Contact
import app.iosdialer.data.ContactsRepository
import app.iosdialer.data.PhoneRegion
import app.iosdialer.data.Pinyin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

enum class Tab { Recents, Contacts, Keypad, Search, Settings }

/** 最近通话列表的一行：按日期分组，组内是系统通话记录。 */
sealed class RecentsItem {
    data class Header(val date: LocalDate, val label: String) : RecentsItem()
    data class Entry(
        val record: CallRecord,
        val title: String,
        val number: String,
        val subtitle: String?,
        val timeLabel: String,
        /** 第二行详情：时长（1秒钟 / 3分钟）或状态（已取消 / 未接）。 */
        val detail: String = "",
    ) : RecentsItem() {
        /** 号码归属地 / 运营商；只作为行的次要说明，不再单独画背景块。 */
        val regionLabel: String? get() = subtitle
    }
}

class PhoneViewModel(app: Application) : AndroidViewModel(app) {

    private val callLogRepo = CallLogRepository(app)
    private val contactsRepo = ContactsRepository(app)
    private val prefs = app.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /**
     * 液态玻璃强度：0f..1f，映射到源码 GlassAppearance.glassDiffusion。
     * 0 = 最清透（Clear），0.5 = 系统默认，1 = 最磨砂（Tinted）。
     */
    val glassDiffusion = MutableStateFlow(
        (prefs.getInt("glass_diffusion", 50)).coerceIn(0, 100) / 100f,
    )
    fun setGlassDiffusion(v: Float) {
        val next = v.coerceIn(0f, 1f)
        glassDiffusion.value = next
        prefs.edit().putInt("glass_diffusion", (next * 100).roundToInt()).apply()
    }

    /** 液态玻璃折射开关：关掉只保留模糊，用于低端机或省电。 */
    val liquidGlassEnabled = MutableStateFlow(prefs.getBoolean("liquid_glass", true))
    fun setLiquidGlassEnabled(v: Boolean) {
        liquidGlassEnabled.value = v
        prefs.edit().putBoolean("liquid_glass", v).apply()
    }

    /** 字体缩放：0.8f..1.4f，作用于全局 fontScale，持久化保存。 */
    val fontScale = MutableStateFlow(prefs.getFloat("font_scale", 1f).coerceIn(0.8f, 1.4f))
    fun setFontScale(v: Float) {
        val next = v.coerceIn(0.8f, 1.4f)
        fontScale.value = next
        prefs.edit().putFloat("font_scale", next).apply()
    }

    /** 外观：0=跟随系统，1=始终浅色，2=始终深色。应用内切换，持久化保存。 */
    val darkMode = MutableStateFlow(prefs.getInt("dark_mode", 0))
    fun setDarkMode(v: Int) {
        darkMode.value = v
        prefs.edit().putInt("dark_mode", v).apply()
    }

    /** 全局搜索页的输入与结果；通话记录点击后打开的详情条目。 */
    val globalQuery = MutableStateFlow("")
    val detailEntry = MutableStateFlow<RecentsItem.Entry?>(null)

    val permissions = MutableStateFlow<Set<String>>(emptySet())
    fun hasPermission(p: String) = p in permissions.value

    /** 由 MainActivity 注入：弹出系统权限请求 / 申请默认电话应用角色。 */
    var askPermissions: (() -> Unit)? = null
    var becomeDefaultDialerAction: (() -> Unit)? = null
    fun requestPermissions() { askPermissions?.invoke() }
    fun becomeDefaultDialer() { becomeDefaultDialerAction?.invoke() }

    val tab = MutableStateFlow(Tab.Recents)
    /** 最近通话筛选：0=所有, 1=未接来电。放进 ViewModel 避免 retained tab 缓存导致 UI 不刷新。 */
    val recentsFilter = MutableStateFlow(0)
    val number = MutableStateFlow("")
    val editing = MutableStateFlow(false)
    val searchQuery = MutableStateFlow("")
    val expandedContact = MutableStateFlow<Long?>(null)

    val isDefaultDialer = MutableStateFlow(checkDefaultDialer(app))
    fun refreshDefaultDialer() { isDefaultDialer.value = checkDefaultDialer(getApplication()) }

    private val allContacts = MutableStateFlow<List<Contact>>(emptyList())

    /** 号码归属地缓存：解析在后台线程做，解析完成后触发一次列表重建。 */
    // 必须是线程安全普通 Map：buildRecents 在 flowOn(IO) 的后台线程读取，
    // Compose 的 mutableStateMapOf 跨线程访问会抛异常，导致 recents 流中断、首页永远空。
    private val regionCache = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val regionPending: MutableSet<String> =
        java.util.Collections.newSetFromMap(java.util.concurrent.ConcurrentHashMap<String, Boolean>())
    private val regionRevision = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val rawLog = permissions.flatMapLatest { granted ->
        val can = Manifest.permission.READ_CALL_LOG in granted
        if (!can) flowOf(emptyList<CallRecord>()) else callLogRepo.observe()
    }

    /**
     * 通话记录是否已经出过第一次结果。
     * 冷启动时数据还在 IO 线程查，界面不能先显示「没有最近通话」再跳成列表——
     * 那看起来像闪了一下空页。有这条标记就能区分「还没查完」和「确实没有」。
     */
    val recentsReady = MutableStateFlow(false)

    // 联系人索引异步加载完成后也要重建最近列表（把姓名补上），所以把 allContacts 一起 combine。
    // 整条链切到 IO：通话记录的 ContentResolver 查询与姓名解析都不再占主线程。
    val recents: StateFlow<List<RecentsItem>> = combine(rawLog, permissions, allContacts, regionRevision) { list, granted, contacts, _rev ->
        Triple(list, granted, contacts)
    }
        .map { (list, granted, contacts) ->
            // 只有在真正拿到 READ_CALL_LOG 权限之后的结果才算「就绪」。
            // 否则权限还没到位时的空列表会让界面误判成「确实没有记录」。
            if (Manifest.permission.READ_CALL_LOG in granted) recentsReady.value = true
            try {
                val result = buildRecents(list, granted, contacts)
                result
            } catch (e: Throwable) {
                // 决定性兜底：buildRecents 任何异常都不能让首页空白。
                android.util.Log.e("DialerCallLog", "buildRecents FAILED", e)
                val zone = java.time.ZoneId.systemDefault()
                val today = java.time.LocalDate.now(zone)
                list.map { r ->
                    val num = formatNumber(r.number)
                    RecentsItem.Entry(
                        r, num, num, null,
                        timeLabel(r.date, java.time.Instant.ofEpochMilli(r.date).atZone(zone).toLocalDate(), today, zone),
                    )
                }
            }
        }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val contacts: StateFlow<List<Contact>> = combine(allContacts, searchQuery) { list, q ->
        val query = q.trim()
        if (query.isEmpty()) list
        else {
            val digits = ContactsRepository.digits(query)
            list.filter { c ->
                c.name.contains(query, ignoreCase = true) ||
                    (digits.isNotEmpty() && c.numbers.any { ContactsRepository.digits(it.number).contains(digits) })
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * 拨号盘输入时匹配的通讯录联系人：号码包含，或英文名按 T9 数字匹配。
     *
     * 关键：整条链必须切到 Default 线程。
     * 之前它跑在 viewModelScope（Main）上——第一次输入数字时会在这里做两件重活：
     *   1) 触发 ICU「Han-Latin」转写器首次初始化（加载系统字典，几十到上百毫秒）
     *   2) 对整本通讯录逐条算 Pinyin.t9
     * 这两件事压在主线程上，就是「第一次输入顿一下、之后就正常」的原因（结果已被缓存）。
     */
    val dialpadMatches: StateFlow<List<Pair<Contact, String>>> =
        combine(allContacts, number, permissions) { list, num, granted ->
            Triple(list, num, granted)
        }
            .map { (list, num, granted) ->
                val digits = ContactsRepository.digits(num)
                if (digits.isEmpty() || Manifest.permission.READ_CONTACTS !in granted) emptyList()
                else list.mapNotNull { c ->
                    val hit = c.numbers.firstOrNull { ContactsRepository.digits(it.number).contains(digits) }
                    when {
                        hit != null -> c to hit.number
                        // 中文走拼音首字母（Han-Latin 转写），英文直接 T9 映射。
                        Pinyin.t9(c.name).startsWith(digits) -> c.numbers.firstOrNull()?.let { c to it.number }
                        else -> null
                    }
                }.take(8)
            }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** 全局搜索：同时匹配通讯录（姓名 / 号码）与最近通话（标题 / 号码）。 */
    val searchContacts: StateFlow<List<Contact>> = combine(allContacts, globalQuery) { list, q ->
        val query = q.trim()
        if (query.isEmpty()) emptyList()
        else {
            val digits = ContactsRepository.digits(query)
            list.filter { c ->
                c.name.contains(query, ignoreCase = true) ||
                    (digits.isNotEmpty() && c.numbers.any { ContactsRepository.digits(it.number).contains(digits) })
            }.take(30)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val searchRecents: StateFlow<List<RecentsItem.Entry>> = combine(recents, globalQuery) { items, q ->
        val query = q.trim()
        if (query.isEmpty()) emptyList()
        else {
            val digits = ContactsRepository.digits(query)
            items.filterIsInstance<RecentsItem.Entry>().filter { e ->
                e.title.contains(query, ignoreCase = true) ||
                    e.number.contains(query, ignoreCase = true) ||
                    (digits.isNotEmpty() && ContactsRepository.digits(e.number).contains(digits))
            }.take(30)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            permissions.collect { granted ->
                if (Manifest.permission.READ_CONTACTS in granted && allContacts.value.isEmpty()) {
                    val loaded = runCatching { contactsRepo.all() }.getOrDefault(emptyList())
                    allContacts.value = loaded
                    // 通讯录一到手就在后台把整本名字的 T9 预先算好并缓存，
                    // 键盘页第一次输入数字时就不用再现场转写（这是「第一次顿一下」的另一半原因）。
                    withContext(Dispatchers.Default) {
                        runCatching { loaded.forEach { Pinyin.t9(it.name) } }
                    }
                }
            }
        }
        // 归属地解析很重（libphonenumber 离线库首次初始化 + geocoder/carrier），
        // 全程在 Dispatchers.Default 上做，不占主线程；但也不该等 3 秒才填——
        // 首屏那几十行空着归属地看起来就是「没加载完」。
        // 现在只等首帧（约 400ms）就开始，并覆盖首屏可见的行数（16 条），
        // 行高已经提前占位，文字是原地填入，不会有跳动。
        // 预热拼音转写器：ICU 的「Han-Latin」首次初始化要加载系统字典，
        // 放在后台空闲时先做掉，键盘页第一次输入就不会因为初始化而卡一下。
        viewModelScope.launch(Dispatchers.Default) {
            runCatching { Pinyin.t9("张") }
        }
        viewModelScope.launch(Dispatchers.Default) {
            kotlinx.coroutines.delay(400)
            rawLog.collect { list ->
                warmRegions(list.take(16).map { it.number })
                // 首屏之后的行在后台继续补齐，避免滚动时看到大片空白。
                list.drop(16).take(64).let { rest -> warmRegions(rest.map { it.number }) }
            }
        }
    }

    fun setNumber(v: String) { number.value = v.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }.take(30) }
    fun appendDigit(d: String) { if (number.value.length < 30) number.value = number.value + d }
    fun appendPlus() { if (number.value.isEmpty()) number.value = "+" }
    fun backspace() { number.value = number.value.dropLast(1) }

    private fun buildRecents(list: List<CallRecord>, granted: Set<String>, contacts: List<Contact>): List<RecentsItem> {
        val canReadContacts = Manifest.permission.READ_CONTACTS in granted
        // 一次性把通讯录做成号码索引：只扫描一次，避免原来「每条记录都 all() 全表查询」的 N+1，
        // 那是最近列表要等 5 秒的根因。索引在 IO 线程构建（整条 recents 链已 flowOn(IO)）。
        val byNumber = HashMap<String, String>()
        if (canReadContacts) {
            for (c in contacts) {
                for (n in c.numbers) {
                    val d = ContactsRepository.digits(n.number)
                    if (d.length >= 3 && c.name.isNotBlank() && !byNumber.containsKey(d)) byNumber[d] = c.name
                }
            }
        }
        fun nameFor(number: String): String? {
            val d = ContactsRepository.digits(number)
            return byNumber[d] ?: byNumber[d.takeLast(11)]?.takeIf { d.length > 11 }
        }
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val out = ArrayList<RecentsItem>()
        var lastDate: LocalDate? = null
        for (r in list) {
            if (r.isVoicemail) continue
            val date = Instant.ofEpochMilli(r.date).atZone(zone).toLocalDate()
            if (date != lastDate) {
                out += RecentsItem.Header(date, dateLabel(date, today))
                lastDate = date
            }
            val numberText = formatNumber(r.number)
            val cached = r.cachedName?.takeIf { it.isNotBlank() }
                ?: (if (canReadContacts) nameFor(r.number) else null)
            // 标题始终带号码：有名字时显示「名字  号码」，没名字时只显示号码。
            // 标题只放名字（或没名字时放号码），号码单独放副标题完整显示，避免单行拼接被截断。
            val title = cached ?: numberText
            val region = regionCache[r.number]
            val base = if (cached != null && cached != numberText) {
                if (region != null) "$numberText · $region" else numberText
            } else region
            // 异常记录在最前面加状态注释（未接 / 拒接挂断 …），呼入呼出不加。
            // 骚扰拦截不加：拦截记录的类型已经由红色号码 + 详情页「类型」表达，
            // 之前会变成「骚扰拦截 · 骚扰拦截」这种重复标签。
            val subtitle = when {
                r.isBlocked -> base
                r.showsStatus -> if (base != null) "${r.statusLabel} · $base" else r.statusLabel
                else -> base
            }
            out += RecentsItem.Entry(
                r, title, numberText, subtitle, timeLabel(r.date, date, today, zone),
                detail = detailOf(r),
            )
        }
        return out
    }

    fun delete(id: Long) {
        if (!hasPermission(Manifest.permission.WRITE_CALL_LOG)) return
        viewModelScope.launch { runCatching { callLogRepo.delete(id) } }
    }

    fun clearAll() {
        if (!hasPermission(Manifest.permission.WRITE_CALL_LOG)) return
        viewModelScope.launch { runCatching { callLogRepo.clear() } }
    }

    /** 调起系统「新建联系人」并预填号码；不需要 WRITE_CONTACTS 权限。 */
    fun addContact(number: String) {
        val intent = Intent(ContactsContract.Intents.Insert.ACTION).apply {
            type = ContactsContract.RawContacts.CONTENT_TYPE
            putExtra(ContactsContract.Intents.Insert.PHONE, number)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { getApplication<Application>().startActivity(intent) }
    }

    private fun warmRegions(numbers: Collection<String>) {
        val todo = numbers.filter { it.isNotBlank() && !regionCache.containsKey(it) && regionPending.add(it) }
        if (todo.isEmpty()) return
        viewModelScope.launch(Dispatchers.Default) {
            for (n in todo) {
                val value = PhoneRegion.describe(n)
                withContext(Dispatchers.Main.immediate) {
                    if (value != null) regionCache[n] = value else regionPending.remove(n)
                    regionPending.remove(n)
                }
            }
            regionRevision.value += 1
        }
    }

    companion object {
        fun dateLabel(date: LocalDate, today: LocalDate): String = when {
            date == today -> "今天"
            date == today.minusDays(1) -> "昨天"
            date.year == today.year -> date.format(DateTimeFormatter.ofPattern("M月d日"))
            else -> date.format(DateTimeFormatter.ofPattern("yyyy年M月d日"))
        }

        /** 右侧时间：与系统拨号一致，显示「今天 · 09:06」「昨天 · 18:20」「12月8日 · 07:34」。 */
        fun timeLabel(millis: Long, date: LocalDate, today: LocalDate, zone: ZoneId): String {
            val time = Instant.ofEpochMilli(millis).atZone(zone).toLocalTime()
                .format(DateTimeFormatter.ofPattern("HH:mm"))
            val day = when {
                date == today -> "今天"
                date == today.minusDays(1) -> "昨天"
                date.year == today.year -> date.format(DateTimeFormatter.ofPattern("M月d日"))
                else -> date.format(DateTimeFormatter.ofPattern("yyyy年M月d日"))
            }
            return "$day · $time"
        }

        /**
         * 第二行详情，与系统拨号记录一致：
         * 去电/来电显示通话时长（1秒钟 / 3分钟），未接显示「未接」，
         * 呼出未接通显示「已取消」，拒接/拦截显示对应状态。
         */
        fun detailOf(r: CallRecord): String {
            val secs = r.duration
            return when {
                r.isBlocked -> "骚扰拦截"
                r.isMissed -> "未接"
                r.isDeclined -> if (secs <= 0) "已取消" else "拒接"
                r.isOutgoing && secs <= 0 -> "已取消"
                secs <= 0 -> "未接通"
                secs < 60 -> "${secs}秒钟"
                secs < 3600 -> {
                    val m = secs / 60
                    val s = secs % 60
                    if (s == 0L) "${m}分钟" else "${m}分${s}秒"
                }
                else -> "${secs / 3600}小时${(secs % 3600) / 60}分钟"
            }
        }


        fun formatNumber(raw: String): String {
            val digits = raw.filter { it.isDigit() }
            if (raw.startsWith("+86") && digits.length == 13) return digits.drop(2)
            if (raw.startsWith("0086") && digits.length == 13) return digits.drop(4)
            return raw
        }

        fun checkDefaultDialer(context: Context): Boolean = runCatching {
            // 部分设备/无通话功能的设备上 getSystemService 可能返回 null，原写法会直接抛异常
            val tm = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
            tm?.defaultDialerPackage == context.packageName
        }.getOrDefault(false)

        /** 优先直接呼叫（需要 CALL_PHONE）；没有权限时退到系统拨号确认界面。 */
        fun call(context: Context, raw: String): Boolean {
            val number = raw.trim()
            if (number.isEmpty()) return false
            val uri = Uri.parse("tel:${Uri.encode(number)}")
            val viaSystem = Intent(Intent.ACTION_DIAL, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return try {
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
                    context.startActivity(Intent(Intent.ACTION_CALL, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } else context.startActivity(viaSystem)
                true
            } catch (e: SecurityException) {
                runCatching { context.startActivity(viaSystem) }.isSuccess
            } catch (e: Exception) { false }
        }

        fun markMissedAsRead(context: Context) {
            runCatching {
                context.contentResolver.update(
                    CallLog.Calls.CONTENT_URI, android.content.ContentValues().apply { put(CallLog.Calls.NEW, 0) },
                    "${CallLog.Calls.NEW} = 1", null,
                )
            }
        }
    }
}
