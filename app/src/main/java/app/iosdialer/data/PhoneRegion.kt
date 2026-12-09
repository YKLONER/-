package app.iosdialer.data

import com.google.i18n.phonenumbers.NumberParseException
import com.google.i18n.phonenumbers.PhoneNumberToCarrierMapper
import com.google.i18n.phonenumbers.PhoneNumberUtil
import com.google.i18n.phonenumbers.geocoding.PhoneNumberOfflineGeocoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/** 用 libphonenumber 的离线数据推断号码归属地与运营商，查不到时返回空。 */
object PhoneRegion {
    // 懒加载：离线数据/资源加载失败时只影响归属地显示，不让页面崩溃
    private val util by lazy { PhoneNumberUtil.getInstance() }
    private val geocoder by lazy { PhoneNumberOfflineGeocoder.getInstance() }
    private val carrierMapper by lazy { PhoneNumberToCarrierMapper.getInstance() }
    // ConcurrentHashMap 不允许 null value，只缓存查得到结果的情况
    private val cache = ConcurrentHashMap<String, String>()

    fun describe(raw: String): String? = runCatching {
        val number = raw.trim()
        if (number.length < 3) return@runCatching null
        cache[number]?.let { return@runCatching it }
        val parsed = try {
            util.parse(number, "CN")
        } catch (_: NumberParseException) {
            return@runCatching null
        }
        if (!util.isValidNumber(parsed) && !util.isPossibleNumber(parsed)) return@runCatching null
        val locale = Locale.SIMPLIFIED_CHINESE
        val place = runCatching { geocoder.getDescriptionForNumber(parsed, locale) }.getOrNull()?.takeIf { it.isNotEmpty() }
        val carrier = runCatching { carrierMapper.getNameForNumber(parsed, locale) }.getOrNull()?.takeIf { it.isNotEmpty() }
        val result = when {
            place != null && carrier != null -> "$place $carrier"
            place != null -> place
            carrier != null -> carrier
            else -> null
        }
        if (result != null) cache[number] = result
        result
    }.getOrNull()
}
