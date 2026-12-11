package app.iosdialer.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.glass.GlassSurface
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.ui.GlasmioSegmentedControl

/**
 * 分段控件：完全用 Glasmio 源码方案，只通过源码提供的颜色覆盖参数调色。
 * - 轨道：白色（container），与底部 dock 白色托盘一致；
 * - 滑块：浅灰（systemGray5 / 3A3A3C），与 dock 选中凸起一致；
 * 折射、拖动、点击全部由源码 GlasmioSegmentedControl 负责。
 */
@Composable
fun GlassSegmented(
    labels: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 40.dp,
) {
    if (labels.isEmpty()) return
    val items = remember(labels) { labels.mapIndexed { index, label -> index to label } }
    val colors = LocalGlassColors.current
    // 外层走和 dock 完全相同的导航玻璃配方：
    // emphasis = Regular 且不指定 navigationSurfaceColor —— 这样才会resolve 成
    // 原生导航玻璃（半透明 + 背景高斯模糊 + 折射 + 高光），而不是一块接近不透明的纯白。
    // 之前指定了 navigationSurfaceColor = container（0.64 alpha 的实色）并用了 Prominent，
    // 材质被 tint 成实色，所以看起来「像纯色、没有模糊」。
    Box(modifier, contentAlignment = Alignment.Center) {
        GlassSurface(
            modifier = Modifier.matchParentSize(),
            shape = ContinuousRoundedRectangle(height / 2),
            emphasis = GlassEmphasis.Regular,
        ) {}
        GlasmioSegmentedControl(
            items = items,
            selected = selected.coerceIn(0, labels.lastIndex),
            onSelected = onSelect,
            height = height,
            trackColorOverride = Color.Transparent,
            // 滑块用系统灰：深色 systemGray4、浅色 systemGray5，和 dock 选中态一致。
            indicatorColorOverride = if (colors.isDark) Color(0xFF3A3A3C) else Color(0xFFE5E5EA),
        )
    }
}
