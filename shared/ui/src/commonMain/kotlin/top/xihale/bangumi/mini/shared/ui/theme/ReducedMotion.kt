package top.xihale.bangumi.mini.shared.ui.theme

import androidx.compose.runtime.Composable

/**
 * 监听当前平台是否开启了减弱动态效果（例如 Android 的“移除动画”）。
 */
@Composable
expect fun rememberPlatformReducedMotion(): Boolean

/**
 * 根据平台动画时长缩放因子、动画启用状态与 Compose 协程中的 [androidx.compose.ui.MotionDurationScale]
 * 判定当前是否应启用减弱动态效果。
 *
 * @param animatorDurationScale 平台系统动画时长缩放值，不可用时为 `null`。
 * @param animatorsEnabled 平台动画器是否处于启用状态。
 * @param motionDurationScaleFactor Compose 协程上下文中的动画时长缩放因子，不可用时为 `null`。
 */
internal fun isReducedMotionFromScale(
    animatorDurationScale: Float?,
    animatorsEnabled: Boolean = true,
    motionDurationScaleFactor: Float? = null,
): Boolean {
    if (!animatorsEnabled) return true
    if (animatorDurationScale != null) return animatorDurationScale <= 0f
    if (motionDurationScaleFactor != null) return motionDurationScaleFactor <= 0f
    return false
}
