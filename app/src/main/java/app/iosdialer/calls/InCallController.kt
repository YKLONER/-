package app.iosdialer.calls

import android.telecom.Call
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** 通话界面共享状态：DialerInCallService 写入，InCallActivity 读取并回传操作。 */
object InCallController {

    data class UiState(
        val number: String = "",
        val name: String? = null,
        val state: Int = Call.STATE_NEW,
        val connectTimeMillis: Long = 0L,
        val isMuted: Boolean = false,
        val speakerOn: Boolean = false,
        val supportsMute: Boolean = true,
        val supportsSpeaker: Boolean = true,
    ) {
        val ringing: Boolean get() = state == Call.STATE_RINGING || state == Call.STATE_SIMULATED_RINGING
        val dialing: Boolean get() = state == Call.STATE_DIALING || state == Call.STATE_PULLING_CALL
        val active: Boolean get() = state == Call.STATE_ACTIVE
        val displayName: String get() = name?.takeIf { it.isNotBlank() } ?: number
    }

    val state: StateFlow<UiState> = MutableStateFlow(UiState())
    val hasCall: StateFlow<Boolean> = MutableStateFlow(false)

    private var service: DialerInCallService? = null
    fun attach(s: DialerInCallService) { service = s }
    fun detach(s: DialerInCallService) { if (service === s) service = null }

    fun answer() { service?.answer() }
    fun reject() { service?.reject() }
    fun hangUp() { service?.hangUp() }
    fun toggleMute() { service?.toggleMute() }
    fun toggleSpeaker() { service?.toggleSpeaker() }
    fun playDtmf(digit: Char) { service?.playDtmf(digit) }

    internal fun publish(s: UiState?) {
        (state as MutableStateFlow).value = s ?: UiState()
        (hasCall as MutableStateFlow).value = s != null
    }
}
