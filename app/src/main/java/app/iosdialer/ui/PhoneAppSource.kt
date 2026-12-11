package app.iosdialer.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.scene.Scene
import app.iosdialer.PhoneViewModel
import app.iosdialer.RecentsItem
import app.iosdialer.Tab
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosPageHorizontalPadding
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.glasmioMenuAnchor
import io.github.neoruaa.glasmio.glass.GlasmioBackdropProvider
import io.github.neoruaa.glasmio.glass.GlasmioBackdropHost
import io.github.neoruaa.glasmio.glass.GlasmioMenuAnchorState
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberLayerBackdrop
import io.github.neoruaa.glasmio.icons.GlasmioIconProvider
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.icons.SfSymbol
import io.github.neoruaa.glasmio.scaffold.GlasmioHeaderAction
import io.github.neoruaa.glasmio.scaffold.GlasmioHeaderGroup
import io.github.neoruaa.glasmio.scaffold.GlasmioHeaderScrollState
import io.github.neoruaa.glasmio.scaffold.GlasmioHeaderSpec
import io.github.neoruaa.glasmio.scaffold.GlasmioNavigationOperation
import io.github.neoruaa.glasmio.scaffold.GlasmioNavigationScaffold
import io.github.neoruaa.glasmio.scaffold.GlasmioPageTitle
import io.github.neoruaa.glasmio.scaffold.navigation.GlasmioNavDisplay
import io.github.neoruaa.glasmio.scaffold.navigation.GlasmioNavHeaderMotion
import io.github.neoruaa.glasmio.scaffold.navigation.iosPopTransitionSpec
import io.github.neoruaa.glasmio.scaffold.navigation.iosPredictivePopTransitionSpec
import io.github.neoruaa.glasmio.scaffold.navigation.iosTransitionSpec
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioNavigationScrollState
import io.github.neoruaa.glasmio.ui.CompactBottomControlSize
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonRole
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonSpec
import io.github.neoruaa.glasmio.ui.GlasmioAlertDialog
import io.github.neoruaa.glasmio.ui.GlasmioCascadingMenu
import io.github.neoruaa.glasmio.ui.GlasmioCascadingMenuItem
import io.github.neoruaa.glasmio.ui.GlasmioTabItem
import io.github.neoruaa.glasmio.ui.GlasmioTabBarDefaults
import io.github.neoruaa.glasmio.ui.NavigationBarSurfaceHeight
import io.github.neoruaa.glasmio.scaffold.GlasmioNavigationBarWithTrailingItem
import io.github.neoruaa.glasmio.scaffold.glasmioNavigationScrollHint
import kotlinx.coroutines.launch
import java.util.UUID

val IosGreen = Color(0xFF34C759)
val IosRed = Color(0xFFFF3B30)
val IosBlue = Color(0xFF007AFF)
internal val BlockedOrange = Color(0xFFFF9500)

/** 页面标题文案：全部走共享工具栏的 GlasmioHeaderSpec。 */
private val Tab.title: String
    get() = when (this) {
        Tab.Recents -> "最近"
        Tab.Contacts -> "通讯录"
        Tab.Keypad -> ""
        Tab.Search -> "搜索"
        Tab.Settings -> "设置"
    }

/** 顶部标签对应的根路由。Search / Settings 是压栈页面。 */
private val rootTabs = listOf(Tab.Recents, Tab.Contacts, Tab.Keypad)
private const val RouteSearch = "search"
private const val RouteSettings = "settings"
private const val RouteDetail = "detail"

private fun Tab.route(): String = when (this) {
    Tab.Recents -> "recents"
    Tab.Contacts -> "contacts"
    Tab.Keypad -> "keypad"
    Tab.Search -> RouteSearch
    Tab.Settings -> RouteSettings
}

/** 号码归一化：只留数字并取后 11 位，把同一号码的不同写法归到一起。 */
private fun normalizeDialKey(raw: String): String = raw.filter { it.isDigit() }.takeLast(11)

private fun String.routeName(): String = substringBefore('#')
private fun String.routeId(): Long? = substringAfter('#', "").toLongOrNull()
private fun routeKey(route: String, level: Int) = "$route#${UUID.randomUUID()}#$level"

@Composable
internal fun pageBackground(): Color =
    if (LocalGlassColors.current.isDark) Color(0xFF1C1C1E) else Color(0xFFF3F2F8)

/**
 * 拨号器外壳：主题与图标解析器。
 */
@Composable
fun PhoneApp(vm: PhoneViewModel, showIntro: Boolean, onIntroDone: (Boolean) -> Unit) {
    val systemDark = isSystemInDarkThemeCompat()
    val mode by vm.darkMode.collectAsStateWithLifecycle()
    val isDark = when (mode) { 1 -> false; 2 -> true; else -> systemDark }
    val context = LocalContext.current
    androidx.compose.runtime.LaunchedEffect(isDark) {
        val activity = context as? android.app.Activity ?: return@LaunchedEffect
        runCatching {
            androidx.core.view.WindowCompat.getInsetsController(activity.window, activity.window.decorView)
                .isAppearanceLightStatusBars = !isDark
        }
    }
    // 液态强度与折射开关真正作用到源码材质：GlassAppearance 是 Glasmio 的材质总闸。
    val diffusion by vm.glassDiffusion.collectAsStateWithLifecycle()
    val liquidEnabled by vm.liquidGlassEnabled.collectAsStateWithLifecycle()
    val fontScale by vm.fontScale.collectAsStateWithLifecycle()
    val appearance = remember(isDark, diffusion, liquidEnabled) {
        io.github.neoruaa.glasmio.core.GlassAppearance(
            liquidGlassEnabled = liquidEnabled,
            reduceTransparency = false,
            glassDiffusion = diffusion,
        )
    }
    // 全局字体缩放：覆盖 LocalDensity.fontScale，所有 sp 字号按比例缩放。
    val baseDensity = androidx.compose.ui.platform.LocalDensity.current
    val scaledDensity = androidx.compose.ui.unit.Density(
        density = baseDensity.density,
        fontScale = baseDensity.fontScale * fontScale,
    )
    GlasmioIconProvider(resolver = SfSymbols) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.ui.platform.LocalDensity provides scaledDensity,
        ) {
            GlasmioTheme(isDark = isDark, appearance = appearance) {
                PhoneShell(vm, showIntro, onIntroDone)
            }
        }
    }
}

@Composable
private fun isSystemInDarkThemeCompat(): Boolean = androidx.compose.foundation.isSystemInDarkTheme()

/**
 * 主骨架：完全按 glasmio 源码 sample 的范式组织。
 *
 * - GlasmioNavigationScaffold 提供共享工具栏（标题折叠、导航按钮、菜单锚点）与 headerPadding；
 * - GlasmioDecoratedNavDisplay 负责页面压栈 / 返回 / 侧滑返回的 iOS 转场；
 * - 每个页面自己套 GlasmioBackdropProvider(纯色 CanvasBackdrop) + GlasmioPageBody，顶部模糊由 GlasmioPageBody 提供；
 * - dock 用源码 GlasmioNavigationBarWithTrailingItem，收展进度绑定当前页滚动容器。
 */
@Composable
private fun PhoneShell(
    vm: PhoneViewModel,
    showIntro: Boolean,
    onIntroDone: (Boolean) -> Unit,
) {
    val colors = LocalGlassColors.current
    val recents by vm.recents.collectAsStateWithLifecycle()
    val recentsFilter by vm.recentsFilter.collectAsStateWithLifecycle()
    val contacts by vm.contacts.collectAsStateWithLifecycle()
    val number by vm.number.collectAsStateWithLifecycle()
    val editing by vm.editing.collectAsStateWithLifecycle()
    val globalQuery by vm.globalQuery.collectAsStateWithLifecycle()
    val dialpadMatches by vm.dialpadMatches.collectAsStateWithLifecycle()
    val searchContacts by vm.searchContacts.collectAsStateWithLifecycle()
    val searchRecents by vm.searchRecents.collectAsStateWithLifecycle()
    val detail by vm.detailEntry.collectAsStateWithLifecycle()
    // 收集权限状态：否则 RecentsPageSource 直接读 vm.permissions.value 时不会重组，
    // 导致「允许访问」点了 / 系统授权返回后提示卡住不消失。
    val grantedPermissions by vm.permissions.collectAsStateWithLifecycle()
    val recentsReady by vm.recentsReady.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var pendingClear by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Long?>(null) }
    var showMore by remember { mutableStateOf(false) }
    val moreAnchor = remember { GlasmioMenuAnchorState() }

    // 每个根标签一条独立返回栈，切换标签不丢页面状态（与源码 sample 一致）。
    val topLevelRoute = remember(rootTabs) { rootTabs.map { it.route() } }
    val tabStacks = rememberSaveable(
        saver = listSaver<Map<String, SnapshotStateList<String>>, String>(
            save = { stacks -> topLevelRoute.map { stacks.getValue(it).joinToString("\n") } },
            restore = { saved ->
                topLevelRoute.mapIndexed { index, route ->
                    val keys = saved.getOrNull(index)?.split('\n')
                    route to (keys?.takeIf { it.firstOrNull() == route } ?: listOf(route)).toMutableStateList()
                }.toMap()
            },
        ),
    ) { topLevelRoute.associateWith { mutableStateListOf(it) } }

    var selectedRoute by rememberSaveable { mutableStateOf(Tab.Recents.route()) }
    val activeStack = tabStacks.getValue(selectedRoute)
    val currentKey = activeStack.last()
    val currentRoute = rememberUpdatedState(currentKey.routeName())
    val retainedRootKeys = remember(tabStacks) {
        tabStacks.values.mapNotNull { it.firstOrNull() }.toSet()
    }

    val headerEntries = remember { mutableMapOf<String, DialerHeaderEntry>() }
    fun headerEntry(key: String) = headerEntries.getOrPut(key) { DialerHeaderEntry() }
    val navigationScrollState = rememberGlasmioNavigationScrollState(
        scrollState = headerEntry(currentKey).pageScroll,
        enabled = true,
        scrollableRangePx = { 4000f },
    )
    val navigationBackdrop = rememberLayerBackdrop()
    val headerMotion = remember {
        GlasmioNavHeaderMotion(currentKey) { from, to, pop ->
            val fromRoot = (from as String).routeName() in retainedRootKeys
            val toRoot = (to as String).routeName() in retainedRootKeys
            when {
                fromRoot && toRoot -> GlasmioNavigationOperation.Tab
                pop -> GlasmioNavigationOperation.Pop
                else -> GlasmioNavigationOperation.Push
            }
        }
    }

    fun navigate(route: String) {
        val stack = tabStacks.getValue(selectedRoute)
        if (stack.last().routeName() != route) stack.add(routeKey(route, stack.size))
    }

    fun navigateBack() {
        val stack = tabStacks.getValue(selectedRoute)
        if (stack.size > 1) {
            stack.removeAt(stack.lastIndex)
            vm.detailEntry.value = null
        } else if (selectedRoute != Tab.Recents.route()) {
            selectedRoute = Tab.Recents.route()
        }
    }

    fun selectTab(tab: Tab) {
        val route = tab.route()
        if (route in topLevelRoute) {
            if (route == selectedRoute) {
                val stack = tabStacks.getValue(route)
                if (stack.size > 1) stack.subList(1, stack.size).clear()
            } else selectedRoute = route
        } else navigate(route)
    }

    val bottomPadding = androidx.compose.foundation.layout.WindowInsets.navigationBars
        .asPaddingValues().calculateBottomPadding() + NavigationBarSurfaceHeight + 8.dp

    val headerSpec: @Composable (Any) -> GlasmioHeaderSpec = { entryKey ->
        val key = entryKey as String
        val route = key.routeName()
        val tab = Tab.values().firstOrNull { it.route() == route }
        val entry = headerEntry(key)
        GlasmioHeaderSpec(
            title = when {
                route == RouteDetail -> "通话详情"
                route == RouteSearch -> "搜索"
                route == RouteSettings -> "设置"
                tab != null -> tab.title
                else -> ""
            },
            leading = if (route in topLevelRoute) emptyList() else listOf(
                GlasmioHeaderGroup(
                    key = "navigation",
                    actions = listOf(
                        GlasmioHeaderAction(
                            key = "navigation.back",
                            visualKey = "chevron.backward",
                            contentDescription = "返回",
                            onClick = ::navigateBack,
                        ) { SfIcon("arrow.up.left", "返回", tint = colors.accent, size = 18.dp) },
                    ),
                ),
            ),
            // 「更多」按钮移入居中的 topBar 三元组，这里不再重复放置。
            trailing = emptyList(),
            scrollState = if (route in topLevelRoute) entry.scroll else null,
        )
    }

    GlasmioNavigationScaffold(
        contentBackdrop = navigationBackdrop,
        motion = headerMotion,
        header = headerSpec,
        // 三元素分散：编辑贴左、分段居中、菜单贴右；分段以屏幕为绝对中心。
        // topBarPreferredWidth 给最大可用宽度，让 Box 的 fillMaxWidth 覆盖整行。
        topBarPreferredWidth = if (currentRoute.value == Tab.Recents.route()) 320.dp else null,
        topBar = if (currentRoute.value == Tab.Recents.route()) {
            { _ ->
                Box(
                    modifier = Modifier.height(40.dp).fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    // 编辑入口：贴左，距屏幕边 IosPageHorizontalPadding。
                    GlassSurface(
                        modifier = Modifier.align(Alignment.CenterStart)
                            .size(width = 54.dp, height = 40.dp),
                        shape = com.kyant.capsule.ContinuousRoundedRectangle(20.dp),
                        onClick = {
                            vm.editing.value = !editing
                            if (!vm.editing.value) pendingDelete = null
                        },
                    ) {
                        Text(
                            if (editing) "完成" else "编辑",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.accent,
                            maxLines = 1,
                        )
                    }
                    // 分段条：屏幕正中，Glasmio 原生液态玻璃滑块。
                    GlassSegmented(
                        labels = listOf("所有", "未接来电"),
                        selected = recentsFilter,
                        onSelect = { vm.recentsFilter.value = it },
                        isDark = colors.isDark,
                        modifier = Modifier.width(140.dp),
                    )
                    // 更多菜单：贴右，与编辑对称，锚点绑到自身。
                    GlassSurface(
                        modifier = Modifier.align(Alignment.CenterEnd)
                            .size(40.dp)
                            .glasmioMenuAnchor(moreAnchor),
                        shape = CircleShape,
                        onClick = { showMore = true },
                    ) {
                        SfIcon("ellipsis", "更多选项", tint = colors.accent, size = 20.dp)
                    }
                }
            }
        } else null,
        bottomBar = {
            GlasmioBackdropProvider(navigationBackdrop) {
                DialerDock(
                    selected = Tab.values().firstOrNull { it.route() == selectedRoute } ?: Tab.Recents,
                    onSelect = ::selectTab,
                    navState = navigationScrollState,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        },
    ) { headerPadding ->
        CompositionLocalProvider(LocalDialerBodyPadding provides headerPadding) {
            val entryProvider: (String) -> NavEntry<String> = { entryKey ->
                NavEntry(key = entryKey, contentKey = entryKey) {
                    val route = entryKey.routeName()
                    CompositionLocalProvider(LocalDialerHeaderEntry provides headerEntry(entryKey)) {
                        // 采样源用 CanvasBackdrop：页面底色本身就是纯色，用 LayerBackdrop
                        // 会让它每帧整屏离屏录制并让页面内每个玻璃面板失效重录（滚动卡顿主因）。
                        // CanvasBackdrop 只在面板自己那一小块里画底色，玻璃像素完全一致。
                        // perf_page_backdrop=false 时退回旧的 GlasmioBackdropHost，便于真机 A/B。
                        val pageContent: @Composable () -> Unit = {
                            Box(Modifier.fillMaxSize().background(pageBackdropBrush())) {
                                when (route) {
                                        Tab.Recents.route() -> RecentsPageSource(
                                            vm = vm,
                                            items = recents,
                                            recentsFilter = recentsFilter,
                                            editing = editing,
                                            pendingDelete = pendingDelete,
                                            headerPadding = headerPadding,
                                            bottomPadding = bottomPadding,
                                            onCall = { PhoneViewModel.call(context, it) },
                                            onOpenDetail = { e -> vm.detailEntry.value = e; navigate(RouteDetail) },
                                            onMinus = { pendingDelete = if (pendingDelete == it) null else it },
                                            onDelete = { vm.delete(it); pendingDelete = null },
                                            canReadCallLog = android.Manifest.permission.READ_CALL_LOG in grantedPermissions,
                                            dataReady = recentsReady,
                                        )
                                        Tab.Contacts.route() -> ContactsPageSource(
                                            vm = vm,
                                            contacts = contacts,
                                            headerPadding = headerPadding,
                                            bottomPadding = bottomPadding,
                                            onCall = { PhoneViewModel.call(context, it) },
                                        )
                                        Tab.Keypad.route() -> KeypadPageSource(
                                            number = number,
                                            onDigit = vm::appendDigit,
                                            onPlus = vm::appendPlus,
                                            onBackspace = vm::backspace,
                                            onClearAll = { vm.setNumber("") },
                                            onCall = { PhoneViewModel.call(context, number) },
                                            matches = dialpadMatches,
                                            canReadContacts = vm.hasPermission(android.Manifest.permission.READ_CONTACTS),
                                            headerPadding = headerPadding,
                                            bottomPadding = bottomPadding,
                                            onPickNumber = vm::setNumber,
                                            onCallNumber = { PhoneViewModel.call(context, it) },
                                            onAddContact = { vm.addContact(it) },
                                        )
                                        RouteSearch -> SearchPageSource(
                                            query = globalQuery,
                                            contacts = searchContacts,
                                            recents = searchRecents,
                                            headerPadding = headerPadding,
                                            bottomPadding = bottomPadding,
                                            onCall = { PhoneViewModel.call(context, it) },
                                            onOpenDetail = { e -> vm.detailEntry.value = e; navigate(RouteDetail) },
                                            onAddContact = { vm.addContact("") },
                                        )
                                        RouteSettings -> SettingsPageSource(
                                            vm = vm,
                                            headerPadding = headerPadding,
                                            bottomPadding = bottomPadding,
                                        )
                                        RouteDetail -> {
                                            // 同一号码的历史通话：号码归一化后匹配，
                                            // 与系统拨号详情页一致，把该号码的全部记录都列出来。
                                            val current = detail
                                            val key = current?.number?.let(::normalizeDialKey)
                                            val history = if (current == null || key == null) emptyList()
                                            else recents.asSequence()
                                                .filterIsInstance<RecentsItem.Entry>()
                                                .filter { normalizeDialKey(it.number) == key }
                                                .sortedByDescending { it.record.date }
                                                .toList()
                                            CallDetailPageSource(
                                                entry = current,
                                                headerPadding = headerPadding,
                                                bottomPadding = bottomPadding,
                                                onCall = { PhoneViewModel.call(context, it) },
                                                onAddContact = { vm.addContact(it) },
                                                onDelete = { vm.delete(it); navigateBack() },
                                                history = history,
                                            )
                                        }
                                    }
                                GlasmioPageTitle(entryKey)
                            }
                        }
                        if (perfPageBackdropStatic) {
                            GlasmioBackdropProvider(rememberPageSampledBackdrop()) { pageContent() }
                        } else {
                            GlasmioBackdropHost(
                                modifier = Modifier.fillMaxSize(),
                                sampledContent = {
                                    Box(Modifier.fillMaxSize().background(pageBackdropBrush()))
                                },
                                overlayContent = { Box(Modifier.fillMaxSize()) { pageContent() } },
                            )
                        }
                    }
                }
            }

            val layoutDirection = androidx.compose.ui.platform.LocalLayoutDirection.current
            val density = androidx.compose.ui.platform.LocalDensity.current.density
            // 左右滑动切换根标签（最近 / 通讯录 / 键盘），带跟手过渡动画：
            // 拖动时整页跟着手指位移并轻微缩放，松手后按位移比例或甩动速度决定
            // 「切到相邻页」还是「回弹原位」，不再是一松手就瞬间跳过去。
            // 只在这三个根页面之间生效；已压栈的页面（搜索/设置/详情）保持 iOS 边缘侧滑返回。
            val swipeDensity = androidx.compose.ui.platform.LocalDensity.current
            val pageWidthPx = with(swipeDensity) { 360.dp.toPx() }
            val onRootTab = selectedRoute in topLevelRoute
            val currentIndex = rootTabs.indexOfFirst { it.route() == selectedRoute }
            val hasNext = currentIndex in 0 until rootTabs.lastIndex
            val hasPrev = currentIndex > 0
            // 拖动进度：-1 = 完全滑到下一页，+1 = 完全滑到上一页，0 = 静止。
            val dragProgress = remember { androidx.compose.animation.core.Animatable(0f) }
            var dragTarget by remember { mutableStateOf(0) }
            val scopeSwipe = androidx.compose.runtime.rememberCoroutineScope()

            val tabSwipe = Modifier.pointerInput(selectedRoute, onRootTab) {
                if (!onRootTab) return@pointerInput
                var accumulated = 0f
                detectHorizontalDragGestures(
                    onDragStart = {
                        accumulated = 0f
                        dragTarget = 0
                    },
                    onDragCancel = {
                        scopeSwipe.launch { dragProgress.animateTo(0f, spring(0.85f, 400f)) }
                        dragTarget = 0
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        accumulated += dragAmount
                        // 往没有页的方向拖时加阻尼，产生「拉不动」的手感。
                        val goingNext = accumulated < 0f
                        val allowed = if (goingNext) hasNext else hasPrev
                        val raw = (accumulated / pageWidthPx).coerceIn(-1f, 1f)
                        scopeSwipe.launch {
                            dragProgress.snapTo(if (allowed) raw else raw * 0.28f)
                        }
                    },
                    onDragEnd = {
                        val p = dragProgress.value
                        val flick = accumulated
                        val goNext = (p < -0.32f || flick < -pageWidthPx * 0.55f) && hasNext
                        val goPrev = (p > 0.32f || flick > pageWidthPx * 0.55f) && hasPrev
                        when {
                            goNext -> {
                                dragTarget = -1
                                scopeSwipe.launch {
                                    dragProgress.animateTo(-1f, tween(160))
                                    selectTab(rootTabs[currentIndex + 1])
                                    dragProgress.snapTo(0f)
                                    dragTarget = 0
                                }
                            }
                            goPrev -> {
                                dragTarget = 1
                                scopeSwipe.launch {
                                    dragProgress.animateTo(1f, tween(160))
                                    selectTab(rootTabs[currentIndex - 1])
                                    dragProgress.snapTo(0f)
                                    dragTarget = 0
                                }
                            }
                            else -> scopeSwipe.launch {
                                dragProgress.animateTo(0f, spring(0.82f, 380f))
                            }
                        }
                        accumulated = 0f
                    },
                )
            }

            // 跟手视觉：整页横向位移 + 轻微缩小 + 透明度衰减，与 iOS 页面切换的观感一致。
            val swipeVisual = Modifier.graphicsLayer {
                val p = dragProgress.value
                translationX = p * size.width * 0.34f
                val shrink = 1f - kotlin.math.abs(p) * 0.035f
                scaleX = shrink
                scaleY = shrink
                alpha = 1f - kotlin.math.abs(p) * 0.18f
            }

            GlasmioNavDisplay(
                motion = headerMotion,
                backStack = activeStack,
                modifier = Modifier.fillMaxSize().then(swipeVisual).then(tabSwipe),
                retainedTabKeys = retainedRootKeys,
                onBack = ::navigateBack,
                entryProvider = entryProvider,
                transitionSpec = {
                    if (usesTabTransition(retainedRootKeys)) fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                    else iosTransitionSpec<String>(layoutDirection, density).invoke(this)
                },
                popTransitionSpec = {
                    if (usesTabTransition(retainedRootKeys)) fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                    else iosPopTransitionSpec<String>(layoutDirection, density).invoke(this)
                },
                predictivePopTransitionSpec = { edge ->
                    if (usesTabTransition(retainedRootKeys)) fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                    else iosPredictivePopTransitionSpec<String>(layoutDirection, density).invoke(this, edge)
                },
            )
        }
    }

    GlasmioBackdropProvider(navigationBackdrop) {
        if (showMore && currentRoute.value == Tab.Recents.route()) {
            GlasmioCascadingMenu(
                anchorBounds = moreAnchor.bounds,
                menuAnchorState = moreAnchor,
                items = listOf(
                    GlasmioCascadingMenuItem(
                        title = "新建联系人",
                        systemName = "plus",
                        onClick = { vm.addContact("") },
                    ),
                    GlasmioCascadingMenuItem(
                        title = "设置",
                        systemName = "gear",
                        onClick = { navigate(RouteSettings) },
                    ),
                ),
                title = "更多选项",
                expandedDescription = "已展开",
                collapsedDescription = "已收起",
                onDismiss = { showMore = false },
            )
        }

        if (pendingClear) {
            GlasmioAlertDialog(
                onDismissRequest = { pendingClear = false },
                title = "清除所有最近通话",
                message = "这会删除系统通话记录中的全部条目，且无法恢复。",
                buttons = listOf(
                    GlasmioAlertButtonSpec("取消", { pendingClear = false }, GlasmioAlertButtonRole.Cancel),
                    GlasmioAlertButtonSpec(
                        "清除全部",
                        { vm.clearAll(); pendingClear = false; vm.editing.value = false },
                        GlasmioAlertButtonRole.Destructive,
                    ),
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
    }
}

private fun AnimatedContentTransitionScope<Scene<String>>.usesTabTransition(
    retained: Set<String>,
): Boolean {
    val from = initialState.entries.last().contentKey as String
    val to = targetState.entries.last().contentKey as String
    return from.routeName() in retained && to.routeName() in retained
}

private val dockItems = listOf(
    GlasmioTabItem(Tab.Recents, "最近", SfSymbol.Clock),
    GlasmioTabItem(Tab.Contacts, "通讯录", SfSymbol.PersonFilled),
    GlasmioTabItem(Tab.Keypad, "键盘", SfSymbol.KeypadGrid),
)

/** 底部 dock：源码液态玻璃导航栏。 */
@Composable
private fun DialerDock(
    selected: Tab,
    onSelect: (Tab) -> Unit,
    navState: io.github.neoruaa.glasmio.scaffold.GlasmioNavigationScrollState,
    modifier: Modifier = Modifier,
) {
    GlasmioNavigationBarWithTrailingItem(
        items = dockItems,
        trailingItem = GlasmioTabItem(Tab.Search, "搜索", SfSymbol.Search),
        selectedKey = selected,
        onSelected = onSelect,
        onExpand = navState::expand,
        compactProgress = navState.compactProgress,
        compactSize = CompactBottomControlSize,
        detachTrailingItem = true,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 10.dp)
            .glasmioNavigationScrollHint(navState.scrollHintProgress),
    )
}
