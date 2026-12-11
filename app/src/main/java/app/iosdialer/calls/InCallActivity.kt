package app.iosdialer.calls

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.iosdialer.MainActivity
import app.iosdialer.data.ContactsRepository
import app.iosdialer.ui.IosGreen
import app.iosdialer.ui.IosRed
import app.iosdialer.ui.SfSymbols
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.GlasmioBackdropHost
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.icons.GlasmioIconProvider
import io.github.neoruaa.glasmio.icons.SfIcon
import kotlinx.coroutines.delay

/**
 * 来电 / 去电 / 通话中界面。只有应用是默认电话应用、系统 Telecom 绑定 DialerInCallService 时才会出现。
 * 背景是联系人海报（模糊照片 + 深色渐变），按钮全部是 Glasmio 的 Liquid Glass。
 */
class InCallActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        instance = this
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        runCatching { enableEdgeToEdge() }
        setContent {
            GlasmioIconProvider(resolver = SfSymbols) {
                GlasmioTheme(isDark = true) { InCallScreen(onClose = ::finish) }
            }
        }
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    companion object {
        private var instance: InCallActivity? = null
        fun finishIfShown() { instance?.finish() }
    }
}

private val PosterGradient = listOf(Color(0xFF1C2B4B), Color(0xFF2E1A3E), Color(0xFF0B132B))

/** 来电/通话界面：Activity 与 WindowManager 悬浮窗共用这一份 UI。 */
@Composable
internal fun InCallScreen(onClose: () -> Unit) {
    val state by InCallController.state.collectAsStateWithLifecycle()
    val hasCall by InCallController.hasCall.collectAsStateWithLifecycle()
    LaunchedEffect(hasCall) { if (!hasCall) onClose() }
    if (!hasCall) return

    val context = LocalContext.current
    var name by remember(state.number) { mutableStateOf(state.name) }
    var photo by remember(state.number) { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(state.number) {
        if (state.name == null && ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
            val c = runCatching { ContactsRepository(context).lookupByNumber(state.number) }.getOrNull()
            name = c?.name
            c?.photoUri?.let { uri ->
                photo = runCatching {
                    context.contentResolver.openInputStream(Uri.parse(uri))?.use { BitmapFactory.decodeStream(it) }
                }.getOrNull()
            }
        }
    }
    val seconds by produceState(0L, state.connectTimeMillis, state.active) {
        while (true) {
            value = if (state.active && state.connectTimeMillis > 0) (System.currentTimeMillis() - state.connectTimeMillis) / 1000 else 0L
            delay(1000)
        }
    }
    var keypad by remember { mutableStateOf(false) }

    GlasmioBackdropHost(
        modifier = Modifier.fillMaxSize(),
        sampledContent = {
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(PosterGradient))) {
                val b = photo
                if (b != null) Image(b.asImageBitmap(), null, Modifier.fillMaxSize().blur(48.dp), contentScale = ContentScale.Crop)
            }
        },
        overlayContent = {
            Box(Modifier.fillMaxSize()) {
                Column(
                    Modifier.fillMaxWidth().statusBarsPadding().padding(top = 48.dp).align(Alignment.TopCenter),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(name ?: state.number, color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        when {
                            state.ringing -> "手机"
                            state.dialing -> "正在呼叫…"
                            state.active -> "通话中  %02d:%02d".format(seconds / 60, seconds % 60)
                            else -> "正在连接…"
                        },
                        color = Color.White.copy(alpha = 0.75f), fontSize = 16.sp,
                    )
                }
                val bottom = Modifier.align(Alignment.BottomCenter)
                if (state.ringing) {
                    IncomingControls(bottom)
                } else {
                    ActiveControls(
                        state = state, keypad = keypad, onKeypad = { keypad = !keypad },
                        onContacts = {
                            context.startActivity(
                                Intent(context, MainActivity::class.java).putExtra("tab", "contacts")
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT),
                            )
                        },
                        modifier = bottom,
                    )
                }
            }
        },
    )
}

@Composable
private fun IncomingControls(modifier: Modifier) {
    Column(modifier.navigationBarsPadding().padding(bottom = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 56.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            // 不带提醒/短信应用集成：这两个按钮与 iOS 一样拒接来电
            SmallAction("bell.fill", "提醒我") { InCallController.reject() }
            SmallAction("message.fill", "信息") { InCallController.reject() }
        }
        Spacer(Modifier.height(36.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 48.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            BigAction("phone.fill", "接听", IosGreen) { InCallController.answer() }
            BigAction("phone.down.fill", "拒绝", IosRed) { InCallController.reject() }
        }
    }
}

@Composable
private fun SmallAction(symbol: String, label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        GlassSurface(shape = CircleShape, onClick = onClick, modifier = Modifier.size(52.dp)) {
            SfIcon(symbol, label, tint = Color.White, size = 22.dp)
        }
        Spacer(Modifier.height(6.dp))
        Text(label, color = Color.White, fontSize = 12.sp)
    }
}

@Composable
private fun BigAction(symbol: String, label: String, color: Color, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        GlassSurface(
            shape = CircleShape, emphasis = GlassEmphasis.Prominent, navigationSurfaceColor = color,
            onClick = onClick, modifier = Modifier.size(68.dp),
        ) { SfIcon(symbol, label, tint = Color.White, size = 30.dp) }
        Spacer(Modifier.height(6.dp))
        Text(label, color = Color.White, fontSize = 13.sp)
    }
}

@Composable
private fun ActiveControls(
    state: InCallController.UiState, keypad: Boolean, onKeypad: () -> Unit, onContacts: () -> Unit, modifier: Modifier,
) {
    Column(modifier.navigationBarsPadding().padding(bottom = 36.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (keypad) {
            InCallKeypad()
            Spacer(Modifier.height(24.dp))
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 36.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            CallAction("mic.slash.fill", "静音", state.isMuted, enabled = state.supportsMute) { InCallController.toggleMute() }
            CallAction("circle.grid.3x3", "键盘", keypad) { onKeypad() }
            CallAction("speaker.wave.3.fill", "扬声器", state.speakerOn, enabled = state.supportsSpeaker) { InCallController.toggleSpeaker() }
        }
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 36.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            CallAction("plus", "添加通话", false, enabled = false) { }
            CallAction("video.fill", "视频", false, enabled = false) { }
            CallAction("person.crop.circle", "联系人", false) { onContacts() }
        }
        Spacer(Modifier.height(32.dp))
        GlassSurface(
            shape = CircleShape, emphasis = GlassEmphasis.Prominent, navigationSurfaceColor = IosRed,
            onClick = { InCallController.hangUp() }, modifier = Modifier.width(180.dp).height(52.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SfIcon("phone.down.fill", null, tint = Color.White, size = 22.dp)
                Spacer(Modifier.width(6.dp))
                Text("结束通话", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun CallAction(symbol: String, label: String, active: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        GlassSurface(
            shape = CircleShape, enabled = enabled, onClick = onClick,
            emphasis = if (active) GlassEmphasis.Prominent else GlassEmphasis.Regular,
            navigationSurfaceColor = if (active) Color.White else null,
            modifier = Modifier.size(64.dp),
        ) { SfIcon(symbol, label, tint = if (active) Color.Black else Color.White, size = 26.dp) }
        Spacer(Modifier.height(6.dp))
        Text(label, color = Color.White, fontSize = 12.sp)
    }
}

/** 通话中的 DTMF 键盘：直接把按键音送进通话线路。 */
@Composable
private fun InCallKeypad() {
    val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "*", "0", "#")
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        keys.chunked(3).forEach { row ->
            Row {
                row.forEach { d ->
                    Box(
                        Modifier.size(60.dp).clip(CircleShape).clickable { InCallController.playDtmf(d[0]) },
                        contentAlignment = Alignment.Center,
                    ) { Text(d, color = Color.White, fontSize = 28.sp) }
                }
            }
        }
    }
}
