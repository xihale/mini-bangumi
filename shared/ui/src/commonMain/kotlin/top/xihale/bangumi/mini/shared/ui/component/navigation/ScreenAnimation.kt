package top.xihale.bangumi.mini.shared.ui.component.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.AnimationConstants
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.IntOffset
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene
import androidx.navigationevent.NavigationEvent
import kotlin.reflect.KClass

private const val DURATION = AnimationConstants.DefaultDurationMillis
private const val PREDICTIVE_DURATION = 180
private const val PREDICTIVE_SCALE_TARGET = 0.88f
private const val PREDICTIVE_ENTER_PARALLAX = 0.08f
private const val PREDICTIVE_EXIT_PARALLAX = 0.06f

internal val SlideTransitionEasing: Easing = CubicBezierEasing(0f, 0f, 0.58f, 1f)
private val PredictiveBackEasing = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)
internal val PredictiveBackFadeEasing = Easing { fraction ->
    val clamped = fraction.coerceIn(0f, 1f)
    val squared = clamped * clamped
    squared * squared
}
internal val SPEC_OFFSET = tween<IntOffset>(DURATION, easing = SlideTransitionEasing)
internal val SPEC_FLOAT = tween<Float>(DURATION, easing = SlideTransitionEasing)
private val SPEC_PREDICTIVE_OFFSET = tween<IntOffset>(PREDICTIVE_DURATION, easing = LinearEasing)
internal val SPEC_PREDICTIVE_FLOAT = tween<Float>(PREDICTIVE_DURATION, easing = PredictiveBackFadeEasing)
private val SPEC_PREDICTIVE_SCALE = tween<Float>(PREDICTIVE_DURATION, easing = PredictiveBackEasing)

internal fun AnimatedContentTransitionScope<Scene<NavKey>>.initialStateIsNavKey(screen: KClass<*>): Boolean {
    return initialState.key.toString().startsWith(screen.simpleName.orEmpty())
}

internal fun AnimatedContentTransitionScope<Scene<NavKey>>.targetStateIsNavKey(screen: KClass<*>): Boolean {
    return targetState.key.toString().startsWith(screen.simpleName.orEmpty())
}

object EmptyNavTransitions {
    val transitionSpec: AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform = {
        ContentTransform(
            EnterTransition.None,
            ExitTransition.None
        )
    }
    val popTransitionSpec: AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform = {
        ContentTransform(
            EnterTransition.None,
            ExitTransition.None
        )
    }

    /**
     * 无动画模式下的预测性返回转场。
     *
     * @param swipeEdge 触发返回手势的屏幕边缘。
     */
    val predictivePopTransitionSpec: AnimatedContentTransitionScope<Scene<NavKey>>.(swipeEdge: Int) -> ContentTransform = {
        ContentTransform(
            EnterTransition.None,
            ExitTransition.None
        )
    }
}

object DefaultNavTransitions {
    val transitionSpec: AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform = {
        if (targetStateIsNavKey(Screen.PreviewMain::class)) {
            ContentTransform(fadeIn(SPEC_FLOAT), fadeOut(SPEC_FLOAT))
        } else {
            ContentTransform(
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                    animationSpec = SPEC_OFFSET
                ),
                fadeOut(SPEC_FLOAT) + slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                    animationSpec = SPEC_OFFSET,
                    targetOffset = { fullOffset -> (fullOffset * 0.3f).toInt() }
                )
            )
        }
    }

    val popTransitionSpec: AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform = {
        if (initialStateIsNavKey(Screen.PreviewMain::class)) {
            ContentTransform(fadeIn(SPEC_FLOAT), fadeOut(SPEC_FLOAT))
        } else {
            ContentTransform(
                fadeIn(SPEC_FLOAT) + slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = SPEC_OFFSET,
                    initialOffset = { fullOffset -> (fullOffset * 0.3f).toInt() }
                ),
                slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = SPEC_OFFSET,
                )
            )
        }
    }

    /**
     * 滑动模式下的预测性返回转场：
     * - 底层页面保持不透明并仅执行轻微视差位移，避免双重全屏离屏 alpha 混合带来的掉帧与延迟；
     * - 顶层页面沿手势反方向微移并缩至 [PREDICTIVE_SCALE_TARGET]，透明度使用后段加速曲线 [PredictiveBackFadeEasing]，
     *   在中段滑动时保持高可读性，避免双层文字透叠重影；
     * - 使用更短的 [PREDICTIVE_DURATION]（180ms），确保松手提交或取消回弹更跟手。
     *
     * @param swipeEdge 触发返回手势的屏幕边缘，取值为 [NavigationEvent] 的 `EDGE_*` 常量。
     */
    val predictivePopTransitionSpec: AnimatedContentTransitionScope<Scene<NavKey>>.(swipeEdge: Int) -> ContentTransform = { swipeEdge ->
        if (initialStateIsNavKey(Screen.PreviewMain::class)) {
            FadeNavTransitions.predictivePopTransitionSpec(this, swipeEdge)
        } else {
            val pivotX = when (swipeEdge) {
                NavigationEvent.EDGE_LEFT -> 0.85f
                NavigationEvent.EDGE_RIGHT -> 0.15f
                else -> 0.5f
            }
            val enterTransition = when (swipeEdge) {
                NavigationEvent.EDGE_LEFT -> slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Right,
                    animationSpec = SPEC_PREDICTIVE_OFFSET,
                    initialOffset = { fullOffset -> (fullOffset * PREDICTIVE_ENTER_PARALLAX).toInt() }
                )

                NavigationEvent.EDGE_RIGHT -> slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Left,
                    animationSpec = SPEC_PREDICTIVE_OFFSET,
                    initialOffset = { fullOffset -> (fullOffset * PREDICTIVE_ENTER_PARALLAX).toInt() }
                )

                else -> EnterTransition.None
            }
            val exitSlide = when (swipeEdge) {
                NavigationEvent.EDGE_LEFT -> slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Right,
                    animationSpec = SPEC_PREDICTIVE_OFFSET,
                    targetOffset = { fullOffset -> (fullOffset * PREDICTIVE_EXIT_PARALLAX).toInt() }
                )

                NavigationEvent.EDGE_RIGHT -> slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Left,
                    animationSpec = SPEC_PREDICTIVE_OFFSET,
                    targetOffset = { fullOffset -> (fullOffset * PREDICTIVE_EXIT_PARALLAX).toInt() }
                )

                else -> ExitTransition.None
            }
            ContentTransform(
                targetContentEnter = enterTransition,
                initialContentExit = scaleOut(
                    animationSpec = SPEC_PREDICTIVE_SCALE,
                    targetScale = PREDICTIVE_SCALE_TARGET,
                    transformOrigin = TransformOrigin(pivotX, 0.5f)
                ) + exitSlide + fadeOut(SPEC_PREDICTIVE_FLOAT)
            )
        }
    }
}


object FadeNavTransitions {
    val transitionSpec: AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform = {
        ContentTransform(fadeIn(SPEC_FLOAT), fadeOut(SPEC_FLOAT))
    }

    val popTransitionSpec: AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform = {
        ContentTransform(fadeIn(SPEC_FLOAT), fadeOut(SPEC_FLOAT))
    }

    /**
     * 淡入淡出模式下的预测性返回转场：底层页面保持不透明，顶层页面按后段加速曲线 [PredictiveBackFadeEasing] 淡出，
     * 避免中段滑动时出现双层文字重影。
     *
     * @param swipeEdge 触发返回手势的屏幕边缘。
     */
    val predictivePopTransitionSpec: AnimatedContentTransitionScope<Scene<NavKey>>.(swipeEdge: Int) -> ContentTransform = {
        ContentTransform(EnterTransition.None, fadeOut(SPEC_PREDICTIVE_FLOAT))
    }
}

/**
 * 一级主 Tab 切换转场：使用轻快的 150ms 交叉淡入淡出替代单帧硬切。
 */
object TabCrossfadeNavTransitions {
    internal const val DURATION_MS = 150
    internal val SPEC_FADE = tween<Float>(durationMillis = DURATION_MS, easing = FastOutSlowInEasing)

    val transitionSpec: AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform = {
        ContentTransform(fadeIn(SPEC_FADE), fadeOut(SPEC_FADE))
    }

    val popTransitionSpec: AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform = {
        ContentTransform(fadeIn(SPEC_FADE), fadeOut(SPEC_FADE))
    }

    /**
     * 一级 Tab 切换不参与预测性返回缩放，保持无动画退化。
     *
     * @param swipeEdge 触发返回手势的屏幕边缘。
     */
    val predictivePopTransitionSpec: AnimatedContentTransitionScope<Scene<NavKey>>.(swipeEdge: Int) -> ContentTransform =
        EmptyNavTransitions.predictivePopTransitionSpec
}

/**
 * 容器展开 / 共享元素模式下的页面基础转场：
 * 使用轻柔且利落的交叉淡入淡出替代横向滑动，避免位移动画与共享边界展开互相拮抗；
 * 当页面之间无匹配共享元素时自动平滑退化为克制的淡入淡出效果。
 */
object ContainerTransformNavTransitions {
    internal val SPEC_ENTER_FADE = tween<Float>(durationMillis = 260, easing = ZenTransformEasing)
    internal val SPEC_EXIT_FADE = tween<Float>(durationMillis = CONTAINER_TRANSFORM_EXIT_DURATION_MS, easing = ZenTransformEasing)
    internal val SPEC_ENTER_SCALE = tween<Float>(durationMillis = 280, easing = ZenTransformEasing)
    internal val SPEC_POP_EXIT_FADE = tween<Float>(durationMillis = CONTAINER_TRANSFORM_EXIT_DURATION_MS, easing = ZenTransformEasing)
    internal val SPEC_POP_EXIT_SCALE = tween<Float>(durationMillis = CONTAINER_TRANSFORM_EXIT_DURATION_MS, easing = ZenTransformEasing)

    val transitionSpec: AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform = {
        ContentTransform(
            targetContentEnter = fadeIn(SPEC_ENTER_FADE) + scaleIn(
                animationSpec = SPEC_ENTER_SCALE,
                initialScale = 0.96f,
            ),
            initialContentExit = fadeOut(SPEC_EXIT_FADE),
        )
    }

    val popTransitionSpec: AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform = {
        ContentTransform(
            targetContentEnter = EnterTransition.None,
            initialContentExit = fadeOut(SPEC_POP_EXIT_FADE) + scaleOut(
                animationSpec = SPEC_POP_EXIT_SCALE,
                targetScale = 0.97f,
            ),
        )
    }

    /**
     * 容器展开模式下的预测性返回转场：
     * 底层页面保持不透明，顶层页面随手势进度微缩并按后段加速曲线淡出，同时允许共享元素反向平滑收拢。
     *
     * @param swipeEdge 触发返回手势的屏幕边缘。
     */
    val predictivePopTransitionSpec: AnimatedContentTransitionScope<Scene<NavKey>>.(swipeEdge: Int) -> ContentTransform = { swipeEdge ->
        if (initialStateIsNavKey(Screen.PreviewMain::class)) {
            FadeNavTransitions.predictivePopTransitionSpec(this, swipeEdge)
        } else {
            val pivotX = when (swipeEdge) {
                NavigationEvent.EDGE_LEFT -> 0.85f
                NavigationEvent.EDGE_RIGHT -> 0.15f
                else -> 0.5f
            }
            ContentTransform(
                targetContentEnter = EnterTransition.None,
                initialContentExit = scaleOut(
                    animationSpec = SPEC_PREDICTIVE_SCALE,
                    targetScale = 0.92f,
                    transformOrigin = TransformOrigin(pivotX, 0.5f),
                ) + fadeOut(SPEC_PREDICTIVE_FLOAT),
            )
        }
    }
}
