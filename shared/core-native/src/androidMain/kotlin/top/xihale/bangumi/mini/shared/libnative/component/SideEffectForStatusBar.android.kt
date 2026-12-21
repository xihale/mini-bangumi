package top.xihale.bangumi.mini.shared.libnative.component

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowInsetsControllerCompat

/**
 * [SideEffectForStatusBar]
 *
 * @author why
 * @since 2025/1/17
 */
@Composable
actual fun SideEffectForStatusBar(darkTheme: Boolean) {
    val context = LocalContext.current
    val window = (context as? Activity)?.window

    window?.let {
        val controller = remember(window) {
            WindowInsetsControllerCompat(window, window.decorView)
        }
        SideEffect {
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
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