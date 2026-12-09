package app.iosdialer

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File

/**
 * 降级界面：只用系统原生控件，不加载 Compose / Glasmio / 任何原生库。
 * 完整界面崩溃后由 MainActivity 自动跳转到这里，显示崩溃堆栈并提供一个可用的拨号入口。
 */
class CrashFallbackActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val log = runCatching { File(filesDir, "crash.log").readText() }
            .getOrDefault("（没有找到崩溃日志，可能崩溃发生在更早的初始化阶段）")

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 40, 24, 24)
        }
        root.addView(TextView(this).apply {
            text = "上次启动发生崩溃"
            textSize = 22f
        })
        root.addView(TextView(this).apply {
            text = "已切换到简化界面，仍可拨号。请把下面的错误信息截图发给开发者以便定位。"
            textSize = 14f
            setPadding(0, 12, 0, 20)
        })

        val dialRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val input = EditText(this).apply {
            hint = "输入电话号码"
            inputType = InputType.TYPE_CLASS_PHONE
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        dialRow.addView(input)
        dialRow.addView(Button(this).apply {
            text = "拨打"
            setOnClickListener {
                val n = input.text.toString().trim()
                if (n.isNotEmpty()) {
                    runCatching { startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(n)}"))) }
                }
            }
        })
        root.addView(dialRow)

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        scroll.addView(TextView(this).apply {
            text = log
            textSize = 11f
            setTextIsSelectable(true)
        })
        root.addView(scroll)

        val buttons = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        buttons.addView(Button(this).apply {
            text = "重试完整界面"
            setOnClickListener {
                getSharedPreferences("crash", MODE_PRIVATE).edit()
                    .putBoolean("degrade", false)
                    .putLong("retry_at", System.currentTimeMillis())
                    .apply()
                runCatching { File(filesDir, "crash.log").delete() }
                startActivity(
                    Intent(this@CrashFallbackActivity, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                )
                finish()
            }
        })
        buttons.addView(Button(this).apply {
            text = "复制日志"
            setOnClickListener {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("crash", log))
                Toast.makeText(this@CrashFallbackActivity, "已复制崩溃日志", Toast.LENGTH_SHORT).show()
            }
        })
        root.addView(buttons)

        setContentView(root)
    }
}
