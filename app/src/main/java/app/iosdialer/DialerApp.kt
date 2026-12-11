package app.iosdialer

import android.app.Application
import android.content.Context
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter

/**
 * 全局崩溃捕获：把未捕获异常写入私有文件，并标记下次启动进入降级界面。
 * 这样即使完整（Glasmio）界面在某台设备上崩溃，用户也能看到堆栈并把错误反馈给开发者。
 */
class DialerApp : Application() {

    override fun attachBaseContext(base: Context?) {
        super.attachBaseContext(base)
        installHandler()
    }

    override fun onCreate() {
        super.onCreate()
        installHandler()
        // 供界面层的性能开关在组合外读取偏好；必须在任何 Compose 组合之前设置。
        app.iosdialer.ui.appContextRef = this
    }

    private fun installHandler() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                val text = buildString {
                    append("Device: ").append(android.os.Build.MANUFACTURER).append(' ')
                        .append(android.os.Build.MODEL).append(" / Android ")
                        .append(android.os.Build.VERSION.RELEASE).append(" (API ")
                        .append(android.os.Build.VERSION.SDK_INT).append(")\n")
                    append("Thread: ").append(thread.name).append('\n')
                    append("App: ").append(runCatching {
                        packageManager.getPackageInfo(packageName, 0).versionName
                    }.getOrDefault("?")).append("\n\n")
                    val sw = StringWriter()
                    error.printStackTrace(PrintWriter(sw))
                    append(sw.toString())
                }
                File(filesDir, "crash.log").writeText(text)
                getSharedPreferences("crash", MODE_PRIVATE).edit().putBoolean("degrade", true).apply()
            }
            if (previous != null) previous.uncaughtException(thread, error)
            else kotlin.system.exitProcess(1)
        }
    }
}
