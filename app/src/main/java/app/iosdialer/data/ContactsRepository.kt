package app.iosdialer.data

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class Contact(val id: Long, val lookupKey: String, val name: String, val numbers: List<ContactNumber>, val photoUri: String?)
data class ContactNumber(val number: String, val label: String?)

/** 读取系统通讯录（需要 READ_CONTACTS 运行时权限）。 */
class ContactsRepository(private val context: Context) {

    suspend fun all(): List<Contact> = withContext(Dispatchers.IO) {
        val grouped = LinkedHashMap<Long, MutableList<ContactNumber>>()
        val names = HashMap<Long, String>(); val lookup = HashMap<Long, String>(); val photos = HashMap<Long, String?>()
        context.contentResolver.query(
            CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                CommonDataKinds.Phone.CONTACT_ID, CommonDataKinds.Phone.LOOKUP_KEY, CommonDataKinds.Phone.DISPLAY_NAME,
                CommonDataKinds.Phone.NUMBER, CommonDataKinds.Phone.TYPE, CommonDataKinds.Phone.LABEL, CommonDataKinds.Phone.PHOTO_URI,
            ),
            "${CommonDataKinds.Phone.DISPLAY_NAME} IS NOT NULL AND ${CommonDataKinds.Phone.NUMBER} IS NOT NULL",
            null, "${CommonDataKinds.Phone.DISPLAY_NAME} COLLATE LOCALIZED ASC",
        )?.use { c ->
            val idCol = c.getColumnIndexOrThrow(CommonDataKinds.Phone.CONTACT_ID)
            val keyCol = c.getColumnIndexOrThrow(CommonDataKinds.Phone.LOOKUP_KEY)
            val nameCol = c.getColumnIndexOrThrow(CommonDataKinds.Phone.DISPLAY_NAME)
            val numCol = c.getColumnIndexOrThrow(CommonDataKinds.Phone.NUMBER)
            val typeCol = c.getColumnIndexOrThrow(CommonDataKinds.Phone.TYPE)
            val labelCol = c.getColumnIndexOrThrow(CommonDataKinds.Phone.LABEL)
            val photoCol = c.getColumnIndexOrThrow(CommonDataKinds.Phone.PHOTO_URI)
            while (c.moveToNext()) {
                val id = c.getLong(idCol)
                val number = c.getString(numCol).orEmpty().trim()
                if (number.isEmpty()) continue
                names.putIfAbsent(id, c.getString(nameCol).orEmpty())
                lookup.putIfAbsent(id, c.getString(keyCol).orEmpty())
                if (!photos.containsKey(id)) photos[id] = c.getString(photoCol)
                grouped.getOrPut(id) { ArrayList() }.add(ContactNumber(number, typeLabel(c.getInt(typeCol), c.getString(labelCol))))
            }
        }
        grouped.map { (id, numbers) -> Contact(id, lookup[id].orEmpty(), names[id].orEmpty(), numbers.distinct(), photos[id]) }
            .sortedBy { it.name.lowercase() }
    }

    /** 通过系统 PhoneLookup 按号码找联系人。 */
    suspend fun lookupByNumber(number: String): Contact? = withContext(Dispatchers.IO) {
        if (digits(number).length < 3) return@withContext null
        val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
        var id: Long? = null
        context.contentResolver.query(uri, arrayOf(ContactsContract.PhoneLookup.CONTACT_ID), null, null, null)?.use { c ->
            if (c.moveToFirst()) id = c.getLong(0)
        }
        val contactId = id ?: return@withContext null
        all().firstOrNull { it.id == contactId }
    }

    private fun typeLabel(type: Int, label: String?): String? = when (type) {
        CommonDataKinds.Phone.TYPE_MOBILE -> "手机"
        CommonDataKinds.Phone.TYPE_HOME -> "住宅"
        CommonDataKinds.Phone.TYPE_WORK -> "工作"
        CommonDataKinds.Phone.TYPE_MAIN -> "主要"
        CommonDataKinds.Phone.TYPE_FAX_HOME, CommonDataKinds.Phone.TYPE_FAX_WORK -> "传真"
        else -> label
    }

    companion object { fun digits(s: String): String = s.filter { it.isDigit() } }
}
