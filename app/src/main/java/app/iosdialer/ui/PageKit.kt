package app.iosdialer.ui

import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.neoruaa.glasmio.core.IosPageHorizontalPadding
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.glass.createAnimatedBlurComposeRenderEffect
import io.github.neoruaa.glasmio.scaffold.GlasmioHeaderScrollState
import io.github.neoruaa.glasmio.scaffold.GlasmioPageBody
import io.github.neoruaa.glasmio.scaffold.glasmioHorizontalContentPadding
import io.github.neoruaa.glasmio.scaffold.glasmioHorizontalEdgeToEdge
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioHeaderCollapseState
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioHeaderScrollEdgeState

/**
 * 页面头状态：每个导航条目各自持有一份，等价于源码示例的 SampleHeaderEntry。
 * - collapseProgress 给共享工具栏做标题淡入；
 * - pageScroll 给 dock 的收展动效绑定当前页的真实滚动容器。
 */
internal class DialerHeaderEntry {
    var collapseProgress by mutableStateOf<State<Float>?>(null)
    var pageScroll by mutableStateOf<ScrollableState?>(null)
    val scroll = GlasmioHeaderScrollState(
        collapseProgress = { collapseProgress?.value ?: 0f },
    )
}

internal val LocalDialerHeaderEntry = staticCompositionLocalOf<DialerHeaderEntry?> { null }

/** 宿主（GlasmioNavigationScaffold）给出的 header 预留高度。 */
internal val LocalDialerBodyPadding = staticCompositionLocalOf { PaddingValues() }

/** 页面填充色：列表/键盘页正文的底色，也是玻璃面板的采样源。 */
@Composable
internal fun pageFillColor(): Color =
    if (LocalGlassColors.current.isDark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)

/** 页面底纹画刷（缓存实例，避免每次组合都新建 Brush）。 */
@Composable
internal fun pageBackdropBrush(): androidx.compose.ui.graphics.Brush {
    val c = pageFillColor()
    return remember(c) { androidx.compose.ui.graphics.Brush.linearGradient(0f to c, 1f to c) }
}

/**
 * 页面的玻璃采样源。
 *
 * 这里必须用 CanvasBackdrop 而不是 GlasmioBackdropHost：
 * 页面底色就是一个纯色，用 LayerBackdrop 会让它【每帧】整屏离屏录制一次，
 * 并在录制后通知页面内每一个玻璃面板失效重录（滚动时每帧一次）。
 * CanvasBackdrop 的 drawBackdrop 只是在自己那一小块里画一个矩形，
 * 不产生全屏图层、不产生纹理上传，玻璃采到的像素完全一致。
 */
@Composable
internal fun rememberPageSampledBackdrop(): io.github.neoruaa.glasmio.glass.render.Backdrop =
    io.github.neoruaa.glasmio.glass.render.backdrops.rememberCanvasBackdrop(pageFillColor())

/**
 * 真机 A/B 开关：页面玻璃采样源用静态 CanvasBackdrop（true，默认、快）
 * 还是旧的整屏 LayerBackdrop（false，慢）。
 * debug 包可用 `adb shell run-as app.iosdialer.glass` 修改 perf.xml 验证。
 */
/** 由 Application 注入的进程级 Context，供下面的开关在组合外读取。 */
internal var appContextRef: android.content.Context? = null

internal val perfPageBackdropStatic: Boolean by lazy {
    runCatching {
        appContextRef?.getSharedPreferences("perf", android.content.Context.MODE_PRIVATE)
            ?.getBoolean("static_page_backdrop", true) ?: true
    }.getOrDefault(true)
}

@Composable
private fun DialerHeaderEntry?.bind(collapse: State<Float>, scroll: ScrollableState) {
    this ?: return
    DisposableEffect(this, scroll) {
        pageScroll = scroll
        onDispose { if (pageScroll === scroll) pageScroll = null }
    }
    SideEffect { collapseProgress = collapse }
}

/**
 * 拨号器的页面主体：完全按 glasmio 源码范式组织。
 *
 * - GlasmioPageBody 负责页面背景、滚动条与顶部渐进模糊带（这就是顶部模糊的唯一来源）；
 * - 大标题在列表首项里随滚动淡出并模糊，收起后由 GlasmioPageTitle 在工具栏里淡入；
 * - 内边距全部来自源码的 glasmioHorizontalContentPadding / glasmioHorizontalEdgeToEdge。
 */
@Composable
internal fun DialerPage(
    title: String,
    headerPadding: PaddingValues,
    listState: LazyListState,
    bottomPadding: Dp,
    backgroundColor: Color = LocalGlassColors.current.groupedBackground,
    backgroundBrush: androidx.compose.ui.graphics.Brush? = null,
    baseBlur: Float = 0f,
    /** 无大标题时补回的顶部空间；通讯录可传 0 让列表直接顶到模糊带下方。 */
    topExtra: Dp? = null,
    /** 顶部渐进模糊带高度（默认 62dp）。通讯录等页面传更小值让模糊带更窄。 */
    blurBandHeight: Dp = 62.dp,
    /**
     * 列表 item 之间的间距。行级虚拟化后「一张卡片」由多行拼成，
     * 这时必须传 0dp，否则每一行会各自成为一张独立卡片。
     */
    itemSpacing: Dp = 10.dp,
    content: LazyListScope.() -> Unit,
) {
    val collapse = rememberGlasmioHeaderCollapseState(listState)
    val scrollEdge = rememberGlasmioHeaderScrollEdgeState(listState)
    val entry = LocalDialerHeaderEntry.current
    entry.bind(collapse, listState)
    // 注意：topExtra 与 title 也必须进 remember 的 key，
    // 否则改这两个参数时 bodyPadding 不会重算（顶部留白调了没反应就是这个原因）。
    val bodyPadding = remember(headerPadding, bottomPadding, topExtra, title) {
        PaddingValues(
            start = IosPageHorizontalPadding,
            // 有大标题时列表首项就是标题，额外留白很小；没有大标题（首页/通讯录）时
            // 必须补回标题所占高度，否则首张卡片会顶到工具栏下面造成重叠。
            top = headerPadding.calculateTopPadding() +
                (topExtra ?: if (title.isEmpty()) 64.dp else 4.dp),
            end = IosPageHorizontalPadding,
            bottom = bottomPadding + 24.dp,
        )
    }
    GlasmioPageBody(
        contentPadding = bodyPadding,
        scrollBarState = listState,
        backgroundColor = Color.Transparent,
        backgroundBrush = backgroundBrush ?: pageBackdropBrush(),
        topBarBlurProgress = { (baseBlur + scrollEdge.value * (1f - baseBlur)).coerceIn(0f, 1f) },
        blurBandHeight = blurBandHeight,
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().glasmioHorizontalEdgeToEdge()
                .consumeWindowInsets(padding),
            contentPadding = glasmioHorizontalContentPadding(padding),
            verticalArrangement = Arrangement.spacedBy(itemSpacing),
        ) {
            if (title.isNotEmpty()) {
                item(key = "dialer-large-title:$title") {
                    DialerLargeTitle(title, collapse)
                }
            }
            content()
        }
    }
}

/** 非单一列表的页面（键盘页）：固定工具栏 + 顶部模糊带。 */
@Composable
internal fun DialerPinnedPage(
    headerPadding: PaddingValues,
    bottomPadding: Dp,
    blurAtRest: Boolean = true,
    backgroundColor: Color = LocalGlassColors.current.groupedBackground,
    backgroundBrush: androidx.compose.ui.graphics.Brush? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    // 键盘页关闭顶部渐进模糊：模糊带会盖住号码输入框与匹配联系人卡片。
    val progress = remember { mutableStateOf(if (blurAtRest) 1f else 0f) }
    GlasmioPageBody(
        contentPadding = headerPadding,
        topBarBlurProgress = { if (blurAtRest) 0f else progress.value },
        backgroundColor = Color.Transparent,
        backgroundBrush = backgroundBrush ?: pageBackdropBrush(),
    ) { padding ->
        // 键盘页不需要为标题预留 72dp：只保留状态栏高度，内容才能真正贴顶。
        Box(
            Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())
                .padding(bottom = bottomPadding),
        ) { content() }
    }
}

/**
 * 键盘页专用：整页固定，没有任何滚动容器。
 * 号码区（"12"）与键盘位置完全固定，不会随内容上下移动；
 * 匹配联系人卡片在中间区自适应，不再用 weight 挤压键盘。
 */
@Composable
internal fun DialerKeypadPinnedPage(
    headerPadding: PaddingValues,
    bottomPadding: Dp,
    /** 顶部额外上移量：键盘页把号码区/匹配框整体往上推。 */
    topShift: Dp = 0.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    GlasmioPageBody(
        contentPadding = headerPadding,
        topBarBlurProgress = { 0f },
        backgroundColor = Color.Transparent,
        backgroundBrush = pageBackdropBrush(),
    ) { padding ->
        Box(
            Modifier.fillMaxSize()
                .padding(top = (padding.calculateTopPadding() - topShift).coerceAtLeast(0.dp))
                .padding(bottom = bottomPadding),
        ) { content() }
    }
}

/** 大标题：与源码 SampleLargeTitle 完全一致的淡出、缩放与真实高斯模糊。 */
@Composable
internal fun DialerLargeTitle(title: String, collapseProgress: Float) {
    DialerLargeTitle(title, rememberUpdatedState(collapseProgress))
}

@Composable
internal fun DialerLargeTitle(title: String, collapse: State<Float>) {
    Text(
        title,
        style = IosTypography.largeTitle,
        fontWeight = FontWeight.Bold,
        color = LocalGlassColors.current.content,
        modifier = Modifier.fillMaxWidth()
            .graphicsLayer {
                val collapseProgress = collapse.value.coerceIn(0f, 1f)
                alpha = 1f - collapseProgress
                val scale = 1f - 0.04f * collapseProgress
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0f, 0.5f)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val blurPx = 6.dp.toPx() * collapseProgress
                    clip = blurPx >= 0.5f
                    renderEffect = if (blurPx >= 0.5f) {
                        createAnimatedBlurComposeRenderEffect(blurPx, Shader.TileMode.CLAMP, size)
                    } else null
                }
            }
            .offset(y = (-10).dp)
            .padding(horizontal = 4.dp, vertical = 6.dp),
    )
}
