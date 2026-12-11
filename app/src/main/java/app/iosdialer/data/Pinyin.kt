package app.iosdialer.data

import java.util.Locale

/**
 * 中文姓名 → T9 数字串。
 *
 * 系统没有公开的拼音 API，Android 自带的 `android.icu.text.Transliterator`
 * 提供 "Han-Latin" 转换（ICU 数据随系统提供，不需要额外依赖）。
 * 取每个汉字拼音的首字母再映射到 2..9，就得到 iOS 键盘上的拼音首字母搜索。
 *
 * 转换结果按字符缓存，避免每次输入都重新转换整本通讯录。
 */
object Pinyin {

    private val cache = java.util.concurrent.ConcurrentHashMap<String, String>()

    private val transliterator: android.icu.text.Transliterator? by lazy {
        runCatching {
            android.icu.text.Transliterator.getInstance("Han-Latin; Latin-ASCII; Lower")
        }.getOrNull()
    }

    /** 整个姓名的 T9 串（只保留 2..9 数字）。取不到拼音时返回空串。 */
    fun t9(name: String): String = cache.getOrPut(name) { build(name) }

    private fun build(name: String): String {
        if (name.isBlank()) return ""
        val t = transliterator ?: return asciiT9(name)
        val latin = runCatching { t.transliterate(name) }.getOrNull() ?: return asciiT9(name)
        // "张三" -> "zhang san"；按空格分词，每个词取首字母。
        val sb = StringBuilder()
        for (word in latin.split(' ', '-', '\'')) {
            val ch = word.firstOrNull { it.isLetter() } ?: continue
            digitOf(ch)?.let { sb.append(it) }
        }
        return if (sb.isEmpty()) asciiT9(name) else sb.toString()
    }

    private fun asciiT9(text: String): String = buildString {
        for (ch in text.uppercase(Locale.ROOT)) digitOf(ch)?.let { append(it) }
    }

    private fun digitOf(ch: Char): Char? = when (ch.uppercaseChar()) {
        in 'A'..'C' -> '2'; in 'D'..'F' -> '3'; in 'G'..'I' -> '4'
        in 'J'..'L' -> '5'; in 'M'..'O' -> '6'; in 'P'..'S' -> '7'
        in 'T'..'V' -> '8'; in 'W'..'Z' -> '9'
        else -> null
    }
}
