package app.iosdialer.ui

import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.glass.createAnimatedBlurComposeRenderEffect

/**
 * 大标题：与 glasmio 源码 SampleLargeTitle 完全相同的折叠行为 ——
 * 随滚动进度淡出、轻微缩放、并叠加一个真实模糊，滚动到顶时消隐。
 */
@Composable
internal fun PageLargeTitle(title: String, collapseProgress: Float) {
    PageLargeTitle(title, rememberUpdatedState(collapseProgress))
}

@Composable
internal fun PageLargeTitle(title: String, collapse: State<Float>) {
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
