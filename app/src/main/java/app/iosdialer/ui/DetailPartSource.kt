package app.iosdialer.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.iosdialer.RecentsItem
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioSectionTitle
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * 通话详情页：源码压栈页面 + 源码分组列表。
 * 旧版自绘的黑色遮罩 + 圆角玻璃卡片已全部移除。
 */
@Composable
fun CallDetailPageSource(
    entry: RecentsItem.Entry?,
    headerPadding: PaddingValues,
    bottomPadding: Dp,
    onCall: (String) -> Unit,
    onAddContact: (String) -> Unit,
    onDelete: (Long) -> Unit,
    /** 同一号码的全部通话记录（含当前这条），按时间倒序。 */
    history: List<RecentsItem.Entry> = emptyList(),
) {
    val colors = LocalGlassColors.current
    val context = LocalContext.current
    val listState = rememberLazyListState()
    if (entry == null) {
        PageHint("没有选中记录", "返回最近通话重新选择一条记录。", headerPadding)
        return
    }
    val r = entry.record
    val info = callTypeOf(r)
    val dateTime = remember(r.date) {
        Instant.ofEpochMilli(r.date).atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("M月d日 HH:mm:ss"))
    }
    DialerPage(
        // 不放大标题：工具栏已经显示「通话详情」，页面内再显示一次就是重复。
        title = "",
        headerPadding = headerPadding,
        listState = listState,
        bottomPadding = bottomPadding,
        topExtra = 0.dp,
        blurBandHeight = 31.dp,
    ) {
        item("header") {
            Column(
                Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // 去掉与页面标题重复的「通话详情」以及重复号码：
                // 居中只显示一次主标题（姓名或号码），字号加大。
                Text(
                    entry.title,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (info.alert) IosRed else colors.content,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
                // 副标题=归属地；若它与状态文字相同就不要再显示一遍（之前会出现
                // 号码下面一行「骚扰拦截」、再一行图标「骚扰拦截」的重复标签）。
                val subtitle = entry.subtitle?.takeIf { it.isNotBlank() && it != info.label }
                if (subtitle != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(subtitle, fontSize = 15.sp, color = colors.secondaryContent)
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SfIcon(info.symbol, null, tint = info.color, size = 14.dp)
                    Spacer(Modifier.width(5.dp))
                    Text(info.label, fontSize = 14.sp, color = info.color, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.width(12.dp))
                    Text(dateTime, fontSize = 14.sp, color = colors.secondaryContent)
                }
                // 详细状态：与系统拨号记录一致（41秒钟 / 3分钟 / 已取消 / 未接）。
                // 与上面状态文字相同（例如拦截记录）时不再重复一行。
                val detailText = app.iosdialer.PhoneViewModel.detailOf(r)
                if (detailText != info.label) {
                    Spacer(Modifier.height(5.dp))
                    Text(detailText, fontSize = 14.sp, color = colors.secondaryContent)
                }
            }
        }
        item("actions") {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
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
        }
        item("info") {
            GlasmioGroupedList(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                    // 卡片只放「参考信息」：号码、时间。
                    // 类型与通话时长已经在页面顶部（图标 + 彩色文字 + 时长）表达过一次，
                    // 这里再列一遍就会变成同一屏四五个「骚扰拦截」。
                    GlasmioListRow("号码", detail = entry.number, showTopSeparator = false, showDisclosure = false)
                    GlasmioListRow("时间", detail = dateTime, showDisclosure = false)
                }
        }
        item("delete") {
            GlasmioSectionTitle("操作", Modifier.padding(start = 20.dp, top = 10.dp, bottom = 4.dp))
            GlasmioGroupedList(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                    GlasmioListRow(
                        title = "删除这条通话记录",
                        titleColor = IosRed,
                        onClick = { onDelete(r.id) },
                        showTopSeparator = false,
                        showDisclosure = false,
                    )
                }
        }
        // 与系统拨号一致：同一号码的历史通话全部列出来，而不只是当前这一条。
        // 超过一条才显示，否则这个区块没有意义。
        if (history.size > 1) {
            item("h-history") {
                GlasmioSectionTitle(
                    "历史记录（${history.size}）",
                    Modifier.padding(start = 20.dp, top = 18.dp, bottom = 4.dp),
                )
            }
            item("g-history") {
                GlasmioGroupedList(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                    history.forEachIndexed { index, h ->
                        val hr = h.record
                        val hInfo = callTypeInfo(hr)
                        val hTime = remember(hr.date) {
                            Instant.ofEpochMilli(hr.date).atZone(ZoneId.systemDefault())
                                .format(DateTimeFormatter.ofPattern("M月d日 HH:mm"))
                        }
                        GlasmioListRow(
                            title = hInfo.label,
                            subtitle = app.iosdialer.PhoneViewModel.detailOf(hr),
                            detail = hTime,
                            titleColor = if (hInfo.alert) IosRed else Color.Unspecified,
                            onClick = { onCall(hr.number) },
                            showTopSeparator = index != 0,
                            showDisclosure = false,
                            trailing = {
                                InlineGlassCircle(
                                    size = 36.dp,
                                    fill = if (hInfo.alert) IosRed else LocalGlassColors.current.chipFill,
                                    onClick = { onCall(hr.number) },
                                ) {
                                    SfIcon(
                                        "phone.fill", "拨打",
                                        tint = if (hInfo.alert) Color.White else IosBlue, size = 17.dp,
                                    )
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun DetailAction(symbol: String, label: String, color: Color, onClick: () -> Unit) {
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
