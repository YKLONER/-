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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

enum class Tab { Recents, Contacts, Keypad, Search, Settings }

/** 最近通话列表的一行：按日期分组，组内是系统通话记录。 */
sealed class RecentsItem {
    data class Header(val date: LocalDate, val label: String) : RecentsItem()
    data class Entry(val record: CallRecord, val title: String, val number: String, val subtitle: String?, val timeLabel: String) : RecentsItem()
}

class PhoneViewModel(app: Application) : AndroidViewModel(app) {

    private val callLogRepo = CallLogRepository(app)
    private val contactsRepo = ContactsRepository(app)
    private val prefs = app.getSharedPreferences("settings", Context.MODE_PRIVATE)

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
    val number = MutableStateFlow("")
    val editing = MutableStateFlow(false)
    val searchQuery = MutableStateFlow("")
    val expandedContact = MutableStateFlow<Long?>(null)

    val isDefaultDialer = MutableStateFlow(checkDefaultDialer(app))
    fun refreshDefaultDialer() { isDefaultDialer.value = checkDefaultDialer(getApplication()) }

    private val allContacts = MutableStateFlow<List<Contact>>(emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val rawLog = permissions.flatMapLatest { granted ->
        if (Manifest.permission.READ_CALL_LOG !in granted) flowOf(emptyList<CallRecord>()) else callLogRepo.observe()
    }

    // 联系人索引异步加载完成后也要重建最近列表（把姓名补上），所以把 allContacts 一起 combine。
    // 整条链切到 IO：通话记录的 ContentResolver 查询与姓名解析都不再占主线程。
    val recents: StateFlow<List<RecentsItem>> = combine(rawLog, permissions, allContacts) { list, granted, contacts ->
        Triple(list, granted, contacts)
    }
        .map { (list, granted, contacts) -> buildRecents(list, granted, contacts) }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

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

    /** 拨号盘输入时匹配的通讯录联系人：号码包含，或英文名按 T9 数字匹配。 */
    val dialpadMatches: StateFlow<List<Pair<Contact, String>>> =
        combine(allContacts, number, permissions) { list, num, granted ->
            val digits = ContactsRepository.digits(num)
            if (digits.isEmpty() || Manifest.permission.READ_CONTACTS !in granted) emptyList()
            else list.mapNotNull { c ->
                val hit = c.numbers.firstOrNull { ContactsRepository.digits(it.number).contains(digits) }
                when {
                    hit != null -> c to hit.number
                    t9Digits(c.name).startsWith(digits) -> c.numbers.firstOrNull()?.let { c to it.number }
                    else -> null
                }
            }.take(8)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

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
                    allContacts.value = runCatching { contactsRepo.all() }.getOrDefault(emptyList())
                }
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
            val title = r.cachedName?.takeIf { it.isNotBlank() }
                ?: (if (canReadContacts) nameFor(r.number) else null)
                ?: formatNumber(r.number)
            out += RecentsItem.Entry(r, title, formatNumber(r.number), PhoneRegion.describe(r.number), timeLabel(r.date, date, today, zone))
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

    companion object {
        fun dateLabel(date: LocalDate, today: LocalDate): String = when {
            date == today -> "今天"
            date == today.minusDays(1) -> "昨天"
            date.year == today.year -> date.format(DateTimeFormatter.ofPattern("M月d日"))
            else -> date.format(DateTimeFormatter.ofPattern("yyyy年M月d日"))
        }

        fun timeLabel(millis: Long, date: LocalDate, today: LocalDate, zone: ZoneId): String {
            val time = Instant.ofEpochMilli(millis).atZone(zone).toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm"))
            return when {
                date == today -> time
                date == today.minusDays(1) -> "昨天"
                date.isAfter(today.minusDays(7)) -> date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.CHINA)
                else -> date.format(DateTimeFormatter.ofPattern("yyyy/M/d"))
            }
        }

        /** ASCII 字母姓名转成 T9 数字串；中文姓名没有拼音库，交给号码匹配覆盖。 */
        private fun t9Digits(name: String): String = buildString {
            for (ch in name.uppercase(Locale.ROOT)) {
                val d = when (ch) {
                    in 'A'..'C' -> '2'; in 'D'..'F' -> '3'; in 'G'..'I' -> '4'
                    in 'J'..'L' -> '5'; in 'M'..'O' -> '6'; in 'P'..'S' -> '7'
                    in 'T'..'V' -> '8'; in 'W'..'Z' -> '9'; else -> null
                }
                if (d != null) append(d)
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
