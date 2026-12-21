package top.xihale.bangumi.mini.shared.ui.platform.component.dialog

import android.view.View
import android.view.ViewTreeObserver
import android.view.Window
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/**
 * 在 Android 端查找当前组合所在的弹窗 [Window]，保持系统状态栏隐藏并支持从顶部边缘下滑临时呼出。
 */
@Composable
actual fun HideDialogStatusBar() {
    val view = LocalView.current
    val window = findDialogWindow(view) ?: return

    SideEffect {
        applyHideStatusBar(window)
    }

    DisposableEffect(window, view) {
        applyHideStatusBar(window)
        val listener = ViewTreeObserver.OnWindowFocusChangeListener { hasFocus ->
            if (hasFocus) {
                applyHideStatusBar(window)
            }
        }
        view.viewTreeObserver.addOnWindowFocusChangeListener(listener)
        onDispose {
            if (view.viewTreeObserver.isAlive) {
                view.viewTreeObserver.removeOnWindowFocusChangeListener(listener)
            }
        }
    }
}

/**
 * 向上遍历视图树，获取包含当前 [view] 的弹窗窗口。
 *
 * @param view 弹窗内容内的任意视图。
 * @return 对应的弹窗 [Window]；若当前不在弹窗窗口内则返回 `null`。
 */
private fun findDialogWindow(view: View): Window? {
    var current: Any? = view
    while (current != null) {
        if (current is DialogWindowProvider) {
            return current.window
        }
        current = (current as? View)?.parent
    }
    return null
}

/**
 * 隐藏指定弹窗 [window] 的系统状态栏，并允许用户通过边缘下滑临时查看。
 *
 * @param window 需要隐藏状态栏的弹窗窗口。
 */
private fun applyHideStatusBar(window: Window) {
    WindowCompat.getInsetsController(window, window.decorView).apply {
        systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        hide(WindowInsetsCompat.Type.statusBars())
    }
}
