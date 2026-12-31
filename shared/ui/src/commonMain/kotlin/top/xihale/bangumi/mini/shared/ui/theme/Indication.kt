package top.xihale.bangumi.mini.shared.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

internal const val DEFAULT_INDICATION_FADE_IN_MS = 100
internal const val DEFAULT_INDICATION_FADE_OUT_MS = 150

/**
 * 计算淡入按压/悬停/聚焦指示器的目标遮罩透明度。
 *
 * @param isPressed 当前是否处于按压态。
 * @param isHovered 当前是否处于悬停态。
 * @param isFocused 当前是否处于聚焦态。
 * @param pressedAlpha 按压态目标透明度。
 * @param hoveredOrFocusedAlpha 悬停或聚焦态目标透明度。
 */
internal fun resolveIndicationTargetAlpha(
    isPressed: Boolean,
    isHovered: Boolean,
    isFocused: Boolean,
    pressedAlpha: Float,
    hoveredOrFocusedAlpha: Float,
): Float = when {
    isPressed -> pressedAlpha
    isHovered || isFocused -> hoveredOrFocusedAlpha
    else -> 0f
}

/**
 * 计算淡入淡出反馈动画时长；启用减弱动态效果时返回 0 以便立即切换。
 *
 * @param currentAlpha 当前遮罩透明度。
 * @param targetAlpha 目标遮罩透明度。
 * @param reducedMotion 是否启用减弱动态效果。
 */
internal fun resolveIndicationFadeDurationMs(
    currentAlpha: Float,
    targetAlpha: Float,
    reducedMotion: Boolean,
): Int {
    if (reducedMotion) return 0
    return if (targetAlpha > currentAlpha) {
        DEFAULT_INDICATION_FADE_IN_MS
    } else {
        DEFAULT_INDICATION_FADE_OUT_MS
    }
}

object NoIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode {
        return NoIndicationInstance()
    }

    override fun hashCode(): Int = -1
    override fun equals(other: Any?) = other === this

    private class NoIndicationInstance : Modifier.Node(), DrawModifierNode {
        override fun ContentDrawScope.draw() {
            drawContent()
        }
    }
}


/**
 * 随明暗主题自适应的淡入按压与悬停反馈指示器。
 *
 * @param darkTheme 当前是否处于深色主题；深色主题下使用浅色高亮遮罩，浅色主题下使用深色遮罩。
 * @param reducedMotion 当前是否启用减弱动态效果；启用时直接瞬时切换遮罩透明度，不播放淡入淡出补间。
 */
class DefaultIndication(
    private val darkTheme: Boolean = false,
    private val reducedMotion: Boolean = false,
) : IndicationNodeFactory {

    internal val pressedColor: Color = if (darkTheme) {
        Color(0x24FFFFFF)
    } else {
        Color(0x20333333)
    }

    internal val hoveredOrFocusedColor: Color = if (darkTheme) {
        Color(0x14FFFFFF)
    } else {
        Color(0x10333333)
    }

    private val baseOverlayColor: Color = pressedColor.copy(alpha = 1f)

    override fun create(interactionSource: InteractionSource): DelegatableNode =
        DefaultIndicationInstance(
            interactionSource = interactionSource,
            baseOverlayColor = baseOverlayColor,
            pressedAlpha = pressedColor.alpha,
            hoveredOrFocusedAlpha = hoveredOrFocusedColor.alpha,
            reducedMotion = reducedMotion,
        )

    override fun hashCode(): Int {
        var result = darkTheme.hashCode()
        result = 31 * result + reducedMotion.hashCode()
        return result
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is DefaultIndication) return false
        return darkTheme == other.darkTheme && reducedMotion == other.reducedMotion
    }

    private class DefaultIndicationInstance(
        private val interactionSource: InteractionSource,
        private val baseOverlayColor: Color,
        private val pressedAlpha: Float,
        private val hoveredOrFocusedAlpha: Float,
        private val reducedMotion: Boolean,
    ) : Modifier.Node(), DrawModifierNode {
        private val overlayAlpha = Animatable(0f)
        private var alphaAnimationJob: Job? = null

        override fun onAttach() {
            coroutineScope.launch {
                if (overlayAlpha.value != 0f) {
                    overlayAlpha.snapTo(0f)
                    invalidateDraw()
                }
                var pressCount = 0
                var hoverCount = 0
                var focusCount = 0
                var currentTargetAlpha = 0f

                interactionSource.interactions.collect { interaction ->
                    when (interaction) {
                        is PressInteraction.Press -> pressCount++
                        is PressInteraction.Release -> pressCount = (pressCount - 1).coerceAtLeast(0)
                        is PressInteraction.Cancel -> pressCount = (pressCount - 1).coerceAtLeast(0)
                        is HoverInteraction.Enter -> hoverCount++
                        is HoverInteraction.Exit -> hoverCount = (hoverCount - 1).coerceAtLeast(0)
                        is FocusInteraction.Focus -> focusCount++
                        is FocusInteraction.Unfocus -> focusCount = (focusCount - 1).coerceAtLeast(0)
                    }

                    val targetAlpha = resolveIndicationTargetAlpha(
                        isPressed = pressCount > 0,
                        isHovered = hoverCount > 0,
                        isFocused = focusCount > 0,
                        pressedAlpha = pressedAlpha,
                        hoveredOrFocusedAlpha = hoveredOrFocusedAlpha,
                    )

                    if (targetAlpha != currentTargetAlpha) {
                        currentTargetAlpha = targetAlpha
                        alphaAnimationJob?.cancel()
                        alphaAnimationJob = coroutineScope.launch {
                            val durationMillis = resolveIndicationFadeDurationMs(
                                currentAlpha = overlayAlpha.value,
                                targetAlpha = targetAlpha,
                                reducedMotion = reducedMotion,
                            )
                            if (durationMillis <= 0) {
                                overlayAlpha.snapTo(targetAlpha)
                                invalidateDraw()
                            } else {
                                overlayAlpha.animateTo(
                                    targetValue = targetAlpha,
                                    animationSpec = tween(durationMillis = durationMillis),
                                ) {
                                    invalidateDraw()
                                }
                            }
                        }
                    }
                }
            }
        }

        override fun onDetach() {
            alphaAnimationJob?.cancel()
            alphaAnimationJob = null
        }

        override fun ContentDrawScope.draw() {
            drawContent()
            val alpha = overlayAlpha.value
            if (alpha > 0f) {
                drawRect(
                    color = baseOverlayColor.copy(alpha = alpha),
                    size = size,
                )
            }
        }
    }
}