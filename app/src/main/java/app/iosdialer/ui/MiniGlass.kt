package app.iosdialer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.neoruaa.glasmio.core.LocalGlassColors

/**
 * 列表行内的小圆形玻璃按钮（38dp / 36dp / 34dp / 26dp）。
 *
 * 为什么不直接用 GlassSurface：
 * 这些按钮背后是纯色的卡片底（白或深灰），玻璃采样到的就是这块纯色，
 * 最终画面里能看到的只有「底色 + 顶部高光 + 一圈描边」。
 * 但每个 GlassSurface 都要离屏录制采样源、建 mip 金字塔、上传纹理、跑一遍着色器，
 * 一屏十几个按钮时这是每帧几十毫秒的主要来源（实测 UI 14ms / 上传 14ms / GPU 10ms）。
 *
 * 这里用同样的底色、同样的顶部高光和描边直接画出来：
 * 在纯色卡片上像素结果与 GlassSurface 一致，而每帧开销接近 0。
 *
 * 注意：dock、顶部工具栏、键盘按键、详情页大按钮仍然用真正的 GlassSurface，
 * 那些地方的液态玻璃（折射、模糊、形变）全部保留。
 */
/** 行内小面板底色：浅色纯白，深色用 systemGray5，与 GlassSurface 同底色下的结果一致。 */
internal val io.github.neoruaa.glasmio.core.GlassColors.chipFill: Color
    get() = if (isDark) Color(0xFF2C2C2E) else Color.White

@Composable
internal fun InlineGlassCircle(
    size: Dp,
    fill: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val isDark = LocalGlassColors.current.isDark
    // 高光：顶部 30% 一段白色渐隐，模拟玻璃面板的顶部反光。
    val highlight = Brush.verticalGradient(
        0f to Color.White.copy(alpha = if (isDark) 0.10f else 0.16f),
        0.45f to Color.Transparent,
    )
    val ring = if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.05f)
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(fill)
            .background(highlight)
            .border(0.75.dp, ring, CircleShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
        content = content,
    )
}
