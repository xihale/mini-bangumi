package com.xiaoyv.bangumi.shared.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * 120Hz 物理动效规格集合
 *
 * 空间变换使用可中断 Spring；透明度与颜色使用无过冲 Tween。
 */
object BgmMotion {
    val EmphasizedEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
    val EmphasizedDecelerateEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val EmphasizedAccelerateEasing = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)

    const val ExitDurationMillis = 80
    const val FastDurationMillis = 110
    const val StandardDurationMillis = 150
    const val EmphasizedDurationMillis = 200

    val PressScaleSpec = spring<Float>(dampingRatio = 0.88f, stiffness = 1600f)
    val FastSpatialSpec = spring<Float>(dampingRatio = 0.90f, stiffness = 1600f)
    val DefaultSpatialSpec = spring<Float>(dampingRatio = 0.92f, stiffness = 1100f)
    val DefaultSizeSpatialSpec = spring<Float>(dampingRatio = 0.95f, stiffness = 1100f)
    val ListItemPlacementSpec = spring<Float>(dampingRatio = 1.00f, stiffness = 900f)
    val ExpressiveSpatialSpec = spring<Float>(dampingRatio = 0.82f, stiffness = 850f)
}

/**
 * 全局减弱动效状态
 *
 * 为 `true` 时表示用户启用了减弱动效，组件应降级为无弹性切换。
 */
val LocalReducedMotion = staticCompositionLocalOf { false }
