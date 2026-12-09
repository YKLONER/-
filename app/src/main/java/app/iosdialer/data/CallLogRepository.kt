package app.iosdialer.data

import android.content.ContentUris
import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.CallLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext

/** 一条系统通话记录。type 对应 android.provider.CallLog.Calls 的 INCOMING/OUTGOING/MISSED 等常量。 */
data class CallRecord(
    val id: Long,
    val number: String,
    val cachedName: String?,
    val type: Int,
    val date: Long,
    val duration: Long,
    val photoUri: String?,
    val isNewMissed: Boolean,
) {
    val isMissed: Boolean get() = type == CallLog.Calls.MISSED_TYPE
    val isOutgoing: Boolean get() = type == CallLog.Calls.OUTGOING_TYPE
    val isIncoming: Boolean get() = type == CallLog.Calls.INCOMING_TYPE
    /** 被系统/骚扰拦截规则拦下的来电。 */
    val isBlocked: Boolean get() = type == CallLog.Calls.BLOCKED_TYPE
    /** 用户主动拒接、挂断的来电。 */
    val isDeclined: Boolean get() = type == CallLog.Calls.REJECTED_TYPE
    val isAnsweredExternally: Boolean get() = type == CallLog.Calls.ANSWERED_EXTERNALLY_TYPE
    val isRejected: Boolean get() = isDeclined || isBlocked
    val isVoicemail: Boolean get() = type == CallLog.Calls.VOICEMAIL_TYPE
    /** 需要在列表里高亮为异常（红色）的来电类型。 */
    val isAlert: Boolean get() = isMissed || isDeclined || isBlocked
}

/** 直接读写系统 CallLog 内容提供者；读取和删除分别需要 READ_CALL_LOG / WRITE_CALL_LOG 运行时权限。 */
class CallLogRepository(private val context: Context) {

    private val projection = arrayOf(
        CallLog.Calls._ID, CallLog.Calls.NUMBER, CallLog.Calls.CACHED_NAME, CallLog.Calls.TYPE,
        CallLog.Calls.DATE, CallLog.Calls.DURATION, CallLog.Calls.CACHED_PHOTO_URI, CallLog.Calls.NEW,
    )

    fun observe(): Flow<List<CallRecord>> = callbackFlow {
        val resolver = context.contentResolver
        val send = { trySend(runCatching { query() }.getOrDefault(emptyList())) }
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) { send() }
        }
        resolver.registerContentObserver(CallLog.Calls.CONTENT_URI, true, observer)
        send()
        awaitClose { resolver.unregisterContentObserver(observer) }
    }

    private fun query(): List<CallRecord> {
        val out = ArrayList<CallRecord>()
        context.contentResolver.query(CallLog.Calls.CONTENT_URI, projection, null, null, "${CallLog.Calls.DATE} DESC")?.use { c ->
            while (c.moveToNext()) {
                out += CallRecord(
                    id = c.getLong(0), number = c.getString(1).orEmpty(), cachedName = c.getString(2), type = c.getInt(3),
                    date = c.getLong(4), duration = c.getLong(5), photoUri = c.getString(6), isNewMissed = c.getInt(7) == 1,
                )
            }
        }
        return out
    }

    suspend fun delete(id: Long): Int = withContext(Dispatchers.IO) {
        context.contentResolver.delete(ContentUris.withAppendedId(CallLog.Calls.CONTENT_URI, id), null, null)
    }

    suspend fun clear(): Int = withContext(Dispatchers.IO) {
        context.contentResolver.delete(CallLog.Calls.CONTENT_URI, null, null)
    }

    companion object { val CONTENT_URI: Uri = CallLog.Calls.CONTENT_URI }
}
