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
        // 用最朴素的 startActivity（不用 ActivityResult launcher —— 系统默认拨号对话框
        // 经 startActivityForResult 启动在部分 ROM 上会被立即取消，看起来像「点了没反应」）。
        // 依次尝试：① 系统标准 ACTION_CHANGE_DEFAULT_DIALER；② RoleManager 请求角色；
        // ③ 本应用详情页（用户可从「默认打开」进入设置）；④ 系统默认应用设置页。
        var opened = runCatching {
            val tm = getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
            if (tm != null) {
                startActivity(
                    Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER)
                        .putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, packageName)
                )
                true
            } else false
        }.getOrDefault(false)
        if (opened) return

        opened = runCatching {
            val rm = getSystemService(ROLE_SERVICE) as? android.app.role.RoleManager
            if (rm != null && rm.isRoleAvailable(android.app.role.RoleManager.ROLE_DIALER)) {
                startActivity(rm.createRequestRoleIntent(android.app.role.RoleManager.ROLE_DIALER))
                true
            } else false
        }.getOrDefault(false)
        if (opened) return

        // 兜底：打开本应用详情页，让用户从系统「默认应用 / 默认打开」里设置；并给出可见反馈。
        val fallback = runCatching {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = android.net.Uri.parse("package:$packageName")
            })
            true
        }.getOrDefault(false)
        if (!fallback) {
            runCatching { startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)) }
        }
        Toast.makeText(this, "请在系统设置中把本应用设为默认电话", Toast.LENGTH_LONG).show()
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
        refreshPermissions()
        vm.refreshDefaultDialer()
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
        if (vm.hasPermission(Manifest.permission.READ_CALL_LOG)) PhoneViewModel.markMissedAsRead(this)
    }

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
            val best = modes.filter {
                it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight
            }.maxByOrNull { it.refreshRate } ?: return@runCatching
            if (best.refreshRate > current.refreshRate + 0.5f) {
                val lp = window.attributes
                lp.preferredDisplayModeId = best.modeId
                window.attributes = lp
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
