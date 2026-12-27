package top.xihale.bangumi.mini.shared.libnative.component

import androidx.compose.runtime.Composable

/**
 * [SideEffectForStatusBar]
 *
 * @author why
 * @since 2025/1/17
 */
/**
 * 根据主题与设置同步系统栏图标明暗、状态栏显示状态及刘海区域布局模式。
 *
 * @param darkTheme 是否为深色主题。
 * @param hideStatusBar 是否隐藏系统状态栏。
 */
@Composable
expect fun SideEffectForStatusBar(
    darkTheme: Boolean,
    hideStatusBar: Boolean = false,
)

/**
 * 局部覆盖当前页面的系统状态栏图标明暗，并在离开组合时恢复应用主题默认值。
 *
 * @param useLightIcons 为 `true` 时使用浅色（白色）状态栏图标，适用于深色背景区域。
 * @param restoreUseLightIcons 离开页面时恢复的状态栏图标明暗。
 */
@Composable
expect fun StatusBarIconAppearanceEffect(
    useLightIcons: Boolean,
    restoreUseLightIcons: Boolean,
)