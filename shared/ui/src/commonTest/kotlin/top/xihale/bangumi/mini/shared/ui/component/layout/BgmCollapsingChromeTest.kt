package top.xihale.bangumi.mini.shared.ui.component.layout

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BgmCollapsingChromeTest {

    @Test
    fun imageBackdropFadeAlphaIsLinearAndClamped() {
        val style = BgmCollapsingTopAppBarDefaults.ImageBackdrop
        assertEquals(0f, style.scrimFadeStart)
        assertEquals(0f, style.titleFadeStart)
        assertEquals(0.5f, style.iconColorThreshold)
        assertEquals(0.75f, style.actionIconAlpha)

        assertEquals(0f, calculateFadeAlpha(-0.2f, style.scrimFadeStart))
        assertEquals(0f, calculateFadeAlpha(0f, style.scrimFadeStart))
        assertEquals(0.5f, calculateFadeAlpha(0.5f, style.scrimFadeStart))
        assertEquals(1f, calculateFadeAlpha(1f, style.scrimFadeStart))
        assertEquals(1f, calculateFadeAlpha(1.5f, style.scrimFadeStart))
    }

    @Test
    fun surfaceBackdropFadeAlphaRespectsDelayedThresholds() {
        val style = BgmCollapsingTopAppBarDefaults.SurfaceBackdrop
        assertEquals(0.35f, style.scrimFadeStart)
        assertEquals(0.65f, style.titleFadeStart)
        assertEquals(0.8f, style.actionIconAlpha)

        // Scrim stays hidden until 0.35f, then ramps linearly to 1f.
        assertEquals(0f, calculateFadeAlpha(0f, style.scrimFadeStart))
        assertEquals(0f, calculateFadeAlpha(0.35f, style.scrimFadeStart))
        assertAlmostEquals(0.5f, calculateFadeAlpha(0.675f, style.scrimFadeStart))
        assertEquals(1f, calculateFadeAlpha(1f, style.scrimFadeStart))

        // Title stays hidden until 0.65f, then ramps linearly to 1f.
        assertEquals(0f, calculateFadeAlpha(0.65f, style.titleFadeStart))
        assertAlmostEquals(0.5f, calculateFadeAlpha(0.825f, style.titleFadeStart))
        assertEquals(1f, calculateFadeAlpha(1f, style.titleFadeStart))
    }

    @Test
    fun statusBarLightIconsFollowHeaderWhenExpandedAndThemeWhenCollapsed() {
        assertTrue(
            resolveCollapsingStatusBarLightIcons(
                isHeaderCollapsed = false,
                appDarkTheme = false,
                headerContentColor = Color.White,
            )
        )
        assertFalse(
            resolveCollapsingStatusBarLightIcons(
                isHeaderCollapsed = false,
                appDarkTheme = true,
                headerContentColor = Color.Black,
            )
        )
        assertFalse(
            resolveCollapsingStatusBarLightIcons(
                isHeaderCollapsed = true,
                appDarkTheme = false,
                headerContentColor = Color.White,
            )
        )
        assertTrue(
            resolveCollapsingStatusBarLightIcons(
                isHeaderCollapsed = true,
                appDarkTheme = true,
                headerContentColor = Color.Black,
            )
        )
    }

    @Test
    fun topAppBarIconColorInterpolatesSmoothlyAcrossProgressOrFallsBackToOnSurface() {
        val onSurface = Color(0xFF112233)
        assertEquals(
            Color.White,
            resolveCollapsingTopAppBarIconColor(
                progress = 0f,
                onSurfaceColor = onSurface,
                headerContentColor = Color.White,
            )
        )
        assertEquals(
            Color.White,
            resolveCollapsingTopAppBarIconColor(
                progress = -0.25f,
                onSurfaceColor = onSurface,
                headerContentColor = Color.White,
            )
        )
        assertEquals(
            lerp(Color.White, onSurface, 0.5f),
            resolveCollapsingTopAppBarIconColor(
                progress = 0.5f,
                onSurfaceColor = onSurface,
                headerContentColor = Color.White,
            )
        )
        assertEquals(
            onSurface,
            resolveCollapsingTopAppBarIconColor(
                progress = 1f,
                onSurfaceColor = onSurface,
                headerContentColor = Color.White,
            )
        )
        assertEquals(
            onSurface,
            resolveCollapsingTopAppBarIconColor(
                progress = 1.5f,
                onSurfaceColor = onSurface,
                headerContentColor = Color.White,
            )
        )
        assertEquals(
            onSurface,
            resolveCollapsingTopAppBarIconColor(
                progress = 0f,
                onSurfaceColor = onSurface,
                headerContentColor = null,
            )
        )
    }

    @Test
    fun blurredHeaderAdaptiveScrimStopsMatchSubjectAndMonoPresets() {
        val surfaceColor = Color(0xFFFAFAFA)
        assertFalse(hasBlurredHeaderImage(null))
        assertFalse(hasBlurredHeaderImage(""))
        assertFalse(hasBlurredHeaderImage("   "))
        assertTrue(hasBlurredHeaderImage("https://example.com/cover.jpg"))

        assertEquals(
            Color.Black,
            resolveAdaptiveScrimTargetColor(
                hasImage = true,
                headerContentColor = Color.White,
                surfaceColor = surfaceColor,
            )
        )
        assertEquals(
            Color.White,
            resolveAdaptiveScrimTargetColor(
                hasImage = true,
                headerContentColor = Color.Black,
                surfaceColor = surfaceColor,
            )
        )
        assertEquals(
            surfaceColor,
            resolveAdaptiveScrimTargetColor(
                hasImage = false,
                headerContentColor = Color.White,
                surfaceColor = surfaceColor,
            )
        )

        val subjectStops = buildAdaptiveScrimColorStops(
            stops = listOf(0f to 0.28f, 0.6f to 0.44f, 1f to 0.56f),
            scrimColor = Color.Black,
            hasImage = true,
        )
        assertEquals(3, subjectStops.size)
        assertEquals(0f, subjectStops[0].first)
        assertEquals(Color.Black.copy(alpha = 0.28f), subjectStops[0].second)
        assertEquals(0.6f, subjectStops[1].first)
        assertEquals(Color.Black.copy(alpha = 0.44f), subjectStops[1].second)
        assertEquals(1f, subjectStops[2].first)
        assertEquals(Color.Black.copy(alpha = 0.56f), subjectStops[2].second)

        val emptyImageStops = buildAdaptiveScrimColorStops(
            stops = listOf(0f to 0.24f, 1f to 0.44f),
            scrimColor = surfaceColor,
            hasImage = false,
        )
        assertEquals(2, emptyImageStops.size)
        assertEquals(0f, emptyImageStops[0].second.alpha)
        assertEquals(0f, emptyImageStops[1].second.alpha)
    }

    private fun assertAlmostEquals(expected: Float, actual: Float, tolerance: Float = 1e-5f) {
        assertTrue(
            abs(expected - actual) <= tolerance,
            "Expected $expected ± $tolerance but was $actual",
        )
    }
}
