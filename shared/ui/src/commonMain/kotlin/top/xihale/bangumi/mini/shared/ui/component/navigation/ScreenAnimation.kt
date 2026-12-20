package top.xihale.bangumi.mini.shared.ui.component.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.AnimationConstants
import androidx.compose.animation.core.CubicBezierEasing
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

private val IosTransitionEasing = CubicBezierEasing(0.2833f, 0.99f, 0.31833f, 0.99f)
private val PredictiveBackEasing = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)
private val SPEC_OFFSET = tween<IntOffset>(DURATION, easing = IosTransitionEasing)
private val SPEC_FLOAT = tween<Float>(DURATION, easing = IosTransitionEasing)
private val SPEC_PREDICTIVE_OFFSET = tween<IntOffset>(PREDICTIVE_DURATION, easing = LinearEasing)
private val SPEC_PREDICTIVE_FLOAT = tween<Float>(PREDICTIVE_DURATION, easing = LinearEasing)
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
     * - 顶层页面沿手势反方向微移并缩至 [PREDICTIVE_SCALE_TARGET]，透明度按 [LinearEasing] 1:1 跟随系统进度，
     *   消除 `FastOutLinearInEasing` 前段几乎无变化的滞后感；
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
     * 淡入淡出模式下的预测性返回转场：底层页面保持不透明，仅淡出顶层页面并按线性进度即时响应。
     *
     * @param swipeEdge 触发返回手势的屏幕边缘。
     */
    val predictivePopTransitionSpec: AnimatedContentTransitionScope<Scene<NavKey>>.(swipeEdge: Int) -> ContentTransform = {
        ContentTransform(EnterTransition.None, fadeOut(SPEC_PREDICTIVE_FLOAT))
    }
}

/**
 * 容器展开 / 共享元素模式下的页面基础转场：
 * 使用轻柔的交叉淡入淡出替代横向滑动，避免位移动画与共享边界展开互相拮抗；
 * 当页面之间无匹配共享元素时自动平滑退化为克制的淡入淡出效果。
 */
object ContainerTransformNavTransitions {
    private val SPEC_ENTER_FADE = tween<Float>(durationMillis = 420, easing = ZenTransformEasing)
    private val SPEC_EXIT_FADE = tween<Float>(durationMillis = 360, delayMillis = 60, easing = LinearEasing)
    private val SPEC_ENTER_SCALE = tween<Float>(durationMillis = 460, easing = ZenTransformEasing)
    private val SPEC_POP_ENTER_FADE = tween<Float>(durationMillis = 380, easing = ZenTransformEasing)
    private val SPEC_POP_EXIT_FADE = tween<Float>(durationMillis = 340, easing = ZenTransformEasing)
    private val SPEC_POP_EXIT_SCALE = tween<Float>(durationMillis = 400, easing = ZenTransformEasing)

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
     * 底层页面保持不透明，顶层页面随手势进度微缩并线性淡出，同时允许共享元素反向平滑收拢。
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
