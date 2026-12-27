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
 * 在 Android 端查找当前组合所在的弹窗 [Window]，根据 [LocalHideStatusBar] 同步系统状态栏显示状态。
 */
@Composable
actual fun HideDialogStatusBar() {
    val hideStatusBar = LocalHideStatusBar.current
    val view = LocalView.current
    val window = findDialogWindow(view) ?: return

    SideEffect {
        applyDialogStatusBarVisibility(window, hideStatusBar)
    }

    DisposableEffect(window, view, hideStatusBar) {
        applyDialogStatusBarVisibility(window, hideStatusBar)
        val listener = ViewTreeObserver.OnWindowFocusChangeListener { hasFocus ->
            if (hasFocus) {
                applyDialogStatusBarVisibility(window, hideStatusBar)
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
 * 根据设置切换指定弹窗 [window] 的系统状态栏显示状态。
 *
 * @param window 需要配置的弹窗窗口。
 * @param hideStatusBar 是否隐藏系统状态栏。
 */
private fun applyDialogStatusBarVisibility(
    window: Window,
    hideStatusBar: Boolean,
) {
    WindowCompat.getInsetsController(window, window.decorView).apply {
        if (hideStatusBar) {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.statusBars())
        } else {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
            show(WindowInsetsCompat.Type.statusBars())
        }
    }
}
