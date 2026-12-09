package app.iosdialer.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.pow
import kotlin.math.sign
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.iosdialer.PhoneViewModel
import app.iosdialer.RecentsItem
import app.iosdialer.Tab
import app.iosdialer.data.CallRecord
import app.iosdialer.data.Contact
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.GlasmioBackdropHost
import io.github.neoruaa.glasmio.glass.progressiveBlurBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.layerBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberLayerBackdrop
import io.github.neoruaa.glasmio.glass.scrollEdgeContentFade
import io.github.neoruaa.glasmio.icons.GlasmioIconProvider
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.scaffold.GlasmioListPage
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioHeaderScrollEdgeState
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonRole
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonSpec
import io.github.neoruaa.glasmio.ui.GlasmioAlertDialog
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioSectionTitle
import java.text.Collator
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

val IosGreen = Color(0xFF34C759)
val IosRed = Color(0xFFFF3B30)
private val BlockedOrange = Color(0xFFFF9500)

/**
 * 三点菜单的动效规格（还原自动效测试版）：几何用 spring 弹性、透明度用带缓动的 tween，
 * 让菜单从右上角自然“弹出”，而不是线性直接出现。
 */
object MenuMotion {
    fun <T> enterGeometry(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.86f, stiffness = 650f)
    fun <T> enterOpacity(): FiniteAnimationSpec<T> = tween(140, easing = LinearOutSlowInEasing)
    fun <T> exitGeometry(): FiniteAnimationSpec<T> = tween(140, easing = FastOutLinearInEasing)
    fun <T> exitOpacity(): FiniteAnimationSpec<T> = tween(110, easing = FastOutLinearInEasing)
}

/** 干净背景色：与 GlasmioBackdropHost 的采样源一致，供顶部内容淡出遮罩使用。 */
@Composable
private fun cleanBgFade(): Color =
    if (LocalGlassColors.current.isDark) Color(0xFF1C1C1E) else Color(0xFFF3F2F8)

/**
 * 整个应用。所有玻璃控件都放在 GlasmioBackdropHost 的 overlay 层，由 Glasmio 的 Liquid Glass
 * 渲染器对下面的纯色背景层做采样、折射与高光；背景层不注册页面内容，避免文字重影。
 */
@Composable
fun PhoneApp(vm: PhoneViewModel, showIntro: Boolean, onIntroDone: (Boolean) -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val mode by vm.darkMode.collectAsStateWithLifecycle()
    val isDark = when (mode) { 1 -> false; 2 -> true; else -> systemDark }
    val context = LocalContext.current
    // 应用内切换深浅色时同步状态栏图标明暗，保证两种背景下都可读。
    LaunchedEffect(isDark) {
        val activity = context as? android.app.Activity ?: return@LaunchedEffect
        runCatching {
            androidx.core.view.WindowCompat.getInsetsController(activity.window, activity.window.decorView)
                .isAppearanceLightStatusBars = !isDark
        }
    }
    GlasmioIconProvider(resolver = SfSymbols) {
        GlasmioTheme(isDark = isDark) {
            PhoneAppContent(vm, showIntro, onIntroDone)
        }
    }
}

@Composable
private fun PhoneAppContent(vm: PhoneViewModel, showIntro: Boolean, onIntroDone: (Boolean) -> Unit) {
    val colors = LocalGlassColors.current
    val mode by vm.darkMode.collectAsStateWithLifecycle()
    val isDark = when (mode) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }
    val tab by vm.tab.collectAsStateWithLifecycle()
    val recents by vm.recents.collectAsStateWithLifecycle()
    val contacts by vm.contacts.collectAsStateWithLifecycle()
    val number by vm.number.collectAsStateWithLifecycle()
    val editing by vm.editing.collectAsStateWithLifecycle()
    val query by vm.searchQuery.collectAsStateWithLifecycle()
    val globalQuery by vm.globalQuery.collectAsStateWithLifecycle()
    val dialpadMatches by vm.dialpadMatches.collectAsStateWithLifecycle()
    val searchContacts by vm.searchContacts.collectAsStateWithLifecycle()
    val searchRecents by vm.searchRecents.collectAsStateWithLifecycle()
    val detail by vm.detailEntry.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var pendingClear by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Long?>(null) }
    val showMore = remember { mutableStateOf(false) }

    // 最近通话分段筛选：0=所有，1=未接来电。仅作用于最近页，不影响联系人页。
    var recentsFilter by remember { mutableIntStateOf(0) }
    val filteredRecents = remember(recents, recentsFilter) {
        if (recentsFilter == 0) recents else {
            recents.filter { item ->
                when (item) {
                    is RecentsItem.Header -> true
                    is RecentsItem.Entry -> item.record.isMissed
                }
            }
        }
    }

    val tabs = remember { Tab.values().toList() }
    // 五个页面用 HorizontalPager 承载：左右滑动即可切换底部选中的标签。
    // 不在这里读 currentPageOffsetFraction，避免滑动时每帧重组整棵页面树（120Hz 掉帧）。
    val pagerState = rememberPagerState(initialPage = tab.ordinal) { tabs.size }
    val scope = rememberCoroutineScope()
    // 切页采用「单一数据源」：只有 goToPage() 发起 pager 动画，tab 只在滚动停稳后
    // 单向由 pager 派生。1.0.11 的 tab↔pager 双向 LaunchedEffect 会在动画经过中间页时
    // 反向改写 tab，从而取消 animateScrollToPage，使页面停在两页之间——这正是「点击 dock
    // 后连着另一个页面」「左缘漏出相邻页半月牙」的根因。
    val selfDriven = remember { mutableStateOf(-1) }

    fun goToPage(index: Int) {
        selfDriven.value = index
        vm.tab.value = tabs[index]
        vm.editing.value = false
        pendingDelete = null
        scope.launch {
            pagerState.animateScrollToPage(
                index,
                animationSpec = tween(280, easing = FastOutSlowInEasing),
            )
        }
    }

    // 外部改 tab（tel: 拨号 / contacts 快捷方式 intent）时补一次滚动；
    // UI 自己发起的切页已在 goToPage 里滚过，这里不重复，避免两个动画互相取消。
    LaunchedEffect(tab) {
        if (tab.ordinal != selfDriven.value && pagerState.currentPage != tab.ordinal) {
            pagerState.animateScrollToPage(
                tab.ordinal,
                animationSpec = tween(280, easing = FastOutSlowInEasing),
            )
        }
    }
    // 用户手动左右滑动：只在滚动完全停稳后单向同步 tab，动画/拖动过程中绝不写回 tab。
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.isScrollInProgress to pagerState.currentPage }
            .collect { (scrolling, page) ->
                if (!scrolling && vm.tab.value.ordinal != page) {
                    vm.tab.value = tabs[page]
                    vm.editing.value = false
                    pendingDelete = null
                }
            }
    }

    val cleanBg = if (colors.isDark) Color(0xFF1C1C1E) else Color(0xFFF3F2F8)
    val topInset = statusBarsTop()
    // 顶部渐进带：固定高度、与当前页无关，一条连续平滑的渐隐让滚入的内容柔和淡出，
    // 不再按页切换高度，也不再有「上下两块色 + 一条分界线」。
    val topFadeHeight = topInset + 132.dp

    Box(Modifier.fillMaxSize().background(cleanBg)) {
        GlasmioBackdropHost(
            sampledColor = cleanBg,
            modifier = Modifier.fillMaxSize(),
            overlayContent = { backdrop ->
                // 独立的「内容捕获层」：只供顶部/底部渐进模糊采样，不注册进 LocalGlassBackdrop。
                // 玻璃控件（卡片、搜索框、dock）仍采样 host 的纯色 backdrop，所以不会把列表
                // 文字折射进玻璃、也不会重影/淡紫；而模糊条采样的是真实页面内容，滚动时
                // 越靠边缘越糊——这正是官方 GlasmioScaffold(edgeBlur) 的实现方式。
                val contentBackdrop = rememberLayerBackdrop()
                Box(
                    Modifier.fillMaxSize()
                        .layerBackdrop(contentBackdrop, reuseContent = true),
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                        beyondViewportPageCount = 1, // 预组合相邻页，切到最近页时不临时构建、更跟手
                    ) { page ->
                        // 每页自带不透明底色：pager 滑动时相邻两页不再互相透视、叠成碎片/残影。
                        Box(Modifier.fillMaxSize().background(cleanBg)) {
                            when (tabs[page]) {
                                Tab.Recents -> RecentsPage(
                                    vm, filteredRecents, editing, pendingDelete,
                                    onCall = { PhoneViewModel.call(context, it) },
                                    onOpenDetail = { vm.detailEntry.value = it },
                                    onMinus = { pendingDelete = if (pendingDelete == it) null else it },
                                    onDelete = { vm.delete(it); pendingDelete = null },
                                )
                                Tab.Contacts -> ContactsPage(vm, contacts, onCall = { PhoneViewModel.call(context, it) })
                                Tab.Keypad -> KeypadOverlay(
                                    number = number, onDigit = vm::appendDigit, onPlus = vm::appendPlus,
                                    onBackspace = vm::backspace, onCall = { PhoneViewModel.call(context, number) },
                                    matches = dialpadMatches,
                                    canReadContacts = Manifest.permission.READ_CONTACTS in vm.permissions.value,
                                    onPickNumber = vm::setNumber,
                                    onCallNumber = { PhoneViewModel.call(context, it) },
                                    onAddContact = { vm.addContact(it) },
                                )
                                Tab.Search -> SearchPage(
                                    query = globalQuery, contacts = searchContacts, recents = searchRecents,
                                    onQueryChange = { vm.globalQuery.value = it },
                                    onCall = { PhoneViewModel.call(context, it) },
                                    onOpenDetail = { vm.detailEntry.value = it },
                                    onAddContact = { vm.addContact("") },
                                )
                                Tab.Settings -> SettingsPage(vm)
                            }
                        }
                    }
                }

                // ---- 顶部：真·渐进模糊（采样真实内容，越靠上越糊）----
                // 内容自身的 scrollEdgeContentFade（见各列表页）让列表滚到顶部时逐行淡出，
                // 这层 progressiveBlurBackdrop 再沿上边缘向下递减地模糊同一份内容，两者叠加
                // 出 ColorOS/iOS 那种「越靠顶部越糊、越淡」的渐进观感。不铺任何色块渐变，
                // 避免出现上下分区 + 横线。
                // 键盘页单独关闭：输入号码时顶部是联系人联想列表，必须清晰可读，不能被糊。
                Box(
                    Modifier.fillMaxWidth().height(topFadeHeight).align(Alignment.TopCenter)
                        .progressiveBlurBackdrop(
                            backdrop = contentBackdrop, active = tab != Tab.Keypad, alpha = { 0.92f },
                            maxRadius = 26.dp, bottomEdge = false,
                        ),
                )

                // ---- 底部：只覆盖 dock 区域，不压到拨号盘的绿色拨打按钮 ----
                Box(
                    Modifier.fillMaxWidth().height(72.dp).align(Alignment.BottomCenter)
                        .background(Brush.verticalGradient(
                            listOf(cleanBg.copy(alpha = 0f), cleanBg.copy(alpha = 0.86f))
                        )),
                )
                Box(
                    Modifier.fillMaxWidth().height(72.dp).align(Alignment.BottomCenter)
                        .progressiveBlurBackdrop(
                            backdrop = contentBackdrop, active = true, alpha = { 0.62f },
                            maxRadius = 18.dp, bottomEdge = true,
                        ),
                )

                // 标题栏 / 搜索框（前景，压在玻璃导航栏之上）
                Column(Modifier.fillMaxWidth().statusBarsPadding()) {
                    when (tab) {
                        Tab.Recents -> TitleRow(
                            title = "最近",
                            leading = if (editing) ({ TextButton("清除", IosRed) { pendingClear = true } }) else null,
                            trailing = if (editing) {
                                ({ TextButton("完成") { vm.editing.value = false; pendingDelete = null } })
                            } else {
                                ({ GlasmioIconButton(onClick = { showMore.value = true }, size = 36.dp) {
                                    SfIcon("ellipsis", "更多选项", tint = colors.accent, size = 22.dp)
                                } })
                            },
                        )
                        Tab.Contacts -> TitleRow("通讯录", trailing = {
                            GlasmioIconButton(onClick = { vm.addContact("") }, size = 36.dp) {
                                SfIcon("plus", "新建联系人", tint = colors.accent, size = 20.dp)
                            }
                        })
                        Tab.Search -> TitleRow("搜索")
                        Tab.Settings -> TitleRow("设置")
                        Tab.Keypad -> Spacer(Modifier.height(8.dp))
                    }
                    // 最近通话页专属：玻璃分段筛选（与 dock 同材质），仅此页显示。
                    if (tab == Tab.Recents && !editing) {
                        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp), contentAlignment = Alignment.Center) {
                            GlassSegmented(
                                labels = listOf("所有", "未接来电"),
                                selected = recentsFilter,
                                onSelect = { recentsFilter = it },
                                modifier = Modifier.width(200.dp),
                            )
                        }
                    }
                    if (tab == Tab.Contacts) {
                        GlassSearchBar(query, "搜索", { vm.searchQuery.value = it }, { vm.searchQuery.value = "" })
                    }
                    if (tab == Tab.Search) {
                        GlassSearchBar(globalQuery, "搜索联系人或号码", { vm.globalQuery.value = it }, { vm.globalQuery.value = "" })
                    }
                }

                IosTabBar(
                    selected = tab,
                    pagerState = pagerState,
                    onSelect = { goToPage(it.ordinal) },
                    isDark = isDark,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )

                // 顶部「更多」菜单：编辑通话记录 / 设置 / 新建联系人（设置已从 dock 移入此处）。
                // 遮罩与菜单各自独立 AnimatedVisibility，都是外层 Box 的直接子元素。
                // 关键：align(TopEnd) 必须写在 AnimatedVisibility 自身的 modifier 上（它相对
                // 全屏 Box 定位）；写在 content 的 Column 上会被 AV 内部的 wrapContent 布局吃掉，
                // 菜单就会跑到左上角。visible 直接绑定 showMore，false→true 时线性动画才会播放。
                AnimatedVisibility(
                    visible = showMore.value && tab == Tab.Recents,
                    enter = fadeIn(tween(180, easing = LinearEasing)),
                    exit = fadeOut(tween(150, easing = LinearEasing)),
                ) {
                    Box(
                        Modifier.fillMaxSize().clickable { showMore.value = false }
                            .background(Color.Black.copy(alpha = 0.20f)),
                    )
                }
                AnimatedVisibility(
                    visible = showMore.value && tab == Tab.Recents,
                    modifier = Modifier.align(Alignment.TopEnd)
                        .padding(end = 16.dp)
                        .padding(top = topInset + 56.dp)
                        .width(210.dp),
                    // 动效测试版：几何用 spring 弹性、透明度用带缓动 tween，菜单从右上角弹出。
                    enter = scaleIn(
                        initialScale = 0.86f,
                        animationSpec = MenuMotion.enterGeometry(),
                        transformOrigin = TransformOrigin(1f, 0f),
                    ) + slideInVertically(
                        initialOffsetY = { -it / 18 },
                        animationSpec = MenuMotion.enterGeometry(),
                    ) + fadeIn(MenuMotion.enterOpacity()),
                    exit = scaleOut(
                        targetScale = 0.92f,
                        animationSpec = MenuMotion.exitGeometry(),
                        transformOrigin = TransformOrigin(1f, 0f),
                    ) + fadeOut(MenuMotion.exitOpacity()),
                ) {
                    GlassSurface(
                        shape = RoundedCornerShape(14.dp),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Column(Modifier.padding(vertical = 6.dp)) {
                            MoreMenuItem("pencil", if (editing) "完成编辑" else "编辑通话记录") {
                                showMore.value = false
                                vm.editing.value = !editing
                                pendingDelete = null
                            }
                            MoreMenuItem("plus", "新建联系人") {
                                showMore.value = false
                                vm.addContact("")
                            }
                            MoreMenuItem("gear", "设置") {
                                showMore.value = false
                                goToPage(Tab.Settings.ordinal)
                            }
                        }
                    }
                }

                // 通话记录详情：点号码行打开，不再直接拨号
                detail?.let { e ->
                    CallDetailSheet(
                        item = e,
                        onDismiss = { vm.detailEntry.value = null },
                        onCall = { PhoneViewModel.call(context, it) },
                        onAddContact = { vm.addContact(it) },
                        onDelete = { vm.delete(it); vm.detailEntry.value = null },
                    )
                }

                // 模态玻璃的 LocalBlurBackdrop 只在 host 的 overlay 作用域内提供
                if (pendingClear) {
                    GlasmioAlertDialog(
                        onDismissRequest = { pendingClear = false },
                        title = "清除所有最近通话",
                        message = "这会删除系统通话记录中的全部条目，且无法恢复。",
                        buttons = listOf(
                            GlasmioAlertButtonSpec("取消", { pendingClear = false }, GlasmioAlertButtonRole.Cancel),
                            GlasmioAlertButtonSpec("清除全部", { vm.clearAll(); pendingClear = false; vm.editing.value = false }, GlasmioAlertButtonRole.Destructive),
                        ),
                    )
                }
                if (showIntro) {
                    GlasmioAlertDialog(
                        onDismissRequest = { onIntroDone(false) },
                        title = "允许“电话”使用你的数据",
                        message = "为了像系统电话一样工作，需要以下权限：\n\n• 通话记录 —— 显示最近通话\n• 通讯录 —— 显示联系人姓名、头像并搜索\n• 拨打电话 —— 从键盘或记录直接呼叫\n• 写入通话记录 —— 删除或清空记录\n• 通知 —— 来电时显示界面\n\n所有数据只在本机读取，不会上传。",
                        buttons = listOf(
                            GlasmioAlertButtonSpec("暂不", { onIntroDone(false) }, GlasmioAlertButtonRole.Cancel),
                            GlasmioAlertButtonSpec("继续", { onIntroDone(true) }, GlasmioAlertButtonRole.Default),
                        ),
                    )
                }
            },
        )
    }
}

@Composable
private fun TextButton(label: String, color: Color = IosGreen, onClick: () -> Unit) {
    val colors = LocalGlassColors.current
    CompositionLocalProvider(LocalGlassColors provides colors.copy(accent = color)) {
        GlasmioButton(onClick = onClick) { Text(label, fontSize = 17.sp, fontWeight = FontWeight.SemiBold) }
    }
}

/** 「更多」菜单里的一行：左侧图标 + 文字，整行可点。 */
@Composable
private fun MoreMenuItem(symbol: String, label: String, onClick: () -> Unit) {
    val colors = LocalGlassColors.current
    Row(
        Modifier.fillMaxWidth().height(46.dp).clickable(onClick = onClick).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SfIcon(symbol, null, tint = colors.accent, size = 19.dp)
        Spacer(Modifier.width(12.dp))
        Text(label, fontSize = 15.sp, color = colors.content, maxLines = 1)
    }
}

/** iOS 风格大标题行：左侧 34pt 标题，两侧是玻璃按钮。 */
@Composable
fun TitleRow(title: String, leading: (@Composable () -> Unit)? = null, trailing: (@Composable () -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 4.dp, bottom = 6.dp).height(52.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading?.let { it(); Spacer(Modifier.width(12.dp)) }
        Text(title, fontSize = 34.sp, fontWeight = FontWeight.Bold, color = LocalGlassColors.current.content, maxLines = 1)
        Spacer(Modifier.weight(1f))
        trailing?.let { it() }
    }
}

/** 与 dock / 卡片同材质的液态玻璃搜索框：GlassSurface 采样纯色 backdrop，不透明污染、不折射列表文字。 */
@Composable
private fun GlassSearchBar(query: String, hint: String, onQueryChange: (String) -> Unit, onClear: () -> Unit) {
    val colors = LocalGlassColors.current
    GlassSurface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 10.dp).height(44.dp),
        shape = RoundedCornerShape(12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            SfIcon("magnifyingglass", "搜索", tint = colors.secondaryContent, size = 18.dp)
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) Text(hint, color = colors.secondaryContent, fontSize = 17.sp)
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(color = colors.content, fontSize = 17.sp),
                    cursorBrush = SolidColor(colors.accent),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotEmpty()) {
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier.size(20.dp).clip(CircleShape)
                        .background(colors.secondaryContent.copy(alpha = 0.45f))
                        .clickable { onClear() },
                    contentAlignment = Alignment.Center,
                ) { SfIcon("xmark", "清除", tint = Color.White, size = 12.dp) }
            }
        }
    }
}

private data class TabItem(val tab: Tab, val label: String, val symbol: String)

/**
 * iOS 26/27 / ColorOS 17 悬浮标签栏（参照图二样式，静态内容 + 单一滑块）。
 * - 最近 / 通讯录 / 键盘 三个标签连成一条玻璃胶囊；选中的是纯蓝饱满 pill 滑块；
 * - 蓝色滑块内含「九宫格 + 键盘」横向图标文字，未选中项只有图标；
 * - 滑块逐帧跟随手指（贴手不跳位），跨格联动切页，松手线性吸附；
 * - 关键：内容图标/文字布局完全静态，不随拖动变化，只有滑块在动——杜绝图标抽动位移。
 */
/**
 * iOS 26/27 连续曲率胶囊圆角（pill）。
 * 参照图是两端标准半圆的横向胶囊：上下两条直边 + 左右两个正半圆，
 * 这正是超椭圆 |x/a|^e + |y/b|^e = 1 在 e=2 时的形态（e 越大越方）。
 * 用参数方程生成、96 段折线逼近，任意宽高比下两端都是标准半圆，不会因为
 * RoundedCornerShape 的百分比圆角在大宽高比下被拉伸成方角。
 */
private class SquircleShape(private val exponent: Float = 2f) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val a = size.width / 2f
        val b = size.height / 2f
        val n = 2f / exponent
        val steps = 128
        val path = Path().apply {
            for (i in 0..steps) {
                val t = (Math.PI * 2 * i / steps).toFloat()
                val c = kotlin.math.cos(t)
                val s = kotlin.math.sin(t)
                // e=2 时 |c|^1=椭圆，宽>高即两端半圆的胶囊；不产生方角。
                val x = a + sign(c) * a * kotlin.math.abs(c).pow(n)
                val y = b + sign(s) * b * kotlin.math.abs(s).pow(n)
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        return Outline.Generic(path)
    }
}

@Composable
fun IosTabBar(selected: Tab, pagerState: PagerState, onSelect: (Tab) -> Unit, isDark: Boolean = false, modifier: Modifier = Modifier) {
    val colors = LocalGlassColors.current
    val items = remember {
        listOf(
            TabItem(Tab.Recents, "最近", "clock"),
            TabItem(Tab.Contacts, "通讯录", "person.crop.circle"),
            TabItem(Tab.Keypad, "键盘", "circle.grid.3x3"),
        )
    }
    val currentOnSelect by rememberUpdatedState(onSelect)
    val dragX = remember { mutableFloatStateOf(0f) }
    val dragging = remember { mutableStateOf(false) }
    val searchSelected = selected == Tab.Search
    val selectedIndex = items.indexOfFirst { it.tab == selected }

    Row(
        modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 玻璃材质底与布局层分离：GlassSurface 只画材质（空内容），布局层用自己统一的坐标系，
        // 不受 GlassSurface 内容区 padding 影响。
        Box(Modifier.weight(1f).height(56.dp)) {
            GlassSurface(
                modifier = Modifier.fillMaxSize(),
                shape = CircleShape,
                emphasis = GlassEmphasis.Regular,
            ) {}

            BoxWithConstraints(
                Modifier.fillMaxSize().padding(4.dp).pointerInput(items.size) {
                    val widthPx = size.width.toFloat()
                    val segPx = widthPx / items.size
                    val maxX = widthPx - segPx
                    var grabOffset = 0f
                    var lastIndex = -1
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            val idx = (offset.x / segPx).toInt().coerceIn(0, items.size - 1)
                            lastIndex = idx
                            dragging.value = true
                            grabOffset = offset.x - idx * segPx
                            dragX.value = (idx * segPx).coerceIn(0f, maxX)
                        },
                        onHorizontalDrag = { change, _ ->
                            dragX.value = (change.position.x - grabOffset).coerceIn(0f, maxX)
                            val idx = (dragX.value / segPx).toInt().coerceIn(0, items.size - 1)
                            if (idx != lastIndex) {
                                lastIndex = idx
                                currentOnSelect(items[idx].tab) // 跨格联动切页
                            }
                        },
                        onDragEnd = {
                            dragging.value = false
                            val idx = (dragX.value / segPx).toInt().coerceIn(0, items.size - 1)
                            currentOnSelect(items[idx].tab)
                        },
                        onDragCancel = {
                            dragging.value = false
                            val idx = (dragX.value / segPx).toInt().coerceIn(0, items.size - 1)
                            currentOnSelect(items[idx].tab)
                        },
                    )
                },
            ) {
                val slot = maxWidth / items.size
                val density = LocalDensity.current
                val targetX = slot * selectedIndex.coerceAtLeast(0)
                // 药丸位移：spring 弹性跟手（动效测试版规格），替代原来的线性 tween。
                val animX by animateDpAsState(
                    targetValue = targetX,
                    animationSpec = spring(dampingRatio = 1f, stiffness = 400f),
                    label = "dockPill",
                )
                val pillX = if (dragging.value) with(density) { dragX.value.toDp() } else animX
                // 液态拉伸：拖动时药丸横向放大到 1.08f，松手弹回 1f，Y 轴保持不变。
                val stretch by animateFloatAsState(
                    targetValue = if (dragging.value) 1.08f else 1f,
                    animationSpec = spring(dampingRatio = 1f, stiffness = 380f),
                    visibilityThreshold = 0.001f,
                    label = "dockPillLiquidStretch",
                )

                // 蓝色选中块：换回第一版的定位方式——offset + width(slot) + fillMaxHeight()。
                // 内容区已 padding(4.dp)，药丸填满一整格高度、宽度等于一格，因此上下留白各 4dp、
                // 左右也各内缩 4dp，四周均匀，正是参考图的样子。用 size(slot,52dp)+align 会让
                // GlassSurface 按内容收缩、贴偏，出现下/右留白过大的问题。
                // 圆角用系统内置 CircleShape（标准半圆），不再用自定义超椭圆折线。
                // 药丸只作背景层，图标/文字仍由下方内容层统一绘制，避免重叠。
                if (selectedIndex >= 0 || dragging.value) {
                    GlassSurface(
                        modifier = Modifier.offset(x = pillX).width(slot).fillMaxHeight()
                            .scale(stretch, 1f),
                        shape = CircleShape,
                        emphasis = GlassEmphasis.Prominent,
                        // 选中块跟随主题：浅色模式浅灰药丸、深色模式深灰药丸，都与底色协调
                        navigationSurfaceColor = if (isDark) Color(0xFF4A4A50) else Color(0xFFE8E8ED),
                    ) { Box(Modifier.fillMaxSize()) }
                }

                // 三格内容层：只画图标、无文字。选中/未选中两态布局结构完全一致，
                // 图标恒定锚定在格子正中，滑动切换时只有颜色过渡、位置绝不动 → 不会跳动。
                Row(Modifier.fillMaxSize()) {
                    items.forEachIndexed { index, item ->
                        val isSelected = index == selectedIndex
                        val tint by animateColorAsState(
                            // 选中图标与药丸底色反差：浅色药丸配深图标、深色药丸配浅图标
                            targetValue = if (isSelected) {
                                if (isDark) Color(0xFFFFFFFF) else Color(0xFF1C1C1E)
                            } else colors.content.copy(alpha = 0.84f),
                            animationSpec = tween(180, easing = LinearEasing),
                            label = "dockTint$index",
                        )
                        Box(
                            Modifier.weight(1f).fillMaxHeight().clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { onSelect(item.tab) },
                            contentAlignment = Alignment.Center,
                        ) {
                            SfIcon(item.symbol, null, tint = tint, size = 26.dp)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.width(12.dp))

        // 独立搜索圆钮：只有放大镜图标；GlassSurface 自带 onClick，按压态跟随圆形不出方框。
        GlassSurface(
            modifier = Modifier.size(56.dp),
            shape = CircleShape,
            emphasis = if (searchSelected) GlassEmphasis.Prominent else GlassEmphasis.Regular,
            onClick = { onSelect(Tab.Search) },
            contentAlignment = Alignment.Center,
        ) {
            SfIcon("magnifyingglass", "搜索",
                tint = if (searchSelected) Color.White else colors.content.copy(alpha = 0.84f),
                size = 22.dp)
        }
    }
}

// ---------------- 通话类型 ----------------

private data class CallTypeInfo(val label: String, val symbol: String, val color: Color, val alert: Boolean)

@Composable
private fun callType(r: CallRecord): CallTypeInfo {
    val c = LocalGlassColors.current
    return when {
        r.isBlocked -> CallTypeInfo("骚扰拦截", "xmark.circle", BlockedOrange, true)
        r.isMissed -> CallTypeInfo("未接来电", "phone.arrow.down.left", IosRed, true)
        r.isDeclined -> CallTypeInfo("拒接挂断", "phone.down.fill", IosRed, true)
        r.isOutgoing -> CallTypeInfo("呼出", "arrow.up.right", c.secondaryContent, false)
        r.isAnsweredExternally -> CallTypeInfo("其他设备接听", "checkmark", c.secondaryContent, false)
        else -> CallTypeInfo("呼入", "arrow.down.left", c.secondaryContent, false)
    }
}

// ---------------- 最近通话 ----------------

@Composable
private fun RecentsPage(
    vm: PhoneViewModel,
    items: List<RecentsItem>,
    editing: Boolean,
    pendingDelete: Long?,
    onCall: (String) -> Unit,
    onOpenDetail: (RecentsItem.Entry) -> Unit,
    onMinus: (Long) -> Unit,
    onDelete: (Long) -> Unit,
) {
    if (Manifest.permission.READ_CALL_LOG !in vm.permissions.value) {
        EmptyState("无法访问通话记录", "允许访问后，这里会显示系统的全部通话记录。", "允许访问") { vm.requestPermissions() }
        return
    }
    if (items.isEmpty()) {
        EmptyState("没有最近通话", "拨打或接听电话后，记录会显示在这里。", null, null)
        return
    }
    val isDefault by vm.isDefaultDialer.collectAsStateWithLifecycle()
    val top = statusBarsTop()
    val groups = remember(items) {
        val out = ArrayList<Pair<String, MutableList<RecentsItem.Entry>>>()
        var current: MutableList<RecentsItem.Entry>? = null
        for (it in items) {
            when (it) {
                is RecentsItem.Header -> { current = mutableListOf(); out += it.label to current }
                is RecentsItem.Entry -> {
                    if (current == null) { current = mutableListOf(); out += "" to current }
                    current!!.add(it)
                }
            }
        }
        out
    }
    val listState = rememberLazyListState()
    val scrollEdge = rememberGlasmioHeaderScrollEdgeState(listState)
    // ColorOS/iOS 式渐进模糊：让列表内容滚到顶部时自身逐渐淡出到背景色，
    // 而不是盖一层半透明色块。progress 来自列表滚动边缘，headerHeight 是状态区高度。
    val fadeModifier = Modifier.scrollEdgeContentFade(
        progress = { scrollEdge.value },
        headerHeight = top + 64.dp,
        headerTop = 0.dp,
        solidBackgroundColor = cleanBgFade(),
    )
    GlasmioListPage(
        modifier = fadeModifier,
        contentPadding = PaddingValues(top = top + 100.dp, bottom = 96.dp),
        state = listState,
    ) {
        groups.forEach { (label, entries) ->
            if (label.isNotEmpty()) item("h-$label") {
                GlasmioSectionTitle(label, Modifier.padding(start = 16.dp, top = 14.dp, bottom = 4.dp))
            }
            item("g-$label-${entries.firstOrNull()?.record?.id}") {
                GlassSurface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(18.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    GlasmioGroupedList(modifier = Modifier.fillMaxWidth(), framed = false) {
                        entries.forEachIndexed { index, e ->
                            RecentsRow(
                                item = e, showDivider = index != entries.lastIndex,
                                editing = editing, pendingDelete = pendingDelete,
                                onCall = onCall, onOpenDetail = onOpenDetail,
                                onMinus = onMinus, onDelete = onDelete,
                            )
                        }
                    }
                }
            }
        }
        if (!isDefault) {
            item("footer") {
                Column(Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("设为默认电话应用后，来电和通话中界面也会使用本应用。", fontSize = 13.sp,
                        color = LocalGlassColors.current.secondaryContent, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(10.dp))
                    GlasmioButton(onClick = vm::becomeDefaultDialer) {
                        Text("设为默认电话应用", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentsRow(
    item: RecentsItem.Entry,
    showDivider: Boolean,
    editing: Boolean,
    pendingDelete: Long?,
    onCall: (String) -> Unit,
    onOpenDetail: (RecentsItem.Entry) -> Unit,
    onMinus: (Long) -> Unit,
    onDelete: (Long) -> Unit,
) {
    val colors = LocalGlassColors.current
    val r = item.record
    val info = callType(r)
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().height(64.dp)
                .clickable { if (editing) onMinus(r.id) else onOpenDetail(item) }
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (editing) {
                SfIcon("minus.circle.fill", "标记删除", tint = IosRed, size = 24.dp,
                    modifier = Modifier.clickable { onMinus(r.id) })
                Spacer(Modifier.width(14.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    item.title, fontSize = 19.sp, fontWeight = FontWeight(450),
                    color = if (info.alert) IosRed else colors.content,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val showNumber = item.title != item.number
                    if (showNumber) {
                        Text(item.number, fontSize = 13.sp,
                            color = if (info.alert) IosRed else colors.secondaryContent,
                            maxLines = 1, modifier = Modifier.weight(1f, fill = false))
                    }
                    if (!item.subtitle.isNullOrEmpty()) {
                        Text((if (showNumber) " · " else "") + item.subtitle,
                            fontSize = 13.sp, color = colors.secondaryContent, maxLines = 1)
                    }
                }
            }
            if (editing && pendingDelete == r.id) {
                Box(Modifier.clip(CircleShape).background(IosRed).clickable { onDelete(r.id) }
                    .padding(horizontal = 20.dp, vertical = 10.dp)) {
                    Text("删除", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                }
            } else {
                Column(horizontalAlignment = Alignment.End) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SfIcon(info.symbol, info.label, size = 12.dp, tint = info.color)
                        Spacer(Modifier.width(4.dp))
                        Text(info.label, fontSize = 12.sp, color = info.color, fontWeight = FontWeight.Medium)
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(item.timeLabel, fontSize = 14.sp, color = colors.secondaryContent)
                }
            }
        }
        if (showDivider) HorizontalDivider(color = colors.separator, modifier = Modifier.padding(start = 16.dp))
    }
}

/** 点击最近通话行后弹出的详情：号码、类型、时间、归属地 + 呼叫/短信/复制/加联系人/删除。 */
@Composable
private fun CallDetailSheet(
    item: RecentsItem.Entry,
    onDismiss: () -> Unit,
    onCall: (String) -> Unit,
    onAddContact: (String) -> Unit,
    onDelete: (Long) -> Unit,
) {
    val colors = LocalGlassColors.current
    val context = LocalContext.current
    val r = item.record
    val info = callType(r)
    val dateTime = remember(r.date) {
        Instant.ofEpochMilli(r.date).atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("M月d日 HH:mm"))
    }
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.32f)).clickable(onClick = onDismiss))
        GlassSurface(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            shape = RoundedCornerShape(28.dp),
            emphasis = GlassEmphasis.Regular,
            contentAlignment = Alignment.TopCenter,
        ) {
        Column(
            Modifier.fillMaxWidth().clickable { }.padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.width(36.dp).height(4.dp).clip(CircleShape)
                .background(colors.secondaryContent.copy(alpha = 0.35f)))
            Spacer(Modifier.height(18.dp))
            Text(item.title, fontSize = 26.sp, fontWeight = FontWeight.Bold,
                color = if (info.alert) IosRed else colors.content, textAlign = TextAlign.Center, maxLines = 1)
            Spacer(Modifier.height(4.dp))
            Text(item.number, fontSize = 18.sp, color = colors.secondaryContent)
            if (!item.subtitle.isNullOrEmpty()) {
                Spacer(Modifier.height(3.dp))
                Text(item.subtitle!!, fontSize = 13.sp, color = colors.secondaryContent)
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                SfIcon(info.symbol, null, tint = info.color, size = 14.dp)
                Spacer(Modifier.width(5.dp))
                Text(info.label, fontSize = 14.sp, color = info.color, fontWeight = FontWeight.Medium)
                Spacer(Modifier.width(12.dp))
                Text(dateTime, fontSize = 14.sp, color = colors.secondaryContent)
            }
            if (r.duration > 0) {
                Spacer(Modifier.height(5.dp))
                val min = r.duration / 60; val sec = r.duration % 60
                Text(if (min > 0) "通话时长 ${min}分${sec}秒" else "通话时长 ${sec}秒",
                    fontSize = 13.sp, color = colors.secondaryContent)
            }
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                DetailAction("phone.fill", "呼叫", IosGreen) { onCall(r.number) }
                DetailAction("message.fill", "短信", colors.accent) {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(r.number)}")))
                    }
                }
                DetailAction("doc.on.clipboard", "复制", colors.secondaryContent) {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText("电话号码", r.number))
                    Toast.makeText(context, "号码已复制", Toast.LENGTH_SHORT).show()
                }
                DetailAction("person.badge.plus", "加联系人", colors.accent) { onAddContact(r.number) }
            }
            Spacer(Modifier.height(18.dp))
            HorizontalDivider(color = colors.separator)
            Row(Modifier.fillMaxWidth().height(48.dp).clickable { onDelete(r.id) },
                verticalAlignment = Alignment.CenterVertically) {
                SfIcon("trash.fill", null, tint = IosRed, size = 18.dp)
                Spacer(Modifier.width(10.dp))
                Text("删除这条通话记录", color = IosRed, fontSize = 16.sp)
            }
            Spacer(Modifier.height(6.dp))
            GlasmioButton(onClick = onDismiss) {
                Text("关闭", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
    }
}

@Composable
private fun DetailAction(symbol: String, label: String, color: Color, onClick: () -> Unit) {
    val colors = LocalGlassColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(74.dp)) {
        GlassSurface(
            modifier = Modifier.size(52.dp),
            shape = CircleShape,
            emphasis = GlassEmphasis.Regular,
            onClick = onClick,
        ) { SfIcon(symbol, label, tint = color, size = 24.dp) }
        Spacer(Modifier.height(6.dp))
        Text(label, fontSize = 12.sp, color = colors.secondaryContent, textAlign = TextAlign.Center, maxLines = 1)
    }
}

@Composable
private fun statusBarsTop(): Dp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

@Composable
private fun EmptyState(title: String, message: String, button: String?, onButton: (() -> Unit)?) {
    val colors = LocalGlassColors.current
    Column(Modifier.fillMaxWidth().padding(top = 160.dp).padding(horizontal = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = colors.content)
        Spacer(Modifier.height(6.dp))
        Text(message, fontSize = 15.sp, color = colors.secondaryContent, textAlign = TextAlign.Center)
        if (button != null && onButton != null) {
            Spacer(Modifier.height(16.dp))
            GlasmioButton(onClick = onButton) { Text(button, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
        }
    }
}

// ---------------- 通讯录 ----------------

@Composable
private fun ContactsPage(vm: PhoneViewModel, contacts: List<Contact>, onCall: (String) -> Unit) {
    val colors = LocalGlassColors.current
    if (Manifest.permission.READ_CONTACTS !in vm.permissions.value) {
        EmptyState("无法访问通讯录", "允许访问后，这里会显示你的联系人并支持搜索。", "允许访问") { vm.requestPermissions() }
        return
    }
    if (contacts.isEmpty()) {
        val searching = vm.searchQuery.collectAsStateWithLifecycle().value.isNotEmpty()
        EmptyState("没有联系人", if (searching) "没有匹配的联系人。" else "通讯录是空的，或者还没有同步。", null, null)
        return
    }
    val grouped = remember(contacts) { groupContacts(contacts) }
    val expanded by vm.expandedContact.collectAsStateWithLifecycle()
    val top = statusBarsTop()
    val listState = rememberLazyListState()
    val scrollEdge = rememberGlasmioHeaderScrollEdgeState(listState)
    GlasmioListPage(
        modifier = Modifier.scrollEdgeContentFade(
            progress = { scrollEdge.value }, headerHeight = top + 118.dp,
            headerTop = 0.dp, solidBackgroundColor = cleanBgFade(),
        ),
        contentPadding = PaddingValues(top = top + 154.dp, bottom = 96.dp),
        state = listState,
    ) {
        grouped.forEach { (letter, list) ->
            item("h-$letter") { GlasmioSectionTitle(letter, Modifier.padding(start = 16.dp, top = 14.dp, bottom = 4.dp)) }
            item("g-$letter") {
                GlassSurface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(18.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    GlasmioGroupedList(modifier = Modifier.fillMaxWidth(), framed = false) {
                        list.forEach { c ->
                            ContactRow(c, expanded = expanded == c.id,
                                onClick = { vm.expandedContact.value = if (expanded == c.id) null else c.id },
                                onCall = onCall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactRow(c: Contact, expanded: Boolean, onClick: () -> Unit, onCall: (String) -> Unit) {
    val colors = LocalGlassColors.current
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().height(52.dp).clickable(onClick = onClick).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(c)
            Spacer(Modifier.width(12.dp))
            Text(c.name, fontSize = 17.sp, color = colors.content, maxLines = 1,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            SfIcon("chevron.right", null, tint = colors.secondaryContent, size = 14.dp)
        }
        if (expanded) {
            c.numbers.forEach { n ->
                Row(Modifier.fillMaxWidth().padding(start = 58.dp, end = 16.dp).padding(bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(n.number, fontSize = 17.sp, color = IosGreen)
                        if (n.label != null) Text(n.label, fontSize = 13.sp, color = colors.secondaryContent)
                    }
                    GlassSurface(shape = CircleShape, emphasis = GlassEmphasis.Prominent,
                        navigationSurfaceColor = IosGreen, onClick = { onCall(n.number) }) {
                        SfIcon("phone.fill", "拨打 ${n.number}", tint = Color.White,
                            size = 16.dp, modifier = Modifier.padding(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun Avatar(c: Contact) {
    val context = LocalContext.current
    var bitmap by remember(c.photoUri) { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(c.photoUri) {
        c.photoUri?.let { uri ->
            bitmap = runCatching {
                context.contentResolver.openInputStream(Uri.parse(uri))?.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
        }
    }
    Box(Modifier.size(30.dp).clip(CircleShape).background(Color(0xFFBFBFCF)), contentAlignment = Alignment.Center) {
        val b = bitmap
        if (b != null) Image(b.asImageBitmap(), null, Modifier.fillMaxSize())
        else {
            // 取第一个 Unicode 码点（正确处理 emoji 代理对），动效测试版同款。
            val trimmed = c.name.trim()
            val initial = if (trimmed.isEmpty()) "?" else {
                val cp = trimmed.codePointAt(0)
                String(Character.toChars(cp))
            }
            Text(initial, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

private fun groupContacts(contacts: List<Contact>): List<Pair<String, List<Contact>>> {
    val bounds = listOf("阿", "八", "擦", "搭", "发", "噶", "哈", "击", "喀", "垃", "妈", "拿", "哦", "啪", "期", "然", "撒", "塌", "挖", "希", "压", "匝")
    val collator = Collator.getInstance(Locale.CHINA)
    fun letterOf(name: String): String {
        val ch = name.firstOrNull() ?: return "#"
        if (ch.isLetter() && ch.code < 128) return ch.uppercaseChar().toString()
        var i = 0
        while (i < bounds.size && collator.compare(ch.toString(), bounds[i]) >= 0) i++
        return if (i < 26) ('A' + i).toString() else "#"
    }
    val sorted = contacts.sortedWith(compareBy(collator::compare) { it.name })
    return sorted.groupBy { letterOf(it.name) }.toList().sortedBy { if (it.first == "#") 1 else 0 }
}

// ---------------- 全局搜索 ----------------

@Composable
private fun SearchPage(
    query: String,
    contacts: List<Contact>,
    recents: List<RecentsItem.Entry>,
    onQueryChange: (String) -> Unit,
    onCall: (String) -> Unit,
    onOpenDetail: (RecentsItem.Entry) -> Unit,
    onAddContact: () -> Unit,
) {
    val colors = LocalGlassColors.current
    val top = statusBarsTop()
    if (query.isBlank()) {
        Column(Modifier.fillMaxWidth().padding(top = top + 170.dp).padding(horizontal = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            SfIcon("magnifyingglass", null, tint = colors.secondaryContent, size = 42.dp)
            Spacer(Modifier.height(14.dp))
            Text("搜索", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = colors.content)
            Spacer(Modifier.height(6.dp))
            Text("输入姓名或号码，查找联系人与通话记录", fontSize = 14.sp,
                color = colors.secondaryContent, textAlign = TextAlign.Center)
            Spacer(Modifier.height(20.dp))
            GlasmioButton(onClick = onAddContact) {
                Text("新建联系人", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        return
    }
    if (contacts.isEmpty() && recents.isEmpty()) {
        EmptyState("没有结果", "换一个姓名或号码再试试。", null, null)
        return
    }
    val listState = rememberLazyListState()
    val scrollEdge = rememberGlasmioHeaderScrollEdgeState(listState)
    GlasmioListPage(
        modifier = Modifier.scrollEdgeContentFade(
            progress = { scrollEdge.value }, headerHeight = top + 118.dp,
            headerTop = 0.dp, solidBackgroundColor = cleanBgFade(),
        ),
        contentPadding = PaddingValues(top = top + 154.dp, bottom = 96.dp),
        state = listState,
    ) {
        if (contacts.isNotEmpty()) {
            item("h-sc") { GlasmioSectionTitle("联系人", Modifier.padding(start = 16.dp, top = 14.dp, bottom = 4.dp)) }
            item("g-sc") {
                GlassSurface(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(18.dp), contentAlignment = Alignment.TopCenter) {
                    GlasmioGroupedList(modifier = Modifier.fillMaxWidth(), framed = false) {
                        contacts.forEachIndexed { index, c ->
                            SearchContactRow(c, onCall = onCall)
                            if (index != contacts.lastIndex) HorizontalDivider(color = colors.separator,
                                modifier = Modifier.padding(start = 58.dp))
                        }
                    }
                }
            }
        }
        if (recents.isNotEmpty()) {
            item("h-sr") { GlasmioSectionTitle("最近通话", Modifier.padding(start = 16.dp, top = 14.dp, bottom = 4.dp)) }
            item("g-sr") {
                GlassSurface(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(18.dp), contentAlignment = Alignment.TopCenter) {
                    GlasmioGroupedList(modifier = Modifier.fillMaxWidth(), framed = false) {
                        recents.forEachIndexed { index, e ->
                            RecentsRow(item = e, showDivider = index != recents.lastIndex,
                                editing = false, pendingDelete = null,
                                onCall = {}, onOpenDetail = onOpenDetail, onMinus = {}, onDelete = {})
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchContactRow(c: Contact, onCall: (String) -> Unit) {
    val colors = LocalGlassColors.current
    val n = c.numbers.firstOrNull()?.number ?: return
    Row(Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Avatar(c)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(c.name, fontSize = 17.sp, color = colors.content, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(n, fontSize = 13.sp, color = colors.secondaryContent, maxLines = 1)
        }
        GlassSurface(modifier = Modifier.size(38.dp), shape = CircleShape,
            emphasis = GlassEmphasis.Prominent, navigationSurfaceColor = IosGreen, onClick = { onCall(n) }) {
            SfIcon("phone.fill", "拨打", tint = Color.White, size = 18.dp)
        }
    }
}

// ---------------- 设置 ----------------

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    GlassSurface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(18.dp),
        contentAlignment = Alignment.TopCenter,
    ) { content() }
}

@Composable
private fun SettingsPage(vm: PhoneViewModel) {
    val colors = LocalGlassColors.current
    val mode by vm.darkMode.collectAsStateWithLifecycle()
    val isDefault by vm.isDefaultDialer.collectAsStateWithLifecycle()
    val top = statusBarsTop()
    val listState = rememberLazyListState()
    val scrollEdge = rememberGlasmioHeaderScrollEdgeState(listState)
    GlasmioListPage(
        modifier = Modifier.scrollEdgeContentFade(
            progress = { scrollEdge.value }, headerHeight = top + 64.dp,
            headerTop = 0.dp, solidBackgroundColor = cleanBgFade(),
        ),
        contentPadding = PaddingValues(top = top + 100.dp, bottom = 96.dp),
        state = listState,
    ) {
        item("h-look") { GlasmioSectionTitle("外观", Modifier.padding(start = 16.dp, top = 14.dp, bottom = 4.dp)) }
        item("g-look") {
            SettingsCard {
                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                    Text("深色模式", fontSize = 16.sp, color = colors.content, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("跟随系统", "浅色", "深色").forEachIndexed { i, label ->
                            val selected = mode == i
                            GlassSurface(
                                modifier = Modifier.weight(1f).height(42.dp),
                                shape = RoundedCornerShape(12.dp),
                                emphasis = if (selected) GlassEmphasis.Prominent else GlassEmphasis.Regular,
                                onClick = { vm.setDarkMode(i) },
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    SfIcon(when (i) { 0 -> "gear"; 1 -> "sun.max.fill"; else -> "moon.fill" },
                                        null, tint = if (selected) Color.White else colors.secondaryContent, size = 15.dp)
                                    Spacer(Modifier.width(4.dp))
                                    Text(label, fontSize = 12.sp,
                                        color = if (selected) Color.White else colors.content,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
        item("h-dialer") { GlasmioSectionTitle("电话", Modifier.padding(start = 16.dp, top = 14.dp, bottom = 4.dp)) }
        item("g-dialer") {
            SettingsCard {
                GlasmioGroupedList(modifier = Modifier.fillMaxWidth(), framed = false) {
                    SettingsRow("设为默认电话应用",
                        if (isDefault) "当前已是默认电话应用" else "接管来电与通话中界面", "phone.fill") {
                        if (!isDefault) vm.becomeDefaultDialer()
                    }
                    HorizontalDivider(color = colors.separator, modifier = Modifier.padding(start = 16.dp))
                    SettingsRow("重新申请权限", "通话记录 / 通讯录 / 拨打电话", "checkmark") {
                        vm.requestPermissions()
                    }
                }
            }
        }
        item("h-about") { GlasmioSectionTitle("关于", Modifier.padding(start = 16.dp, top = 14.dp, bottom = 4.dp)) }
        item("g-about") {
            SettingsCard {
                Column {
                    GlasmioGroupedList(modifier = Modifier.fillMaxWidth(), framed = false) {
                        SettingsRow("版本", "iOS 26/27 风格拨号器 · 1.0.13", "info.circle") {}
                    }
                    Text(
                        "酷安 YNKNL APP 免费使用禁止资源倒狗作为产品附带出售",
                        fontSize = 12.sp, color = colors.secondaryContent,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsRow(title: String, subtitle: String, symbol: String, onClick: () -> Unit) {
    val colors = LocalGlassColors.current
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        SfIcon(symbol, null, tint = colors.accent, size = 20.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, color = colors.content)
            Text(subtitle, fontSize = 12.sp, color = colors.secondaryContent)
        }
        SfIcon("chevron.right", null, tint = colors.secondaryContent, size = 14.dp)
    }
}

// ---------------- 键盘 ----------------

@Composable
private fun KeypadOverlay(
    number: String,
    onDigit: (String) -> Unit,
    onPlus: () -> Unit,
    onBackspace: () -> Unit,
    onCall: () -> Unit,
    matches: List<Pair<Contact, String>>,
    canReadContacts: Boolean,
    onPickNumber: (String) -> Unit,
    onCallNumber: (String) -> Unit,
    onAddContact: (String) -> Unit,
) {
    val colors = LocalGlassColors.current
    val haptic = LocalHapticFeedback.current
    val tone = remember { android.media.ToneGenerator(android.media.AudioManager.STREAM_DTMF, 80) }
    DisposableEffect(Unit) { onDispose { tone.release() } }
    fun play(d: String) {
        val t = when (d) {
            "0" -> android.media.ToneGenerator.TONE_DTMF_0; "1" -> android.media.ToneGenerator.TONE_DTMF_1
            "2" -> android.media.ToneGenerator.TONE_DTMF_2; "3" -> android.media.ToneGenerator.TONE_DTMF_3
            "4" -> android.media.ToneGenerator.TONE_DTMF_4; "5" -> android.media.ToneGenerator.TONE_DTMF_5
            "6" -> android.media.ToneGenerator.TONE_DTMF_6; "7" -> android.media.ToneGenerator.TONE_DTMF_7
            "8" -> android.media.ToneGenerator.TONE_DTMF_8; "9" -> android.media.ToneGenerator.TONE_DTMF_9
            "*" -> android.media.ToneGenerator.TONE_DTMF_S; else -> android.media.ToneGenerator.TONE_DTMF_P
        }
        runCatching { tone.startTone(t, 120) }
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
    val keySize = 74.dp
    val hGap = 22.dp
    val vGap = 10.dp
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(bottom = 88.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // 联想区放进 weight(1f) 的浮层并贴底：不占固定高度，输入号码后键盘位置恒定。
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
            when {
                number.isNotEmpty() && matches.isNotEmpty() -> {
                    val shown = matches.take(3)
                    Column(Modifier.fillMaxWidth()) {
                        GlassSurface(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(20.dp),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                shown.forEachIndexed { index, (c, n) ->
                                    Row(
                                        Modifier.fillMaxWidth().clickable { onPickNumber(n) }
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(c.name, fontSize = 16.sp, color = colors.content, maxLines = 1)
                                            Text(n, fontSize = 13.sp, color = colors.secondaryContent, maxLines = 1)
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        GlassSurface(shape = CircleShape, emphasis = GlassEmphasis.Prominent,
                                            navigationSurfaceColor = IosGreen, onClick = { onCallNumber(n) }) {
                                            SfIcon("phone.fill", "拨打 ${c.name}", tint = Color.White,
                                                size = 16.dp, modifier = Modifier.padding(8.dp))
                                        }
                                    }
                                    if (index != shown.lastIndex) HorizontalDivider(color = colors.separator,
                                        modifier = Modifier.padding(start = 16.dp))
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                }
                number.isNotEmpty() && !canReadContacts -> Text(
                    "允许访问通讯录后，输入号码会显示匹配的联系人",
                    fontSize = 13.sp, color = colors.secondaryContent,
                    modifier = Modifier.padding(bottom = 20.dp, start = 24.dp, end = 24.dp),
                    textAlign = TextAlign.Center,
                )
                number.isNotEmpty() -> {
                    // 没有匹配的联系人时，直接把当前号码存成新联系人
                    GlassSurface(
                        modifier = Modifier.padding(bottom = 18.dp),
                        shape = RoundedCornerShape(14.dp),
                        onClick = { onAddContact(number) },
                    ) {
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            SfIcon("person.badge.plus", null, tint = colors.accent, size = 18.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("将 $number 添加为联系人", fontSize = 15.sp, color = colors.content)
                        }
                    }
                }
            }
        }
        // 未输入时保持空白，不显示「输入号码」占位提示；输入后显示号码。
        Box(Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
            if (number.isNotEmpty()) {
                Text(number, color = colors.content, maxLines = 1,
                    fontSize = when { number.length <= 12 -> 32.sp; number.length <= 18 -> 26.sp; else -> 22.sp })
            }
        }
        Spacer(Modifier.height(10.dp))
        val keys = listOf(
            "1" to "", "2" to "ABC", "3" to "DEF", "4" to "GHI", "5" to "JKL", "6" to "MNO",
            "7" to "PQRS", "8" to "TUV", "9" to "WXYZ", "*" to "", "0" to "+", "#" to "",
        )
        Column(verticalArrangement = Arrangement.spacedBy(vGap)) {
            keys.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(hGap, Alignment.CenterHorizontally)) {
                    row.forEach { (d, l) ->
                        Key(d, l, keySize, onDigit = { play(d); onDigit(d) }, onLong = if (d == "0") onPlus else null)
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(hGap, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.size(keySize))
                GlassSurface(
                    modifier = Modifier.size(keySize), shape = CircleShape, emphasis = GlassEmphasis.Prominent,
                    navigationSurfaceColor = IosGreen, enabled = number.isNotEmpty(), onClick = onCall,
                ) {
                    // 用用户提供的 iOS 风格听筒 path（自绘），固定白色实心。
                    // SfIcon 走的是 Glasmio 字体 glyph，不会用到自定义 path，故这里显式自绘。
                    val handset = SfSymbols.resolve("phone.fill")
                    if (handset != null) {
                        Image(
                            painter = rememberVectorPainter(handset),
                            contentDescription = "拨打",
                            modifier = Modifier.size(30.dp),
                            colorFilter = ColorFilter.tint(Color.White),
                        )
                    } else {
                        SfIcon("phone.fill", "拨打", tint = Color.White, size = 30.dp)
                    }
                }
                Box(Modifier.size(keySize), contentAlignment = Alignment.Center) {
                    if (number.isNotEmpty()) GlasmioIconButton(onClick = onBackspace, size = 60.dp) {
                        SfIcon("delete.left", "删除", tint = colors.content, size = 26.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun Key(digit: String, letters: String, size: Dp, onDigit: () -> Unit, onLong: (() -> Unit)?) {
    val colors = LocalGlassColors.current
    GlassSurface(modifier = Modifier.size(size), shape = CircleShape, onClick = onDigit, onLongClick = onLong) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(digit, fontSize = 32.sp, color = colors.content)
            if (letters.isNotEmpty()) Text(letters, fontSize = 10.sp, color = colors.content,
                letterSpacing = 2.sp, fontWeight = FontWeight.Medium)
        }
    }
}
