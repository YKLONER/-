package app.iosdialer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.iosdialer.PhoneViewModel
import app.iosdialer.RecentsItem
import app.iosdialer.data.CallRecord
import app.iosdialer.data.Contact
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.glasmioGroupedListRowBackground
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioSectionTitle

/** 未接来电模式里每张卡片最多容纳多少行（只影响圆角切口位置）。 */
private const val AlertsCardSize = 40

/** 通话类型展示信息。 */
internal data class CallTypeInfo(val label: String, val symbol: String, val color: Color, val alert: Boolean)

@Composable
internal fun callTypeOf(r: CallRecord): CallTypeInfo = callTypeInfo(r)

/** 纯函数版本：调用方在非组合上下文（如列表内容构建）也能直接用，不额外开组合作用域。 */
internal fun callTypeInfo(r: CallRecord): CallTypeInfo = when {
    r.isBlocked -> CallTypeInfo("骚扰拦截", "xmark.circle", BlockedOrange, true)
    r.isMissed -> CallTypeInfo("未接来电", "phone.arrow.down.left", IosRed, true)
    r.isDeclined -> CallTypeInfo("拒接挂断", "phone.down.fill", IosRed, true)
    r.isOutgoing -> CallTypeInfo("呼出", "arrow.up.right", IosBlue, false)
    r.isAnsweredExternally -> CallTypeInfo("其他设备接听", "checkmark", IosBlue, false)
    else -> CallTypeInfo("呼入", "arrow.down.left", IosBlue, false)
}

internal fun groupRecents(items: List<RecentsItem>): List<Pair<String, List<RecentsItem.Entry>>> {
    val out = ArrayList<Pair<String, MutableList<RecentsItem.Entry>>>()
    var current: MutableList<RecentsItem.Entry>? = null
    for (it in items) {
        when (it) {
            is RecentsItem.Header -> {
                current = mutableListOf()
                out += it.label to current
            }
            is RecentsItem.Entry -> {
                if (current == null) {
                    current = mutableListOf()
                    out += "" to current
                }
                current!!.add(it)
            }
        }
    }
    return out.map { it.first to it.second.toList() }
}

/** 只保留未接/拒接/拦截记录，同时保留它们原本的日期分组 Header。 */
internal fun filterAlertKeepingHeaders(items: List<RecentsItem>): List<RecentsItem> {
    val out = ArrayList<RecentsItem>()
    var pendingHeader: RecentsItem.Header? = null
    for (item in items) {
        when (item) {
            is RecentsItem.Header -> pendingHeader = item
            is RecentsItem.Entry -> if (item.record.isAlert) {
                pendingHeader?.let { out += it; pendingHeader = null }
                out += item
            }
        }
    }
    return out
}

/**
 * 最近通话页：列表、分组标题、玻璃卡片全部用 glasmio 源码组件。
 * 顶部留白与渐进模糊由 DialerPage（GlasmioPageBody）负责。
 */
@Composable
fun RecentsPageSource(
    vm: PhoneViewModel,
    items: List<RecentsItem>,
    editing: Boolean,
    pendingDelete: Long?,
    recentsFilter: Int = 0,
    headerPadding: PaddingValues,
    bottomPadding: Dp,
    onCall: (String) -> Unit,
    onOpenDetail: (RecentsItem.Entry) -> Unit,
    onMinus: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    canReadCallLog: Boolean = true,
    /** 通话记录是否已经出过第一次结果；false 时显示加载态而不是空态。 */
    dataReady: Boolean = true,
) {
    // 关键：retained tab 缓存页面，外层 StateFlow 收集未必触发本页重组。
    // 这里在页面内部直接收集 recents，确保数据到达时一定重组刷新列表。
    val liveRecents by vm.recents.collectAsStateWithLifecycle()
    if (!canReadCallLog) {
        PageHint(
            title = "需要访问通话记录",
            message = "允许后这里会显示系统的全部通话记录。",
            headerPadding = headerPadding,
            pageTitle = "",
            bottomPadding = bottomPadding,
            actionLabel = "允许访问",
            onAction = { vm.requestPermissions() },
        )
        return
    }
    val source = if (liveRecents.isNotEmpty()) liveRecents else items
    // 筛选未接来电时必须保留日期分组 Header：直接 filterIsInstance<Entry> 会丢掉所有 Header，
    // 导致记录挤进无标题组、号码排版错乱、看起来"显示不全"。
    val effective = if (recentsFilter == 0) source else filterAlertKeepingHeaders(source)
    if (effective.isEmpty()) {
        // 数据还没到：不要显示「没有最近通话」，否则冷启动会闪一下空页再跳成列表。
        if (!dataReady) {
            // 加载态：不显示「没有最近通话」这种结论性文案，也不要在切换时位置跳动。
            val listState = rememberLazyListState()
            DialerPage(
                title = "",
                headerPadding = headerPadding,
                listState = listState,
                bottomPadding = bottomPadding,
                baseBlur = 0.35f,
                topExtra = if (recentsFilter != 0) 44.dp else 0.dp,
                blurBandHeight = 31.dp,
                itemSpacing = 0.dp,
            ) {
                item("loading") {
                    Box(Modifier.fillMaxWidth().padding(top = 120.dp), contentAlignment = Alignment.Center) {
                        Text("正在载入通话记录…", fontSize = 15.sp, color = LocalGlassColors.current.secondaryContent)
                    }
                }
            }
            return
        }
        PageHint(
            title = "没有最近通话",
            message = "拨打或接听电话后，记录会显示在这里。",
            headerPadding = headerPadding,
            pageTitle = "",
            bottomPadding = bottomPadding,
        )
        return
    }
    val groups = remember(effective) { groupRecents(effective) }
    val listState = rememberLazyListState()

    DialerPage(
        title = "",
        headerPadding = headerPadding,
        listState = listState,
        bottomPadding = bottomPadding,
        baseBlur = 0.35f,
        // 「所有」模式列表紧贴模糊带下沿；「未接来电」模式需要额外留白，
        // 否则第一行会顶到工具栏底部（贴太紧）。
        topExtra = if (recentsFilter != 0) 44.dp else 0.dp,
        blurBandHeight = 31.dp,
        // 行级虚拟化：一张卡片由多行拼成，行间不能有 LazyColumn 间距，
        // 卡片之间的间距改由每张卡片首行的 top padding 提供。
        itemSpacing = 0.dp,
    ) {
        if (recentsFilter != 0) {
            // 未接来电模式：所有未接记录连续列在同一张卡片里。
            // 关键：每行必须是独立的 LazyColumn item（真正的行级虚拟化）。
            // 之前把 40 行塞进一个 item，一个 item 有 ~2700dp 高，远高于一屏，
            // 每次滚动滑入/滑出都要一次性组合 40 行，主线程直接掉帧。
            val alerts = effective.filterIsInstance<RecentsItem.Entry>()
            alerts.forEachIndexed { index, e ->
                val first = index == 0 || index % AlertsCardSize == 0
                val last = index == alerts.lastIndex || (index + 1) % AlertsCardSize == 0
                item(key = "alert-${e.record.id}-$index") {
                    RecentsRowSource(
                        item = e,
                        editing = editing,
                        pendingDelete = pendingDelete,
                        onCall = onCall,
                        onOpenDetail = onOpenDetail,
                        onMinus = onMinus,
                        onDelete = onDelete,
                        cardFirst = first,
                        cardLast = last,
                        cardTopPadding = when {
                            index == 0 -> 12.dp
                            first -> 10.dp
                            else -> 0.dp
                        },
                    )
                }
            }
        } else {
            groups.forEachIndexed { groupIndex, (label, entries) ->
                if (label.isNotEmpty()) {
                    // 日期标题下方整合「已拦截 N 个骚扰来电」汇总：拦截卡片不再单独占一块。
                    val blockedInGroup = entries.count { it.record.isBlocked }
                    item("h-$label") {
                        Column {
                            GlasmioSectionTitle(label, Modifier.padding(start = 20.dp, top = 6.dp, bottom = 2.dp))
                            if (blockedInGroup > 0) {
                                Row(
                                    Modifier.padding(start = 20.dp, end = 20.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    SfIcon("xmark.circle", null, tint = BlockedOrange, size = 15.dp)
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "已拦截 $blockedInGroup 个骚扰来电",
                                        fontSize = 12.sp,
                                        color = BlockedOrange,
                                    )
                                }
                            }
                        }
                    }
                }
                // 每行一个 item：LazyColumn 只组合屏幕内可见的行，
                // 屏幕外的行完全不创建、不测量、不绘制。
                entries.forEachIndexed { index, e ->
                    item(key = "g-${e.record.id}-$index") {
                        RecentsRowSource(
                            item = e,
                            editing = editing,
                            pendingDelete = pendingDelete,
                            onCall = onCall,
                            onOpenDetail = onOpenDetail,
                            onMinus = onMinus,
                            onDelete = onDelete,
                            cardFirst = index == 0,
                            cardLast = index == entries.lastIndex,
                            // 只有每张卡片的「首行」需要上方间距，用来隔开两张卡片。
                            cardTopPadding = if (index == 0 && groupIndex > 0) 10.dp else 0.dp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentsRowSource(
    item: RecentsItem.Entry,
    editing: Boolean,
    pendingDelete: Long?,
    onCall: (String) -> Unit,
    onOpenDetail: (RecentsItem.Entry) -> Unit,
    onMinus: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    cardFirst: Boolean = true,
    cardLast: Boolean = true,
    cardTopPadding: Dp = 0.dp,
) {
    val colors = LocalGlassColors.current
    val type = callTypeInfo(item.record)
    val selectedForDelete = pendingDelete == item.record.id
    // 第一行是姓名/号码，第二行是归属地；拦截记录最多出现一次「骚扰拦截」。
    // 详细类型/时长信息放在点击号码后的二级详情页。
    //
    // 关键：归属地是异步解析的（libphonenumber 离线库），首屏往往还没有结果。
    // 如果这时传 null，行是单行高度（52dp）；归属地一到位行就变成两行（68dp），
    // 整个列表往下跳一格——这就是「先显示号码、再展开显示归属地」的割裂感。
    // 所以这里始终占住第二行：没有归属地时用一个空格占位，文字稍后原地填入，行高不变。
    val subtitle = when {
        !item.regionLabel.isNullOrEmpty() -> item.regionLabel
        item.record.isBlocked -> "骚扰拦截"
        else -> " "
    }
    // 每行自绘卡片材质的切片形状（首行/末行圆角，中间直角），
    // 这样整张卡片看起来是连续的，但每行仍是独立的 LazyColumn item，可以真正虚拟化。
    GlasmioListRow(
        title = item.title,
        subtitle = subtitle,
        detail = item.timeLabel,
        titleColor = if (type.alert) IosRed else Color.Unspecified,
        modifier = Modifier.padding(horizontal = 4.dp).padding(top = cardTopPadding)
            .glasmioGroupedListRowBackground(cardFirst, cardLast),
        leading = if (editing) {
            {
                InlineGlassCircle(
                    size = 26.dp,
                    fill = if (selectedForDelete) colors.chipFill else colors.chipFill,
                    onClick = { onMinus(item.record.id) },
                ) { if (selectedForDelete) SfIcon("minus", "移除", tint = IosRed, size = 14.dp) }
            }
        } else null,
        trailing = {
            // 未接/拒接/拦截：红色圆形 + 白色听筒；普通记录：白色圆形 + 蓝色听筒。
            // 用 InlineGlassCircle：纯色卡片底上像素与 GlassSurface 一致，但没有离屏采样开销。
            if (type.alert) {
                InlineGlassCircle(size = 38.dp, fill = IosRed, onClick = { onCall(item.number) }) {
                    SfIcon("phone.fill", "拨打", tint = Color.White, size = 18.dp)
                }
            } else {
                InlineGlassCircle(size = 38.dp, fill = colors.chipFill, onClick = { onCall(item.number) }) {
                    SfIcon("phone.fill", "拨打", tint = IosBlue, size = 18.dp)
                }
            }
        },
        onClick = if (editing) null else ({ onOpenDetail(item) }),
        showDisclosure = false,
    )
}

@Composable
internal fun PageHint(
    title: String,
    message: String,
    headerPadding: PaddingValues,
    pageTitle: String = "",
    bottomPadding: Dp = 0.dp,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = LocalGlassColors.current
    val hintBody: @Composable () -> Unit = {
        Column(
            Modifier.fillMaxWidth()
                .padding(top = if (pageTitle.isEmpty()) 120.dp else 8.dp)
                .padding(horizontal = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(title, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = colors.content)
            Spacer(Modifier.height(6.dp))
            Text(message, fontSize = 15.sp, color = colors.secondaryContent, textAlign = TextAlign.Center)
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(16.dp))
                GlassSurface(shape = CircleShape, emphasis = GlassEmphasis.Prominent, onClick = onAction) {
                    Text(
                        actionLabel,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.content,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
    if (pageTitle.isEmpty()) {
        Box(Modifier.fillMaxSize().background(pageBackdropBrush())) { hintBody() }
        return
    }
    // 有页面标题时空态也走 DialerPage：大标题、顶部渐进模糊，与正常列表页完全一致。
    val listState = rememberLazyListState()
    DialerPage(
        title = pageTitle,
        headerPadding = headerPadding,
        listState = listState,
        bottomPadding = bottomPadding,
    ) {
        item("page-hint") { hintBody() }
    }
}

/** 联系人行（通讯录与搜索页共用）。 */
@Composable
internal fun ContactRowSource(
    contact: Contact,
    expanded: Boolean,
    onToggle: () -> Unit,
    onCall: (String) -> Unit,
) {
    val colors = LocalGlassColors.current
    val primary = contact.numbers.firstOrNull()?.number
    Column(Modifier.fillMaxWidth()) {
        GlasmioListRow(
            title = contact.name,
            subtitle = primary,
            onClick = onToggle,
            leading = { ContactAvatar(contact) },
            showDisclosure = false,
            trailing = if (primary != null) {
                {
                    InlineGlassCircle(size = 36.dp, fill = colors.accent, onClick = { onCall(primary) }) {
                        SfIcon("phone.fill", "拨打", tint = Color.White, size = 17.dp)
                    }
                }
            } else null,
        )
        if (expanded) {
            contact.numbers.forEach { n ->
                GlasmioListRow(
                    title = n.number,
                    subtitle = n.label,
                    onClick = { onCall(n.number) },
                    showDisclosure = false,
                    titleColor = colors.accent,
                )
            }
        }
    }
}
