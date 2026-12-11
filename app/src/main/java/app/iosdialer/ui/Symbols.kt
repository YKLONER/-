package app.iosdialer.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import io.github.neoruaa.glasmio.icons.GlasmioIconResolver
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Glasmio 不带苹果的 SF Symbols 字体（库本身也不分发）。
 * 这里按 SF Symbols 的形状自绘一组矢量图，供 SfIcon(systemName) 使用；颜色由调用处的 tint 决定。
 */
object SfSymbols : GlasmioIconResolver {

    private val cache = HashMap<String, ImageVector?>()

    override fun resolve(systemName: String): ImageVector? = cache.getOrPut(systemName) { build(systemName) }

    private fun build(name: String): ImageVector? = when (name) {
        "phone.fill" -> fill("phone.fill") {
            // 用户提供的新听筒图标（33x33 viewBox 等比缩放居中到 24x24）
            moveTo(6.328f, 17.028f)
            curveTo(9.882f, 20.583f, 14.319f, 23.382f, 17.975f, 23.382f)
            curveTo(19.649f, 23.382f, 21.081f, 22.807f, 22.257f, 21.541f)
            curveTo(22.909f, 20.851f, 23.395f, 19.956f, 23.395f, 19.1f)
            curveTo(23.395f, 18.486f, 23.165f, 17.897f, 22.538f, 17.463f)
            lineTo(18.639f, 14.714f)
            curveTo(18.103f, 14.344f, 17.629f, 14.139f, 17.182f, 14.139f)
            curveTo(16.607f, 14.139f, 16.07f, 14.446f, 15.481f, 15.021f)
            lineTo(14.548f, 15.929f)
            curveTo(14.407f, 16.07f, 14.241f, 16.121f, 14.063f, 16.121f)
            curveTo(13.884f, 16.121f, 13.717f, 16.057f, 13.577f, 15.993f)
            curveTo(12.823f, 15.596f, 11.441f, 14.51f, 10.151f, 13.206f)
            curveTo(8.847f, 11.902f, 7.735f, 10.547f, 7.364f, 9.767f)
            curveTo(7.3f, 9.626f, 7.236f, 9.46f, 7.236f, 9.307f)
            curveTo(7.236f, 9.14f, 7.287f, 8.987f, 7.428f, 8.847f)
            lineTo(8.335f, 7.888f)
            curveTo(8.897f, 7.274f, 9.204f, 6.737f, 9.204f, 6.175f)
            curveTo(9.204f, 5.714f, 9.013f, 5.241f, 8.629f, 4.705f)
            lineTo(5.945f, 0.908f)
            curveTo(5.497f, 0.281f, 4.871f, 0f, 4.18f, 0f)
            curveTo(3.375f, 0f, 2.505f, 0.396f, 1.764f, 1.125f)
            curveTo(0.537f, 2.314f, 0f, 3.784f, 0f, 5.408f)
            curveTo(0f, 9.064f, 2.761f, 13.462f, 6.328f, 17.028f)
            close()
        }
        "phone.down.fill" -> fill("phone.down.fill") {
            moveTo(12f, 9f)
            curveTo(10.4f, 9f, 8.85f, 9.25f, 7.4f, 9.72f)
            lineTo(7.4f, 12.82f)
            curveTo(7.4f, 13.21f, 7.17f, 13.56f, 6.84f, 13.72f)
            curveTo(5.86f, 14.21f, 4.97f, 14.84f, 4.18f, 15.57f)
            curveTo(4f, 15.75f, 3.75f, 15.85f, 3.48f, 15.85f)
            curveTo(3.2f, 15.85f, 2.95f, 15.74f, 2.77f, 15.56f)
            lineTo(0.29f, 13.08f)
            curveTo(0.11f, 12.91f, 0f, 12.66f, 0f, 12.38f)
            curveTo(0f, 12.1f, 0.11f, 11.85f, 0.29f, 11.67f)
            curveTo(3.34f, 8.78f, 7.46f, 7f, 12f, 7f)
            curveTo(16.54f, 7f, 20.66f, 8.78f, 23.71f, 11.67f)
            curveTo(23.89f, 11.85f, 24f, 12.1f, 24f, 12.38f)
            curveTo(24f, 12.66f, 23.89f, 12.91f, 23.71f, 13.08f)
            lineTo(21.23f, 15.56f)
            curveTo(21.05f, 15.74f, 20.8f, 15.85f, 20.52f, 15.85f)
            curveTo(20.25f, 15.85f, 20f, 15.75f, 19.82f, 15.57f)
            curveTo(19.03f, 14.84f, 18.14f, 14.21f, 17.16f, 13.72f)
            curveTo(16.83f, 13.56f, 16.6f, 13.21f, 16.6f, 12.82f)
            lineTo(16.6f, 9.72f)
            curveTo(15.15f, 9.25f, 13.6f, 9f, 12f, 9f)
            close()
        }
        // EvenOdd：内部 X 与外框重叠处镂空，否则 NonZero 下会填成实心黑方块。
        "delete.left" -> fillEvenOdd("delete.left") {
            moveTo(22f, 3f); lineTo(7.3f, 3f)
            curveTo(6.74f, 3f, 6.2f, 3.29f, 5.9f, 3.76f)
            lineTo(0.37f, 12f); lineTo(5.9f, 20.24f)
            curveTo(6.2f, 20.71f, 6.74f, 21f, 7.3f, 21f)
            lineTo(22f, 21f)
            curveTo(23.1f, 21f, 24f, 20.1f, 24f, 19f)
            lineTo(24f, 5f); curveTo(24f, 3.9f, 23.1f, 3f, 22f, 3f); close()
            moveTo(18.4f, 16.6f); lineTo(16.8f, 18.2f); lineTo(12.5f, 13.9f); lineTo(8.2f, 18.2f)
            lineTo(6.6f, 16.6f); lineTo(10.9f, 12.3f); lineTo(6.6f, 8f); lineTo(8.2f, 6.4f)
            lineTo(12.5f, 10.7f); lineTo(16.8f, 6.4f); lineTo(18.4f, 8f); lineTo(14.1f, 12.3f); close()
        }
        "magnifyingglass" -> stroke("magnifyingglass", 2f) {
            circle(10.5f, 10.5f, 6.6f); moveTo(15.3f, 15.3f); lineTo(20.5f, 20.5f)
        }
        "plus" -> stroke("plus", 2.2f) { moveTo(12f, 4.5f); lineTo(12f, 19.5f); moveTo(4.5f, 12f); lineTo(19.5f, 12f) }
        "minus" -> stroke("minus", 2.2f) { moveTo(4.5f, 12f); lineTo(19.5f, 12f) }
        "minus.circle.fill" -> vector("minus.circle.fill") {
            path(fill = SolidColor(Color.Black)) { circle(12f, 12f, 11f) }
            path(fill = SolidColor(Color.White)) { moveTo(6.5f, 11f); lineTo(17.5f, 11f); lineTo(17.5f, 13f); lineTo(6.5f, 13f); close() }
        }
        "chevron.right", "chevron.forward" -> stroke("chevron.right", 2.4f) {
            moveTo(9f, 4.5f); lineTo(16.5f, 12f); lineTo(9f, 19.5f)
        }
        "chevron.left", "chevron.backward" -> stroke("chevron.left", 2.4f) {
            moveTo(15f, 4.5f); lineTo(7.5f, 12f); lineTo(15f, 19.5f)
        }
        "xmark" -> stroke("xmark", 2.4f) {
            moveTo(5.5f, 5.5f); lineTo(18.5f, 18.5f); moveTo(18.5f, 5.5f); lineTo(5.5f, 18.5f)
        }
        "checkmark" -> stroke("checkmark", 2.6f) { moveTo(4.5f, 12.5f); lineTo(9.8f, 17.8f); lineTo(19.5f, 6.5f) }
        "clock" -> stroke("clock", 1.9f) { circle(12f, 12f, 9.2f); moveTo(12f, 6.5f); lineTo(12f, 12f); lineTo(15.8f, 14.2f) }
        "person.fill" -> fill("person.fill") {
            moveTo(12f, 12f); curveTo(14.76f, 12f, 17f, 9.76f, 17f, 7f); curveTo(17f, 4.24f, 14.76f, 2f, 12f, 2f)
            curveTo(9.24f, 2f, 7f, 4.24f, 7f, 7f); curveTo(7f, 9.76f, 9.24f, 12f, 12f, 12f); close()
            moveTo(12f, 14f); curveTo(8.67f, 14f, 2f, 15.67f, 2f, 19f); lineTo(2f, 21f); lineTo(22f, 21f)
            lineTo(22f, 19f); curveTo(22f, 15.67f, 15.33f, 14f, 12f, 14f); close()
        }
        "person.crop.circle", "person.crop.circle.fill" -> vector("person.crop.circle") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.7f) { circle(12f, 12f, 10f) }
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 11.2f); curveTo(13.66f, 11.2f, 15f, 9.86f, 15f, 8.2f); curveTo(15f, 6.54f, 13.66f, 5.2f, 12f, 5.2f)
                curveTo(10.34f, 5.2f, 9f, 6.54f, 9f, 8.2f); curveTo(9f, 9.86f, 10.34f, 11.2f, 12f, 11.2f); close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 12.8f); curveTo(8.6f, 12.8f, 5.8f, 15f, 5.3f, 18f)
                curveTo(7.1f, 20.1f, 9.4f, 21.3f, 12f, 21.3f); curveTo(14.6f, 21.3f, 16.9f, 20.1f, 18.7f, 18f)
                curveTo(18.2f, 15f, 15.4f, 12.8f, 12f, 12.8f); close()
            }
        }
        "circle.grid.3x3", "circle.grid.3x3.fill" -> fill("circle.grid.3x3") {
            for (x in floatArrayOf(4.5f, 12f, 19.5f)) for (y in floatArrayOf(4.5f, 12f, 19.5f)) circle(x, y, 2.4f)
        }
        "mic.slash.fill" -> vector("mic.slash.fill") {
            path(fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd) {
                moveTo(12f, 14f); curveTo(13.66f, 14f, 15f, 12.66f, 15f, 11f); lineTo(15f, 5f)
                curveTo(15f, 3.34f, 13.66f, 2f, 12f, 2f); curveTo(10.34f, 2f, 9f, 3.34f, 9f, 5f); lineTo(9f, 11f)
                curveTo(9f, 12.66f, 10.34f, 14f, 12f, 14f); close()
                moveTo(12f, 16f); curveTo(8.69f, 16f, 6f, 13.31f, 6f, 10f); lineTo(4f, 10f)
                curveTo(4f, 13.98f, 6.95f, 17.32f, 10.75f, 17.92f); lineTo(10.75f, 21f); lineTo(13.25f, 21f)
                lineTo(13.25f, 17.92f); curveTo(17.05f, 17.32f, 20f, 13.98f, 20f, 10f); lineTo(18f, 10f)
                curveTo(18f, 13.31f, 15.31f, 16f, 12f, 16f); close()
                // 斜杠区域：EvenOdd 让它从话筒中挖掉一条空隙
                moveTo(2.2f, 2.2f); lineTo(4.6f, 0.8f); lineTo(23.2f, 19.4f); lineTo(20.8f, 21.6f); close()
            }
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round) {
                moveTo(3.2f, 1.6f); lineTo(22.2f, 20.6f)
            }
        }
        "speaker.wave.2.fill", "speaker.wave.3.fill" -> vector(name) {
            path(fill = SolidColor(Color.Black)) {
                moveTo(3f, 9f); lineTo(3f, 15f); lineTo(7f, 15f); lineTo(12f, 19.5f); lineTo(12f, 4.5f); lineTo(7f, 9f); close()
            }
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
                moveTo(15.2f, 8.8f); curveTo(17.2f, 10.7f, 17.2f, 13.3f, 15.2f, 15.2f)
            }
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
                moveTo(17.9f, 6.2f); curveTo(21.4f, 9.4f, 21.4f, 14.6f, 17.9f, 17.8f)
            }
            if (name == "speaker.wave.3.fill") path(
                stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round,
            ) { moveTo(20.4f, 3.8f); curveTo(25.2f, 8.4f, 25.2f, 15.6f, 20.4f, 20.2f) }
        }
        "video.fill", "video" -> fill(name) {
            moveTo(2.5f, 6.5f); lineTo(15f, 6.5f); curveTo(16.1f, 6.5f, 17f, 7.4f, 17f, 8.5f); lineTo(17f, 15.5f)
            curveTo(17f, 16.6f, 16.1f, 17.5f, 15f, 17.5f); lineTo(2.5f, 17.5f)
            curveTo(1.4f, 17.5f, 0.5f, 16.6f, 0.5f, 15.5f); lineTo(0.5f, 8.5f); curveTo(0.5f, 7.4f, 1.4f, 6.5f, 2.5f, 6.5f); close()
            moveTo(18.5f, 10f); lineTo(23f, 7f); lineTo(23f, 17f); lineTo(18.5f, 14f); close()
        }
        "bell.fill", "bell" -> fill("bell.fill") {
            moveTo(12f, 2f); curveTo(8.1f, 2f, 5f, 5.1f, 5f, 9f); lineTo(5f, 13f); lineTo(3f, 16f); lineTo(3f, 17f)
            lineTo(21f, 17f); lineTo(21f, 16f); lineTo(19f, 13f); lineTo(19f, 9f); curveTo(19f, 5.1f, 15.9f, 2f, 12f, 2f); close()
            moveTo(9.2f, 18.5f); curveTo(9.6f, 20.4f, 10.7f, 21.8f, 12f, 21.8f); curveTo(13.3f, 21.8f, 14.4f, 20.4f, 14.8f, 18.5f); close()
        }
        "message.fill" -> fill("message.fill") {
            moveTo(12f, 2.5f); curveTo(6.2f, 2.5f, 1.5f, 6.5f, 1.5f, 11.5f); curveTo(1.5f, 14.2f, 2.9f, 16.6f, 5.1f, 18.2f)
            curveTo(5f, 19.3f, 4.6f, 20.6f, 3.7f, 21.6f); curveTo(5.6f, 21.4f, 7.3f, 20.6f, 8.4f, 19.9f)
            curveTo(9.5f, 20.3f, 10.7f, 20.5f, 12f, 20.5f); curveTo(17.8f, 20.5f, 22.5f, 16.5f, 22.5f, 11.5f)
            curveTo(22.5f, 6.5f, 17.8f, 2.5f, 12f, 2.5f); close()
        }
        "trash.fill", "trash" -> fill("trash.fill") {
            moveTo(9f, 2.5f); lineTo(15f, 2.5f); curveTo(15.55f, 2.5f, 16f, 2.95f, 16f, 3.5f); lineTo(16f, 4f); lineTo(21f, 4f)
            curveTo(21.55f, 4f, 22f, 4.45f, 22f, 5f); curveTo(22f, 5.55f, 21.55f, 6f, 21f, 6f); lineTo(3f, 6f)
            curveTo(2.45f, 6f, 2f, 5.55f, 2f, 5f); curveTo(2f, 4.45f, 2.45f, 4f, 3f, 4f); lineTo(8f, 4f); lineTo(8f, 3.5f)
            curveTo(8f, 2.95f, 8.45f, 2.5f, 9f, 2.5f); close()
            moveTo(4.5f, 7.5f); lineTo(19.5f, 7.5f); lineTo(18.6f, 20.3f); curveTo(18.5f, 21.3f, 17.7f, 22f, 16.7f, 22f)
            lineTo(7.3f, 22f); curveTo(6.3f, 22f, 5.5f, 21.3f, 5.4f, 20.3f); close()
        }
        "phone.arrow.up.right" -> stroke("phone.arrow.up.right", 2f) {
            moveTo(4.5f, 18.5f); curveTo(7f, 11f, 11f, 7f, 18f, 6.5f)
            moveTo(13f, 6.5f); lineTo(18.2f, 6.5f); lineTo(18.2f, 11.7f)
        }
        "phone.arrow.down.left" -> stroke("phone.arrow.down.left", 2f) {
            moveTo(19.5f, 5.5f); curveTo(17f, 13f, 13f, 17f, 6f, 17.5f)
            moveTo(11f, 17.5f); lineTo(5.8f, 17.5f); lineTo(5.8f, 12.3f)
        }
        "arrow.up.left" -> stroke("arrow.up.left", 2.1f) {
            moveTo(17.5f, 17.5f); lineTo(6.5f, 6.5f); moveTo(6.5f, 14f); lineTo(6.5f, 6.5f); lineTo(14f, 6.5f)
        }
        "arrow.down.left" -> stroke("arrow.down.left", 2.1f) {
            moveTo(17.5f, 6.5f); lineTo(6.5f, 17.5f); moveTo(14f, 17.5f); lineTo(6.5f, 17.5f); lineTo(6.5f, 10f)
        }
        "arrow.up.right" -> stroke("arrow.up.right", 2.1f) {
            moveTo(6.5f, 17.5f); lineTo(17.5f, 6.5f); moveTo(10f, 6.5f); lineTo(17.5f, 6.5f); lineTo(17.5f, 14f)
        }
        "xmark.circle" -> stroke("xmark.circle", 2f) {
            circle(12f, 12f, 9f)
            moveTo(9f, 9f); lineTo(15f, 15f)
            moveTo(15f, 9f); lineTo(9f, 15f)
        }
        // ---- 1.0.9 新增：设置 / 深色模式 / 详情页 / 添加联系人 ----
        "gear", "gearshape", "gearshape.fill" -> fillEvenOdd("gear") {
            val n = 16
            for (i in 0 until n) {
                val a = (PI * 2 * i / n - PI / 2).toFloat()
                val r = if (i % 2 == 0) 10.6f else 8.3f
                val x = 12f + r * cos(a)
                val y = 12f + r * sin(a)
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
            circle(12f, 12f, 3.3f)
        }
        "moon.fill" -> fill("moon.fill") {
            moveTo(20.6f, 15.2f)
            curveTo(19.2f, 19.0f, 15.4f, 21.5f, 11.1f, 21.5f)
            curveTo(5.9f, 21.5f, 2.2f, 17.6f, 2.2f, 12.4f)
            curveTo(2.2f, 8.2f, 4.6f, 4.6f, 8.4f, 2.9f)
            curveTo(7.5f, 5.2f, 7.4f, 7.8f, 8.2f, 10.1f)
            curveTo(9.4f, 13.7f, 13.4f, 15.9f, 17.3f, 15.6f)
            curveTo(18.5f, 15.5f, 19.6f, 15.4f, 20.6f, 15.2f)
            close()
        }
        "sun.max.fill" -> vector("sun.max.fill") {
            path(fill = SolidColor(Color.Black)) { circle(12f, 12f, 4.6f) }
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round) {
                for (i in 0 until 8) {
                    val a = (PI * 2 * i / 8).toFloat()
                    val dx = cos(a); val dy = sin(a)
                    moveTo(12f + 7.4f * dx, 12f + 7.4f * dy)
                    lineTo(12f + 10.2f * dx, 12f + 10.2f * dy)
                }
            }
        }
        "person.badge.plus", "person.crop.circle.badge.plus" -> vector("person.badge.plus") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(9.5f, 12f); curveTo(12.1f, 12f, 14.2f, 9.9f, 14.2f, 7.3f)
                curveTo(14.2f, 4.7f, 12.1f, 2.6f, 9.5f, 2.6f)
                curveTo(6.9f, 2.6f, 4.8f, 4.7f, 4.8f, 7.3f)
                curveTo(4.8f, 9.9f, 6.9f, 12f, 9.5f, 12f); close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(9.5f, 13.7f); curveTo(5.6f, 13.7f, 1.2f, 15.6f, 1.2f, 19f)
                lineTo(1.2f, 21f); lineTo(15.5f, 21f); lineTo(15.5f, 19f)
                curveTo(15.5f, 15.6f, 13.4f, 13.7f, 9.5f, 13.7f); close()
            }
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round) {
                circle(18f, 6.5f, 4.2f)
                moveTo(18f, 4.6f); lineTo(18f, 8.4f)
                moveTo(16.1f, 6.5f); lineTo(19.9f, 6.5f)
            }
        }
        "doc.on.clipboard" -> stroke("doc.on.clipboard", 1.8f) {
            moveTo(4f, 7.5f); lineTo(4f, 20f); lineTo(15f, 20f); lineTo(15f, 7.5f); close()
            moveTo(8f, 7.5f); lineTo(8f, 4f); lineTo(20f, 4f); lineTo(20f, 16.5f); lineTo(17.8f, 16.5f)
        }
        "info.circle" -> stroke("info.circle", 1.8f) {
            circle(12f, 12f, 9.2f)
            moveTo(12f, 11f); lineTo(12f, 17f)
            moveTo(12f, 7.5f); lineTo(12.01f, 7.5f)
        }
        // 铅笔（编辑）
        "pencil" -> fillEvenOdd("pencil") {
            moveTo(17.2f, 3.6f)
            curveTo(17.9f, 2.9f, 19.0f, 2.9f, 19.7f, 3.6f)
            curveTo(20.4f, 4.3f, 20.4f, 5.4f, 19.7f, 6.1f)
            lineTo(8.4f, 17.4f)
            lineTo(5.0f, 18.3f)
            lineTo(5.9f, 14.9f)
            lineTo(17.2f, 3.6f)
            close()
            moveTo(3.0f, 20.5f)
            lineTo(21.0f, 20.5f)
            lineTo(21.0f, 22.0f)
            lineTo(3.0f, 22.0f)
            close()
        }
        // 更多选项：横向三个实心圆点
        "ellipsis", "ellipsis.circle" -> fill(name) {
            circle(5f, 12f, 1.9f)
            circle(12f, 12f, 1.9f)
            circle(19f, 12f, 1.9f)
        }
        // 未知图标返回占位矢量而不是 null：Glasmio 内部可能对解析结果做非空解引用
        else -> stroke(name, 2f) {
            moveTo(5f, 3f); lineTo(19f, 3f); lineTo(19f, 21f); lineTo(5f, 21f); close()
            moveTo(12f, 9f); lineTo(12f, 14f)
        }
    }

    private fun fill(name: String, block: PathBuilder.() -> Unit) =
        vector(name) { path(fill = SolidColor(Color.Black), pathFillType = PathFillType.NonZero) { block() } }

    /** 用于「外框 + 内部镂空」图标（如 delete.left 的 X）：偶数次重叠处透明。 */
    private fun fillEvenOdd(name: String, block: PathBuilder.() -> Unit) =
        vector(name) { path(fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd) { block() } }

    private fun stroke(name: String, width: Float, block: PathBuilder.() -> Unit) = vector(name) {
        path(
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = width,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ) { block() }
    }

    private fun vector(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply(block).build()

    /** 四段三次贝塞尔近似圆。 */
    private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
        val k = 0.5523f * r
        moveTo(cx + r, cy)
        curveTo(cx + r, cy + k, cx + k, cy + r, cx, cy + r)
        curveTo(cx - k, cy + r, cx - r, cy + k, cx - r, cy)
        curveTo(cx - r, cy - k, cx - k, cy - r, cx, cy - r)
        curveTo(cx + k, cy - r, cx + r, cy - k, cx + r, cy)
        close()
    }
}
