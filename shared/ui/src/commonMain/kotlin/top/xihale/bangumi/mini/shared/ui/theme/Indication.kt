package top.xihale.bangumi.mini.shared.ui.theme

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
import kotlinx.coroutines.launch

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
 */
class DefaultIndication(
    private val darkTheme: Boolean = false,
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

    override fun create(interactionSource: InteractionSource): DelegatableNode =
        DefaultIndicationInstance(
            interactionSource = interactionSource,
            pressedColor = pressedColor,
            hoveredOrFocusedColor = hoveredOrFocusedColor,
        )

    override fun hashCode(): Int = darkTheme.hashCode()

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is DefaultIndication) return false
        return darkTheme == other.darkTheme
    }

    private class DefaultIndicationInstance(
        private val interactionSource: InteractionSource,
        private val pressedColor: Color,
        private val hoveredOrFocusedColor: Color,
    ) : Modifier.Node(), DrawModifierNode {
        private var isPressed = false
        private var isHovered = false
        private var isFocused = false

        override fun onAttach() {
            coroutineScope.launch {
                var pressCount = 0
                var hoverCount = 0
                var focusCount = 0
                interactionSource.interactions.collect { interaction ->
                    when (interaction) {
                        is PressInteraction.Press -> pressCount++
                        is PressInteraction.Release -> pressCount--
                        is PressInteraction.Cancel -> pressCount--
                        is HoverInteraction.Enter -> hoverCount++
                        is HoverInteraction.Exit -> hoverCount--
                        is FocusInteraction.Focus -> focusCount++
                        is FocusInteraction.Unfocus -> focusCount--
                    }
                    val pressed = pressCount > 0
                    val hovered = hoverCount > 0
                    val focused = focusCount > 0
                    var invalidateNeeded = false
                    if (isPressed != pressed) {
                        isPressed = pressed
                        invalidateNeeded = true
                    }
                    if (isHovered != hovered) {
                        isHovered = hovered
                        invalidateNeeded = true
                    }
                    if (isFocused != focused) {
                        isFocused = focused
                        invalidateNeeded = true
                    }
                    if (invalidateNeeded) invalidateDraw()
                }
            }
        }

        override fun ContentDrawScope.draw() {
            drawContent()
            if (isPressed) {
                drawRect(color = pressedColor, size = size)
            } else if (isHovered || isFocused) {
                drawRect(color = hoveredOrFocusedColor, size = size)
            }
        }
    }
}