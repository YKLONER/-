package app.iosdialer.calls

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner

/**
 * 来电全屏悬浮窗（WindowManager 实现）。
 *
 * 为什么需要它：Android 10 起后台进程不允许直接 startActivity，来电时
 * InCallService 在后台，Activity 拉起会被系统拦下，界面就"没出现"。
 * 这里用 WindowManager 直接挂一个 TYPE_APPLICATION_OVERLAY 全屏窗口，
 * 不依赖后台启动 Activity 的限制。
 *
 * Android 14 限制说明：
 * - SYSTEM_ALERT_WINDOW（悬浮窗）只能在系统"特殊应用权限"里由用户手动开启，
 *   无法用运行时权限弹窗申请；未开启时 [show] 直接返回 false，调用方回退到 Activity。
 * - Android 14 起 TYPE_APPLICATION_OVERLAY 也不允许覆盖状态栏区域之外的系统对话框，
 *   因此这里用 FLAG_LAYOUT_IN_SCREEN 铺满屏幕，但状态栏仍然可下拉。
 * - 该窗口自身不会再被来电时的锁屏遮挡：设置了 SHOW_WHEN_LOCKED 等价 flag。
 */
class InCallOverlay(private val context: Context) {

    private val windowManager =
        context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
    private var view: ComposeView? = null
    private var owner: OverlayLifecycleOwner? = null

    val isShowing: Boolean get() = view != null

    fun canShow(): Boolean = runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)

    /** 挂载全屏来电界面；返回是否成功。 */
    @SuppressLint("InflateParams")
    fun show(): Boolean {
        if (view != null) return true
        if (!canShow()) return false
        val wm = windowManager ?: return false

        val lifecycleOwner = OverlayLifecycleOwner()
        val compose = ComposeView(context).apply {
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeViewModelStoreOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            setContent { InCallOverlayContent() }
        }
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_SYSTEM_ALERT
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            type,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                // 让内容铺到刘海/手势条下面，UI 自己用 inset padding 避让。
                fitInsetsTypes = 0
            }
        }
        return runCatching {
            wm.addView(compose, params)
            view = compose
            owner = lifecycleOwner
            true
        }.getOrElse {
            owner = null
            view = null
            false
        }
    }

    fun hide() {
        val v = view ?: return
        view = null
        val o = owner
        owner = null
        runCatching { windowManager?.removeViewImmediate(v) }
        o?.destroy()
    }

    /** 来电结束后调用，避免窗口残留。 */
    fun dismissIfShowing() {
        if (isShowing) hide()
    }
}

/** 来电悬浮窗内容：直接复用 InCallActivity 的同一套玻璃界面。 */
@Composable
private fun InCallOverlayContent() {
    InCallScreen(onClose = { InCallOverlayBridge.dismiss() })
}

/** 让 Compose 内容能反向收起窗口，而不必把 Context 一路传下去。 */
internal object InCallOverlayBridge {
    var dismiss: () -> Unit = {}
}

/** 悬浮窗没有 Activity，需要自己提供 Lifecycle / ViewModelStore / SavedStateRegistry。 */
private class OverlayLifecycleOwner : LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateController = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore = ViewModelStore()
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    init {
        savedStateController.performRestore(null)
        lifecycleRegistry.currentState = Lifecycle.State.RESUMED
    }

    fun destroy() {
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        viewModelStore.clear()
    }
}
