package app.iosdialer.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.iosdialer.data.Contact
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.ui.GlasmioIconButton

@Composable
internal fun KeypadPageSource(
    number: String,
    onDigit: (String) -> Unit,
    onPlus: () -> Unit,
    onBackspace: () -> Unit,
    onClearAll: () -> Unit,
    onCall: () -> Unit,
    matches: List<Pair<Contact, String>>,
    canReadContacts: Boolean,
    headerPadding: PaddingValues,
    bottomPadding: Dp,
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
    val hGap = 22.dp
    val vGap = 10.dp
    // 底部额外留白：dock 高度 + 导航条之上再抬一段，确保键盘和拨号键不与底部重叠。
    val raisedBottom = bottomPadding + 20.dp
    DialerKeypadPinnedPage(
        headerPadding = headerPadding,
        bottomPadding = raisedBottom,
        // 号码 + 匹配卡片整块上移，避免与键盘第一行重叠。
        topShift = 56.dp,
    ) {
    // 键盘页：用 Box 绝对定位，上下两个区域互不影响。
    //   - 顶部区域（号码 + 匹配卡片）对齐 TopCenter，紧贴状态栏下方；
    //   - 键盘区域对齐 BottomCenter，永远钉在底部。
    // 输入号码只会让顶部区域变高，键盘位置完全不动（这是之前 Column 布局做不到的）。
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val numberH = 40.dp
        val keySize = 74.dp
        val hGapEff = hGap

        // ---------- 顶部：号码 + 匹配卡片 ----------
        Column(
            Modifier.fillMaxWidth().align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 号码输入组件：紧贴状态栏下方，高度固定 40dp。
            Box(
                Modifier.fillMaxWidth().height(numberH)
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (number.isNotEmpty()) {
                    Text(number, color = colors.content, maxLines = 1,
                        fontSize = when {
                            number.length <= 12 -> 30.sp
                            number.length <= 18 -> 24.sp
                            else -> 20.sp
                        })
                }
            }
            // 匹配卡片：紧跟号码下方，与键盘完全解耦。
            when {
                number.isNotEmpty() && matches.isNotEmpty() -> {
                    val shown = matches.take(2)
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        shown.forEach { (c, n) ->
                            GlassSurface(
                                modifier = Modifier.fillMaxWidth().height(56.dp),
                                shape = RoundedCornerShape(16.dp),
                                onClick = { onPickNumber(n) },
                            ) {
                                Row(
                                    Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(
                                        Modifier.weight(1f),
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Text(c.name, fontSize = 15.sp, color = colors.content, maxLines = 1)
                                        Spacer(Modifier.height(2.dp))
                                        Text(n, fontSize = 13.sp, color = colors.secondaryContent, maxLines = 1)
                                    }
                                    GlassSurface(
                                        shape = CircleShape, emphasis = GlassEmphasis.Prominent,
                                        onClick = { onCallNumber(n) },
                                    ) {
                                        SfIcon("phone.fill", "拨打 ${c.name}", tint = Color.White,
                                            size = 16.dp, modifier = Modifier.padding(8.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                number.isNotEmpty() && !canReadContacts -> Text(
                    "允许访问通讯录后，输入号码会显示匹配的联系人",
                    fontSize = 13.sp, color = colors.secondaryContent,
                    modifier = Modifier.padding(top = 6.dp, start = 24.dp, end = 24.dp),
                    textAlign = TextAlign.Center,
                )
                number.isNotEmpty() -> {
                    GlassSurface(
                        modifier = Modifier.padding(top = 6.dp),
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

        // ---------- 底部：键盘，绝对固定 ----------
        Column(
            Modifier.fillMaxWidth().align(Alignment.BottomCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val keys = KeypadKeys
            Column(verticalArrangement = Arrangement.spacedBy(vGap)) {
                keys.chunked(3).forEach { row ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(hGapEff, Alignment.CenterHorizontally),
                    ) {
                        row.forEach { (d, l) ->
                            Key(d, l, keySize, onDigit = { play(d); onDigit(d) }, onLong = if (d == "0") onPlus else null)
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(hGapEff, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Spacer(Modifier.size(keySize))
                    // 拨号键：液态玻璃绿色（系统电话的绿色）。
                    GlassSurface(
                        modifier = Modifier.size(keySize), shape = CircleShape,
                        emphasis = GlassEmphasis.Prominent,
                        navigationSurfaceColor = Color(0xFF34C759),
                        enabled = number.isNotEmpty(), onClick = onCall,
                    ) {
                        val iconSize = (keySize.value * 0.42f).dp
                        val handset = SfSymbols.resolve("phone.fill")
                        if (handset != null) {
                            Image(
                                painter = rememberVectorPainter(handset),
                                contentDescription = "拨打",
                                modifier = Modifier.size(iconSize),
                                colorFilter = ColorFilter.tint(Color.White),
                            )
                        } else {
                            SfIcon("phone.fill", "拨打", tint = Color.White, size = iconSize)
                        }
                    }
                    Box(Modifier.size(keySize), contentAlignment = Alignment.Center) {
                        if (number.isNotEmpty()) {
                            GlasmioIconButton(
                                onClick = onBackspace,
                                onLongClick = onClearAll,
                                size = (keySize.value * 0.82f).dp,
                            ) {
                                SfIcon("delete.left", "删除，长按清空", tint = colors.content,
                                    size = (keySize.value * 0.36f).dp)
                            }
                        }
                    }
                }
            }
        }
    }
    }
}

/** 键盘按键文案表：常量，避免每次重组都重新分配。 */
private val KeypadKeys = listOf(
    "1" to "", "2" to "ABC", "3" to "DEF", "4" to "GHI", "5" to "JKL", "6" to "MNO",
    "7" to "PQRS", "8" to "TUV", "9" to "WXYZ", "*" to "", "0" to "+", "#" to "",
)

@Composable
private fun Key(digit: String, letters: String, size: Dp, onDigit: () -> Unit, onLong: (() -> Unit)?) {
    val colors = LocalGlassColors.current
    // 恢复液态玻璃圆形按键：Glasmio 原生材质，带折射与高光。
    GlassSurface(modifier = Modifier.size(size), shape = CircleShape, onClick = onDigit, onLongClick = onLong) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(digit, fontSize = (size.value * 0.45f).sp, color = colors.content)
            if (letters.isNotEmpty()) Text(letters, fontSize = (size.value * 0.14f).sp, color = colors.content,
                letterSpacing = 2.sp, fontWeight = FontWeight.Medium)
        }
    }
}