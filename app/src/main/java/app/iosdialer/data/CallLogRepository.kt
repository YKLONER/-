package app.iosdialer.data

import android.content.ContentUris
import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.CallLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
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
    /** 部分 ROM（OPPO/ColorOS 等）把骚扰拦截记为自定义 type 52，也一并视为拦截。 */
    val isBlocked: Boolean get() = type == CallLog.Calls.BLOCKED_TYPE || type == 52
    /** 用户主动拒接、挂断的来电。 */
    val isDeclined: Boolean get() = type == CallLog.Calls.REJECTED_TYPE
    val isAnsweredExternally: Boolean get() = type == CallLog.Calls.ANSWERED_EXTERNALLY_TYPE
    val isRejected: Boolean get() = isDeclined || isBlocked
    val isVoicemail: Boolean get() = type == CallLog.Calls.VOICEMAIL_TYPE
    /** 需要在列表里高亮为异常（红色）的来电类型。 */
    val isAlert: Boolean get() = isMissed || isDeclined || isBlocked || type == 52

    /**
     * 精确状态注释：区分未接、拒接、挂断、骚扰拦截、呼入、呼出等。
     * type=52 是部分 ROM（OPPO/ColorOS）的骚扰拦截自定义值。
     */
    val statusLabel: String
        get() = when {
            type == 52 -> "骚扰拦截"
            type == CallLog.Calls.BLOCKED_TYPE -> "骚扰拦截"
            type == CallLog.Calls.MISSED_TYPE -> "未接"
            type == CallLog.Calls.REJECTED_TYPE -> if (duration <= 0) "拒接挂断" else "拒接"
            type == CallLog.Calls.OUTGOING_TYPE -> "呼出"
            type == CallLog.Calls.INCOMING_TYPE -> "呼入"
            type == CallLog.Calls.VOICEMAIL_TYPE -> "语音信箱"
            type == CallLog.Calls.ANSWERED_EXTERNALLY_TYPE -> "其他设备接听"
            else -> "通话"
        }

    /** 只有异常类记录才需要在列表里额外标注状态，呼入呼出不占位。 */
    val showsStatus: Boolean get() = isAlert
}

/** 直接读写系统 CallLog 内容提供者；读取和删除分别需要 READ_CALL_LOG / WRITE_CALL_LOG 运行时权限。 */
class CallLogRepository(private val context: Context) {

    private val projection = arrayOf(
        CallLog.Calls._ID, CallLog.Calls.NUMBER, CallLog.Calls.CACHED_NAME, CallLog.Calls.TYPE,
        CallLog.Calls.DATE, CallLog.Calls.DURATION, CallLog.Calls.CACHED_PHOTO_URI, CallLog.Calls.NEW,
    )

    fun observe(): Flow<List<CallRecord>> = callbackFlow {
        val resolver = context.contentResolver
        // 首帧立刻同步查询一次：通话记录表本身查询很快（几百条），同步首帧能让列表
        // 在权限到位的第一时间就有数据，而不是等 IO 协程调度导致「读不出来/有延迟」。
        trySend(runCatching { query() }.getOrDefault(emptyList()))
        // 后续 ContentObserver 变更走 IO，避免主线程阻塞。
        val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.IO)
        val send = {
            scope.launch {
                trySend(runCatching { query() }.getOrDefault(emptyList()))
            }
        }
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) { send() }
        }
        resolver.registerContentObserver(CallLog.Calls.CONTENT_URI, true, observer)
        awaitClose {
            scope.cancel()
            resolver.unregisterContentObserver(observer)
        }
    }

    private fun query(): List<CallRecord> {
        val out = ArrayList<CallRecord>()
        // 只取最新若干条：避免几千条历史记录一次性读入 + 渲染造成卡顿。
        // 用条数上限而不是时间窗口：设备时钟/记录时间可能与当前时间有偏差，
        // 按时间过滤会把全部记录误伤成空列表（曾经出现过未接来电页完全空白）。
        // 显式捕获并打印异常：以前用 runCatching 静默吞掉，导致「有权限却查不到任何记录」无从定位。
        try {
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI, projection,
                null, null,
                "${CallLog.Calls.DATE} DESC",
            )?.use { c ->
                while (c.moveToNext() && out.size < MAX_ROWS) {
                    out += CallRecord(
                        id = c.getLong(0), number = c.getString(1).orEmpty(), cachedName = c.getString(2), type = c.getInt(3),
                        date = c.getLong(4), duration = c.getLong(5), photoUri = c.getString(6), isNewMissed = c.getInt(7) == 1,
                    )
                }
            } ?: android.util.Log.e("DialerCallLog", "cursor is null")
        } catch (e: Throwable) {
            android.util.Log.e("DialerCallLog", "query failed", e)
        }
        return out
    }

    suspend fun delete(id: Long): Int = withContext(Dispatchers.IO) {
        context.contentResolver.delete(ContentUris.withAppendedId(CallLog.Calls.CONTENT_URI, id), null, null)
    }

    suspend fun clear(): Int = withContext(Dispatchers.IO) {
        context.contentResolver.delete(CallLog.Calls.CONTENT_URI, null, null)
    }

    companion object {
        val CONTENT_URI: Uri = CallLog.Calls.CONTENT_URI
        /** 只保留最新的若干条记录（界面需求：只要最新几天，按条数控制更稳）。 */
        const val MAX_ROWS = 1000
    }
}
