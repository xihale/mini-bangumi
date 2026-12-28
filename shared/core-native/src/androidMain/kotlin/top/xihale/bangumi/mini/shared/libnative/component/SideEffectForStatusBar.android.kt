package top.xihale.bangumi.mini.shared.libnative.component

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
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

private const val STATUS_BAR_PREFS_NAME = "status_bar_policy_mirror"
private const val KEY_HIDE_STATUS_BAR = "hide_status_bar"

/**
 * 缓存当前应用窗口是否需要隐藏状态栏，供 Activity 在窗口焦点恢复时保持一致状态。
 */
@Volatile
var isStatusBarHidden: Boolean = false
    private set

/**
 * 根据系统 API 级别计算边到边展示所需的刘海区域布局模式。
 *
 * Android 11（API 30）及以上使用 [WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS]，
 * Android 9 与 10（API 28–29）使用 [WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES]，
 * 低于 Android 9 的系统不支持刘海布局模式配置，返回 `null`。
 *
 * @param sdkInt 当前 Android 系统的 API 级别（如 [Build.VERSION.SDK_INT]）。
 */
fun resolveDisplayCutoutMode(sdkInt: Int): Int? = when {
    sdkInt >= Build.VERSION_CODES.R -> WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
    sdkInt >= Build.VERSION_CODES.P -> WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
    else -> null
}

/**
 * 从指定的 [SharedPreferences] 镜像中读取状态栏隐藏配置，缺省时回退为 `false`。
 *
 * @param preferences 存储状态栏隐藏镜像配置的 [SharedPreferences] 实例。
 */
fun readCachedHideStatusBar(preferences: SharedPreferences?): Boolean =
    preferences?.getBoolean(KEY_HIDE_STATUS_BAR, false) ?: false

/**
 * 将状态栏隐藏配置异步写入指定的 [SharedPreferences] 镜像，值未变化时跳过写入。
 *
 * @param preferences 存储状态栏隐藏镜像配置的 [SharedPreferences] 实例。
 * @param hideStatusBar 是否隐藏系统状态栏。
 */
fun saveCachedHideStatusBar(
    preferences: SharedPreferences?,
    hideStatusBar: Boolean,
) {
    if (preferences == null) return
    if (preferences.contains(KEY_HIDE_STATUS_BAR) &&
        preferences.getBoolean(KEY_HIDE_STATUS_BAR, false) == hideStatusBar
    ) {
        return
    }
    preferences.edit().putBoolean(KEY_HIDE_STATUS_BAR, hideStatusBar).apply()
}

/**
 * 在冷启动阶段同步读取状态栏隐藏镜像配置并初始化 [isStatusBarHidden]。
 *
 * 首次启动或清除数据后镜像为空时默认返回 `false`，与 `ComposeSetting.UIConfig.hideStatusBar` 默认值一致。
 *
 * @param context 用于获取应用私有 [SharedPreferences] 的上下文。
 */
fun loadCachedHideStatusBar(context: Context): Boolean {
    val cached = readCachedHideStatusBar(statusBarMirrorPreferences(context))
    isStatusBarHidden = cached
    return cached
}

/**
 * 将状态栏隐藏配置异步镜像至应用私有 [SharedPreferences]，供下次冷启动同步读取。
 *
 * @param context 用于获取应用私有 [SharedPreferences] 的上下文。
 * @param hideStatusBar 是否隐藏系统状态栏。
 */
fun saveCachedHideStatusBar(
    context: Context,
    hideStatusBar: Boolean,
) {
    saveCachedHideStatusBar(statusBarMirrorPreferences(context), hideStatusBar)
}

private fun statusBarMirrorPreferences(context: Context): SharedPreferences =
    (context.applicationContext ?: context).getSharedPreferences(
        STATUS_BAR_PREFS_NAME,
        Context.MODE_PRIVATE,
    )

/**
 * 根据设置应用系统状态栏显示状态与边到边刘海区域布局模式。
 *
 * 无论是否隐藏系统状态栏，Android 9 及以上均允许内容延伸至刘海区域以避免出现顶部黑边；
 * 隐藏状态栏时通过顶部边缘下滑临时呼出状态栏，显示状态栏时恢复系统默认交互行为。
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
        val targetCutoutMode = resolveDisplayCutoutMode(Build.VERSION.SDK_INT) ?: return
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
        saveCachedHideStatusBar(context, hideStatusBar)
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