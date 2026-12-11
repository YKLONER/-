package app.iosdialer.calls

import android.content.Intent
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.telecom.VideoProfile

/**
 * 默认电话应用才会被系统 Telecom 绑定的 InCallService。
 * 系统把 Call 交进来后，这里把它映射成 InCallController 的界面状态并启动 InCallActivity。
 */
class DialerInCallService : InCallService() {

    private val callback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) = refresh()
        override fun onDetailsChanged(call: Call, details: Call.Details) = refresh()
        override fun onParentChanged(call: Call, parent: Call?) = refresh()
        override fun onChildrenChanged(call: Call, children: MutableList<Call>) = refresh()
    }

    private val calls = ArrayList<Call>()

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        InCallController.attach(this)
        calls.add(call)
        call.registerCallback(callback)
        refresh()
        if (call.state != Call.STATE_DISCONNECTED) launchScreen()
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        call.unregisterCallback(callback)
        calls.remove(call)
        refresh()
        if (calls.isEmpty()) {
            overlay?.dismissIfShowing()
            InCallActivity.finishIfShown()
        }
    }

    override fun onCallAudioStateChanged(audioState: CallAudioState) {
        super.onCallAudioStateChanged(audioState)
        refresh()
    }

    override fun onMuteStateChanged(isMuted: Boolean) {
        super.onMuteStateChanged(isMuted)
        refresh()
    }

    override fun onDestroy() {
        calls.forEach { it.unregisterCallback(callback) }
        calls.clear()
        overlay?.dismissIfShowing()
        overlay = null
        InCallController.publish(null)
        InCallController.detach(this)
        super.onDestroy()
    }

    private fun refresh() {
        val call = calls.firstOrNull { it.state != Call.STATE_DISCONNECTED } ?: run {
            InCallController.publish(null); return
        }
        val details = call.details
        val audio = callAudioState
        val number = details.handle?.schemeSpecificPart.orEmpty()
        InCallController.publish(
            InCallController.UiState(
                number = number,
                name = details.contactDisplayName?.takeIf { it.isNotBlank() && it != number },
                state = call.state,
                connectTimeMillis = details.connectTimeMillis,
                isMuted = audio?.isMuted == true,
                speakerOn = audio != null && (audio.route and CallAudioState.ROUTE_SPEAKER) != 0,
                supportsMute = details.can(Call.Details.CAPABILITY_MUTE),
                supportsSpeaker = audio != null && (audio.supportedRouteMask and CallAudioState.ROUTE_SPEAKER) != 0,
            ),
        )
    }

    /**
     * 优先后台安全的 WindowManager 悬浮窗；没有悬浮窗权限或挂载失败时，
     * 回退到全屏 Activity（前台/已授权场景下仍可用）。
     */
    private fun launchScreen() {
        if (overlay == null) {
            overlay = InCallOverlay(this).also { o ->
                InCallOverlayBridge.dismiss = { o.dismissIfShowing() }
            }
        }
        if (overlay?.show() == true) return
        val intent = Intent(this, InCallActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        runCatching { startActivity(intent) }
    }

    private var overlay: InCallOverlay? = null

    fun answer() {
        calls.firstOrNull { it.state == Call.STATE_RINGING || it.state == Call.STATE_SIMULATED_RINGING }
            ?.answer(VideoProfile.STATE_AUDIO_ONLY)
    }

    fun reject() {
        calls.firstOrNull { it.state == Call.STATE_RINGING || it.state == Call.STATE_SIMULATED_RINGING }
            ?.reject(false, null)
    }

    fun hangUp() { calls.filter { it.state != Call.STATE_DISCONNECTED }.forEach { it.disconnect() } }

    fun toggleMute() { setMuted(!(callAudioState?.isMuted == true)) }

    fun toggleSpeaker() {
        val speaker = callAudioState?.let { (it.route and CallAudioState.ROUTE_SPEAKER) != 0 } == true
        setAudioRoute(if (speaker) CallAudioState.ROUTE_EARPIECE else CallAudioState.ROUTE_SPEAKER)
    }

    fun playDtmf(digit: Char) {
        val call = calls.firstOrNull { it.state == Call.STATE_ACTIVE } ?: return
        runCatching { call.playDtmfTone(digit) }
    }
}
