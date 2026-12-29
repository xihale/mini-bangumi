package top.xihale.bangumi.mini.shared.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class DarkThemeTokensAndIndicationTest {

    @Test
    fun darkPrimaryAndWishContainersAreOpaque() {
        assertEquals(1f, primaryContainerDark.alpha)
        assertEquals(1f, DarkBgmSemanticColors.statusWishContainer.alpha)
    }

    @Test
    fun darkPrimaryAndWishContainersMeetWcagAaContrast() {
        val onPrimaryContrast = contrastRatio(onPrimaryContainerDark, primaryContainerDark)
        assertTrue(
            onPrimaryContrast >= 4.5,
            "Expected onPrimaryContainerDark contrast >= 4.5 over primaryContainerDark, got $onPrimaryContrast",
        )

        val statusWishContrast = contrastRatio(
            DarkBgmSemanticColors.statusWish,
            DarkBgmSemanticColors.statusWishContainer,
        )
        assertTrue(
            statusWishContrast >= 4.5,
            "Expected statusWish contrast >= 4.5 over statusWishContainer, got $statusWishContrast",
        )
    }

    @Test
    fun lightContainerTokensRemainUnchanged() {
        assertEquals(Color(0xFFFFD9DE), primaryContainerLight)
        assertEquals(Color(0xFFFFD9DE), LightBgmSemanticColors.statusWishContainer)
    }

    @Test
    fun defaultIndicationUsesThemeAwareOverlays() {
        val light = DefaultIndication(darkTheme = false)
        val dark = DefaultIndication(darkTheme = true)

        assertEquals(Color(0x20333333), light.pressedColor)
        assertEquals(Color(0x10333333), light.hoveredOrFocusedColor)

        assertTrue(dark.pressedColor.red > 0.9f && dark.pressedColor.green > 0.9f && dark.pressedColor.blue > 0.9f)
        assertTrue(dark.hoveredOrFocusedColor.red > 0.9f && dark.hoveredOrFocusedColor.green > 0.9f && dark.hoveredOrFocusedColor.blue > 0.9f)
        assertTrue(dark.pressedColor.alpha > dark.hoveredOrFocusedColor.alpha)
        assertTrue(dark.hoveredOrFocusedColor.alpha > 0f)

        assertNotEquals(light, dark)
        assertEquals(DefaultIndication(darkTheme = true), dark)
        assertEquals(DefaultIndication(darkTheme = false), light)
    }

    private fun contrastRatio(first: Color, second: Color): Double {
        val l1 = relativeLuminance(first)
        val l2 = relativeLuminance(second)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    private fun relativeLuminance(color: Color): Double {
        fun linearize(channel: Float): Double {
            val c = channel.toDouble()
            return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * linearize(color.red) +
            0.7152 * linearize(color.green) +
            0.0722 * linearize(color.blue)
    }
}
