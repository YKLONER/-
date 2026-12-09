package app.iosdialer.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.glass.GlassSurface

/**
 * 与底部 dock 完全同材质的玻璃分段控件。
 * 结构、药丸、spring 动画、选中色全部照抄 IosTabBar，保证视觉一致。
 */
@Composable
fun GlassSegmented(
    labels: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalGlassColors.current
    val count = labels.size.coerceAtLeast(1)
    val safeSelected = selected.coerceIn(0, count - 1)

    Row(modifier.height(36.dp).padding(2.dp)) {
        Box(Modifier.weight(1f).fillMaxHeight()) {
            // 玻璃底壳：与 dock 一样，Regular 玻璃空壳
            GlassSurface(
                modifier = Modifier.fillMaxSize(),
                shape = CircleShape,
                emphasis = GlassEmphasis.Regular,
            ) {}

            BoxWithConstraints(Modifier.fillMaxSize().padding(3.dp)) {
                val slot = maxWidth / count
                val targetX = slot * safeSelected
                // 药丸位移：与 dock 完全相同的 spring 参数
                val animX by animateDpAsState(
                    targetValue = targetX,
                    animationSpec = spring(dampingRatio = 1f, stiffness = 400f),
                    label = "segmentPill",
                )

                // 选中药丸：Prominent 玻璃，跟随主题灰，和 dock 一致
                GlassSurface(
                    modifier = Modifier.offset(x = animX).width(slot).fillMaxHeight(),
                    shape = CircleShape,
                    emphasis = GlassEmphasis.Prominent,
                ) { Box(Modifier.fillMaxSize()) }

                // 文字层：选中/未选中同结构，恒定居中，颜色过渡
                Row(Modifier.fillMaxSize()) {
                    labels.forEachIndexed { index, label ->
                        val isSelected = index == safeSelected
                        val tint by animateColorAsState(
                            targetValue = if (isSelected) colors.content else colors.secondaryContent,
                            animationSpec = tween(180, easing = LinearEasing),
                            label = "segmentTint$index",
                        )
                        Box(
                            Modifier.weight(1f).fillMaxHeight().clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { onSelect(index) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                label,
                                color = tint,
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}
