package top.xihale.bangumi.mini.shared.ui.component.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.AnimationConstants
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.IntOffset
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene
import androidx.navigationevent.NavigationEvent
import kotlin.reflect.KClass

private const val DURATION = AnimationConstants.DefaultDurationMillis

private val IosTransitionEasing = CubicBezierEasing(0.2833f, 0.99f, 0.31833f, 0.99f)
private val PredictiveBackEasing = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)
private val SPEC_OFFSET = tween<IntOffset>(DURATION, easing = IosTransitionEasing)
private val SPEC_FLOAT = tween<Float>(DURATION, easing = IosTransitionEasing)
private val SPEC_PREDICTIVE_OFFSET = tween<IntOffset>(DURATION, easing = PredictiveBackEasing)
private val SPEC_PREDICTIVE_FLOAT = tween<Float>(DURATION, easing = PredictiveBackEasing)
private val SPEC_PREDICTIVE_FADE_OUT = tween<Float>(DURATION, easing = FastOutLinearInEasing)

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
                if (targetStateIsNavKey(Screen.PreviewMain::class)) fadeIn(SPEC_FLOAT) else slideIntoContainer(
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
     * 滑动模式下的预测性返回转场，遵循 Android 原生（Material 3）预测性返回手感：
     * 使用 `CubicBezierEasing(0.1f, 0.1f, 0f, 1f)` 曲线，当前页向手势对侧边缘微缩至 `0.9f` 并淡出，
     * 底层页面配合轻微视差淡入。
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
                NavigationEvent.EDGE_LEFT -> fadeIn(SPEC_PREDICTIVE_FLOAT) + slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Right,
                    animationSpec = SPEC_PREDICTIVE_OFFSET,
                    initialOffset = { fullOffset -> (fullOffset * 0.05f).toInt() }
                )

                NavigationEvent.EDGE_RIGHT -> fadeIn(SPEC_PREDICTIVE_FLOAT) + slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Left,
                    animationSpec = SPEC_PREDICTIVE_OFFSET,
                    initialOffset = { fullOffset -> (fullOffset * 0.05f).toInt() }
                )

                else -> fadeIn(SPEC_PREDICTIVE_FLOAT)
            }
            ContentTransform(
                targetContentEnter = enterTransition,
                initialContentExit = scaleOut(
                    animationSpec = SPEC_PREDICTIVE_FLOAT,
                    targetScale = 0.9f,
                    transformOrigin = TransformOrigin(pivotX, 0.5f)
                ) + fadeOut(SPEC_PREDICTIVE_FADE_OUT)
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
     * 淡入淡出模式下的预测性返回转场。
     *
     * @param swipeEdge 触发返回手势的屏幕边缘。
     */
    val predictivePopTransitionSpec: AnimatedContentTransitionScope<Scene<NavKey>>.(swipeEdge: Int) -> ContentTransform = {
        ContentTransform(fadeIn(SPEC_PREDICTIVE_FLOAT), fadeOut(SPEC_PREDICTIVE_FLOAT))
    }
}
