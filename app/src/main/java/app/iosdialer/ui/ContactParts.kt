package app.iosdialer.ui

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.iosdialer.data.Contact
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.glass.GlassSurface
import java.text.Collator
import java.util.Locale

/** 联系人头像：有照片就显示照片，否则显示姓名首字。 */
@Composable
internal fun ContactAvatar(c: Contact) {
    val context = LocalContext.current
    var bitmap by remember(c.photoUri) { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(c.photoUri) {
        c.photoUri?.let { uri ->
            bitmap = runCatching {
                // 头像只用 34dp：先按 2 倍尺寸降采样解码，避免每行都解码原图拖慢滚动。
                val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = 4 }
                context.contentResolver.openInputStream(Uri.parse(uri))?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                }
            }.getOrNull()
        }
    }
    // 头像底座：列表行内几十个，用轻量圆底（纯色卡片上外观与 GlassSurface 一致）。
    InlineGlassCircle(
        size = 34.dp,
        fill = if (LocalGlassColors.current.isDark) Color(0xFF2C2C2E) else Color.White,
    ) {
        val b = bitmap
        if (b != null) {
            Image(
                b.asImageBitmap(), null,
                Modifier.fillMaxSize().clip(CircleShape),
            )
        } else {
            val trimmed = c.name.trim()
            val initial = if (trimmed.isEmpty()) "?" else {
                val cp = trimmed.codePointAt(0)
                String(Character.toChars(cp))
            }
            Text(
                initial,
                color = LocalGlassColors.current.content,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

/** 按中文拼音首字母分组，英文按字母分组。 */
internal fun groupContacts(contacts: List<Contact>): List<Pair<String, List<Contact>>> {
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
