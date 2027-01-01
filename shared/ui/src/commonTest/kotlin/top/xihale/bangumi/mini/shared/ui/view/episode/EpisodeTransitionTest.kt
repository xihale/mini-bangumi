package top.xihale.bangumi.mini.shared.ui.view.episode

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 剧集网格与单元格过渡规则的单元测试。
 */
class EpisodeTransitionTest {

    @Test
    fun shouldAnimateEpisodeGridSizeRespectsReducedMotion() {
        assertTrue(shouldAnimateEpisodeGridSize(reducedMotion = false))
        assertFalse(shouldAnimateEpisodeGridSize(reducedMotion = true))
    }

    @Test
    fun resolveEpisodeCellBorderColorPreservesHueAndTogglesAlpha() {
        val primary = Color(0xFF4C662B)
        val activeBorder = resolveEpisodeCellBorderColor(
            isNextToWatch = true,
            primaryColor = primary,
        )
        val inactiveBorder = resolveEpisodeCellBorderColor(
            isNextToWatch = false,
            primaryColor = primary,
        )

        assertEquals(primary.red, activeBorder.red)
        assertEquals(primary.green, activeBorder.green)
        assertEquals(primary.blue, activeBorder.blue)
        assertEquals(0.55f, activeBorder.alpha, 0.01f)

        assertEquals(primary.red, inactiveBorder.red)
        assertEquals(primary.green, inactiveBorder.green)
        assertEquals(primary.blue, inactiveBorder.blue)
        assertEquals(0f, inactiveBorder.alpha)
    }
}
