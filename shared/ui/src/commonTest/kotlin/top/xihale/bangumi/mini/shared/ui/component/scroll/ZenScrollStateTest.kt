package top.xihale.bangumi.mini.shared.ui.component.scroll

import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class ZenScrollStateTest {

    @Test
    fun statusBarSolidScrimAlphaClampsAndScalesBoundaryFractions() {
        assertEquals(0f, zenStatusBarSolidScrimAlpha(-0.2f), 1e-6f)
        assertEquals(0f, zenStatusBarSolidScrimAlpha(0f), 1e-6f)
        assertEquals(0.48f, zenStatusBarSolidScrimAlpha(0.5f), 1e-6f)
        assertEquals(0.96f, zenStatusBarSolidScrimAlpha(1f), 1e-6f)
        assertEquals(0.96f, zenStatusBarSolidScrimAlpha(1.2f), 1e-6f)
    }

    @Test
    fun statusBarFadeScrimAlphaClampsAndScalesBoundaryFractions() {
        assertEquals(0f, zenStatusBarFadeScrimAlpha(-0.2f), 1e-6f)
        assertEquals(0f, zenStatusBarFadeScrimAlpha(0f), 1e-6f)
        assertEquals(0.425f, zenStatusBarFadeScrimAlpha(0.5f), 1e-6f)
        assertEquals(0.85f, zenStatusBarFadeScrimAlpha(1f), 1e-6f)
        assertEquals(0.85f, zenStatusBarFadeScrimAlpha(1.2f), 1e-6f)
    }

    @Test
    fun collapsibleFabTranslationYClampsAndScalesBoundaryFractions() {
        val travelPx = 96f
        assertEquals(0f, zenCollapsibleFabTranslationY(-0.2f, travelPx), 1e-6f)
        assertEquals(0f, zenCollapsibleFabTranslationY(0f, travelPx), 1e-6f)
        assertEquals(48f, zenCollapsibleFabTranslationY(0.5f, travelPx), 1e-6f)
        assertEquals(96f, zenCollapsibleFabTranslationY(1f, travelPx), 1e-6f)
        assertEquals(96f, zenCollapsibleFabTranslationY(1.2f, travelPx), 1e-6f)
    }

    @Test
    fun collapsibleFabAlphaClampsAndAppliesContentMultiplier() {
        assertEquals(1f, zenCollapsibleFabAlpha(-0.2f), 1e-6f)
        assertEquals(1f, zenCollapsibleFabAlpha(0f), 1e-6f)
        assertEquals(0.425f, zenCollapsibleFabAlpha(0.5f), 1e-6f)
        assertEquals(0f, zenCollapsibleFabAlpha(1f), 1e-6f)
        assertEquals(0f, zenCollapsibleFabAlpha(1.2f), 1e-6f)
    }

    @Test
    fun collapsibleFabModifierReturnsOriginalModifierWhenChromeStateIsNull() {
        val base = Modifier
        assertSame(base, base.zenCollapsibleFab(chromeState = null))
    }

    @Test
    fun fabBottomClearanceMatchesStandard76DpClearance() {
        assertEquals(76.dp, ZenFabBottomClearance)
    }
}
