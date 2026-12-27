package top.xihale.bangumi.mini.shared.libnative.component

import android.app.Activity
import android.os.Build
import android.view.Window
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlin.concurrent.Volatile

/**
 * 缓存当前应用窗口是否需要隐藏状态栏，供 Activity 在窗口焦点恢复时保持一致状态。
 */
@Volatile
var isStatusBarHidden: Boolean = false
    private set

/**
 * 根据设置应用系统状态栏显示状态与刘海区域布局模式。
 *
 * 隐藏状态栏时允许内容延伸至刘海区域并通过顶部边缘下滑临时呼出状态栏；
 * 显示状态栏时不占用刘海区域，保持系统默认状态栏展示。
 *
 * @param window 需要配置的窗口。
 * @param hideStatusBar 是否隐藏系统状态栏。
 */
fun applyStatusBarPolicy(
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
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val targetCutoutMode = if (hideStatusBar) {
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        } else {
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_NEVER
        }
        val attributes = window.attributes
        if (attributes.layoutInDisplayCutoutMode != targetCutoutMode) {
            attributes.layoutInDisplayCutoutMode = targetCutoutMode
            window.attributes = attributes
        }
    }
}

/**
 * [SideEffectForStatusBar]
 *
 * @author why
 * @since 2025/1/17
 */
@Composable
actual fun SideEffectForStatusBar(
    darkTheme: Boolean,
    hideStatusBar: Boolean,
) {
    val context = LocalContext.current
    val window = (context as? Activity)?.window ?: return
    val controller = remember(window) {
        WindowInsetsControllerCompat(window, window.decorView)
    }
    SideEffect {
        isStatusBarHidden = hideStatusBar
        controller.isAppearanceLightStatusBars = !darkTheme
        controller.isAppearanceLightNavigationBars = !darkTheme
        applyStatusBarPolicy(window, hideStatusBar)
    }
}

/**
 * 在 Android 端局部覆盖系统状态栏图标明暗，并在页面销毁时恢复默认主题配置。
 *
 * @param useLightIcons 为 `true` 时使用浅色（白色）状态栏图标。
 * @param restoreUseLightIcons 离开组合时恢复的图标明暗配置。
 */
@Composable
actual fun StatusBarIconAppearanceEffect(
    useLightIcons: Boolean,
    restoreUseLightIcons: Boolean,
) {
    val context = LocalContext.current
    val window = (context as? Activity)?.window ?: return
    val controller = remember(window) {
        WindowInsetsControllerCompat(window, window.decorView)
    }
    DisposableEffect(controller, useLightIcons, restoreUseLightIcons) {
        controller.isAppearanceLightStatusBars = !useLightIcons
        onDispose {
            controller.isAppearanceLightStatusBars = !restoreUseLightIcons
        }
    }
}