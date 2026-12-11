package app.iosdialer

import android.Manifest
import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.telecom.TelecomManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import app.iosdialer.ui.PhoneApp

class MainActivity : ComponentActivity() {

    private val vm: PhoneViewModel by viewModels()

    private val permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { refreshPermissions() }
    private fun requestDialerRole() {
        // 关键：优先用 RoleManager.createRequestRoleIntent —— 这是 Android 10+ 唯一能真正弹出
        // 「设为默认电话应用」对话框的入口。之前先试 ACTION_CHANGE_DEFAULT_DIALER，
        // 隐式 Intent 在 ColorOS 上常被系统直接吞掉（startActivity 返回但什么都不弹），
        // 代码却 return 了，所以表现为「点了没反应」。
        val roleIntent = runCatching {
            val rm = getSystemService(ROLE_SERVICE) as? android.app.role.RoleManager
            if (rm != null && rm.isRoleAvailable(android.app.role.RoleManager.ROLE_DIALER)) {
                rm.createRequestRoleIntent(android.app.role.RoleManager.ROLE_DIALER)
            } else null
        }.getOrNull()
        if (roleIntent != null) {
            runCatching { startActivity(roleIntent); return }
        }

        // 次选：TelecomManager 的标准 action（带包名）。
        val tmOpened = runCatching {
            val tm = getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
            if (tm != null) {
                startActivity(
                    Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER)
                        .putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, packageName)
                )
                true
            } else false
        }.getOrDefault(false)
        if (tmOpened) return

        // 兜底：直接打开系统「默认应用 → 电话」设置页，用户手动选本应用。
        val opened = runCatching {
            startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
            true
        }.getOrDefault(false)
        if (!opened) {
            runCatching {
                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = android.net.Uri.parse("package:$packageName")
                })
            }
        }
        Toast.makeText(this, "请在系统设置 → 默认应用 → 电话 中选择本应用", Toast.LENGTH_LONG).show()
    }

    private val required = listOf(
        Manifest.permission.READ_CALL_LOG, Manifest.permission.READ_CONTACTS, Manifest.permission.CALL_PHONE,
        Manifest.permission.WRITE_CALL_LOG, Manifest.permission.POST_NOTIFICATIONS,
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 请求同分辨率下刷新率最高的显示模式，让 120Hz 设备跑满高刷；不支持就静默忽略
        runCatching { requestHighRefreshRate() }
        // 上一次启动发生崩溃：进入不依赖 Compose / Glasmio 的诊断与降级界面
        if (shouldDegrade()) {
            startActivity(Intent(this, CrashFallbackActivity::class.java))
            finish()
            return
        }
        runCatching { enableEdgeToEdge() }
        runCatching { refreshPermissions() }
        vm.askPermissions = { runCatching { permissionLauncher.launch(required.toTypedArray()) } }
        vm.becomeDefaultDialerAction = { requestDialerRole() }
        runCatching { handleIntent(intent) }
        val prefs = getSharedPreferences("setup", MODE_PRIVATE)
        setContent {
            // 引导页显示状态必须放进 Compose state：只写 SharedPreferences 不会触发重组，
            // 导致点了「继续」弹窗不消失、要清后台重进才正常。这里点完立即置 false 关闭弹窗。
            var introVisible by remember { mutableStateOf(!prefs.getBoolean("intro_shown", false)) }
            PhoneApp(
                vm = vm,
                showIntro = introVisible,
                onIntroDone = { proceed ->
                    introVisible = false
                    prefs.edit().putBoolean("intro_shown", true).apply()
                    if (proceed) runCatching { permissionLauncher.launch(required.toTypedArray()) }
                },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        runCatching { requestHighRefreshRate() }
        refreshPermissions()
        vm.refreshDefaultDialer()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        // 窗口重新获得焦点时重新申请高刷（部分 ROM 会重置 preferredDisplayModeId / 帧率投票）
        if (hasFocus) runCatching { requestHighRefreshRate() }
    }

    override fun onPause() {
        super.onPause()
        // 离开前台时撤销固定帧率，别让别的应用被我们的投票带住。
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { window.decorView.setRequestedFrameRate(0f) }
        }
    }

    /** 其他应用的 tel: 拨号请求直接填进键盘。 */
    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        val data: Uri? = intent.data
        if (data != null && data.scheme == "tel") {
            vm.setNumber(Uri.decode(data.schemeSpecificPart.orEmpty()))
            vm.tab.value = Tab.Keypad
        } else if (intent.getStringExtra("tab") == "contacts") {
            vm.tab.value = Tab.Contacts
        }
    }

    private fun refreshPermissions() {
        vm.permissions.value = required.filter {
            ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
        }.toSet()
        // 标记未接来电为已读是一次 ContentResolver 写操作，绝不能放在 onResume 主线程，
        // 否则每次回到前台（包括冷启动）都会阻塞界面。丢到后台线程，且只做一次。
        if (vm.hasPermission(Manifest.permission.READ_CALL_LOG) && !missedMarkedOnce) {
            missedMarkedOnce = true
            // 延迟到首屏通话记录查询完成后再做，避免写操作触发 ContentObserver
            // 立刻二次查询、和首屏抢 ContentProvider 锁造成「读得慢」。
            Thread {
                try { Thread.sleep(1500) } catch (_: InterruptedException) { return@Thread }
                runCatching { PhoneViewModel.markMissedAsRead(applicationContext) }
            }.start()
        }
    }

    private var missedMarkedOnce = false

    /**
     * 在同分辨率下选刷新率最高的 Display.Mode，通过 preferredDisplayModeId 让本窗口
     * 尽量跑在 120Hz。只改这一个窗口属性，厂商不支持或模式列表异常时静默跳过。
     */
    private fun requestHighRefreshRate() {
        runCatching {
            val d = display ?: return@runCatching
            val modes = d.supportedModes
            if (modes.isEmpty()) return@runCatching
            val current = d.mode
            // 优先 120Hz：这一档在 ColorOS 上最稳，144Hz 往往只在游戏模式才会被真正提交。
            // 没有 120 时退到同分辨率下的最高档。
            val sameSize = modes.filter {
                it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight
            }
            if (sameSize.isEmpty()) return@runCatching
            val target = sameSize.filter { it.refreshRate >= 115f && it.refreshRate <= 125f }
                .maxByOrNull { it.refreshRate }
                ?: sameSize.maxByOrNull { it.refreshRate } ?: return@runCatching

            val lp = window.attributes
            lp.preferredDisplayModeId = target.modeId
            // 部分厂商 ROM 不认 preferredDisplayModeId，preferredRefreshRate 作为兜底
            lp.preferredRefreshRate = target.refreshRate
            window.attributes = lp

            // Android 11+ 的帧率投票接口：ColorOS / MIUI 等更认这个，
            // 旧的 preferredDisplayModeId 只在窗口创建时生效，之后常被系统重置。
            // 注意：这只是一个「申请」，系统只有在应用能持续在 8.3ms 内出帧时才真正切到 120Hz。
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                // View#setRequestedFrameRate 才是窗口层可用的帧率投票入口（Window 上没有这个 API）。
                runCatching {
                    window.decorView.setRequestedFrameRate(target.refreshRate.coerceAtMost(120f))
                }
            }
        }
    }

    /**
     * 是否需要进入降级界面：
     * 1) Java 异常处理器记录的标记；
     * 2) 系统记录的本次进程崩溃（含 native 崩溃），覆盖 Java 处理器捕获不到的情况。
     * 「重试完整界面」会写入 retry_at，避免同一条历史崩溃记录把用户无限弹回降级界面。
     */
    private fun shouldDegrade(): Boolean {
        val prefs = getSharedPreferences("crash", MODE_PRIVATE)
        // 覆盖安装新版本后，旧版本遗留的崩溃标记与系统崩溃记录都不应再触发降级，
        // 否则即使已修复，用户仍会被弹回诊断界面而看不到完整 UI。
        val version = runCatching {
            packageManager.getPackageInfo(packageName, 0).longVersionCode
        }.getOrDefault(-1L)
        if (prefs.getLong("crash_version", -1L) != version) {
            prefs.edit()
                .putLong("crash_version", version)
                .putBoolean("degrade", false)
                .putLong("retry_at", System.currentTimeMillis())
                .apply()
            return false
        }
        if (prefs.getBoolean("degrade", false)) return true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return runCatching {
                val am = getSystemService(ActivityManager::class.java)
                val info = am?.getHistoricalProcessExitReasons(packageName, 0, 1)?.firstOrNull()
                val retryAt = prefs.getLong("retry_at", 0L)
                info != null &&
                    (info.reason == ApplicationExitInfo.REASON_CRASH ||
                        info.reason == ApplicationExitInfo.REASON_CRASH_NATIVE) &&
                    info.timestamp > retryAt &&
                    System.currentTimeMillis() - info.timestamp < 30 * 60 * 1000L
            }.getOrDefault(false)
        }
        return false
    }
}
