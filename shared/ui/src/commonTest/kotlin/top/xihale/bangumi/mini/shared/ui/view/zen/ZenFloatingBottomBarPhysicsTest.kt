package top.xihale.bangumi.mini.shared.ui.view.zen

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

class ZenFloatingBottomBarPhysicsTest {

    @Test
    fun velocityProjectionSelectsAdjacentTabBeforeMidpointOnFlick() {
        // Rightward flick from tab 0 released before midpoint (0.2f < 0.5f)
        assertEquals(
            1,
            resolveZenLensReleaseTargetIndex(
                dragFraction = 0.2f,
                velocityFractionPerSec = ZenLensFlickVelocityThreshold,
                itemCount = 4,
            ),
        )
        // Leftward flick from tab 2 released before midpoint (1.8f > 1.5f)
        assertEquals(
            1,
            resolveZenLensReleaseTargetIndex(
                dragFraction = 1.8f,
                velocityFractionPerSec = -ZenLensFlickVelocityThreshold,
                itemCount = 4,
            ),
        )
    }

    @Test
    fun velocityProjectionSupportsMultiTabFastFlickAndClampsBounds() {
        assertEquals(
            3,
            resolveZenLensReleaseTargetIndex(
                dragFraction = 0.4f,
                velocityFractionPerSec = 20f,
                itemCount = 4,
            ),
        )
        assertEquals(
            0,
            resolveZenLensReleaseTargetIndex(
                dragFraction = 2.6f,
                velocityFractionPerSec = -25f,
                itemCount = 4,
            ),
        )
        assertEquals(
            0,
            resolveZenLensReleaseTargetIndex(
                dragFraction = 0f,
                velocityFractionPerSec = -5f,
                itemCount = 4,
            ),
        )
        assertEquals(
            3,
            resolveZenLensReleaseTargetIndex(
                dragFraction = 3f,
                velocityFractionPerSec = 5f,
                itemCount = 4,
            ),
        )
    }

    @Test
    fun slowReleaseBelowVelocityThresholdObeysMidpoint() {
        assertEquals(
            0,
            resolveZenLensReleaseTargetIndex(
                dragFraction = 0.45f,
                velocityFractionPerSec = ZenLensFlickVelocityThreshold * 0.5f,
                itemCount = 4,
            ),
        )
        assertEquals(
            1,
            resolveZenLensReleaseTargetIndex(
                dragFraction = 0.55f,
                velocityFractionPerSec = -ZenLensFlickVelocityThreshold * 0.5f,
                itemCount = 4,
            ),
        )
    }

    @Test
    fun smoothDragPickupAvoidsTeleportOnUnselectedTabAndConvergesToPointer() {
        val tabWidthPx = 100f
        // Lens rests on tab 0, user starts dragging on tab 2.
        val atDragStart = resolveZenLensDragPickupFraction(
            startLensPosition = 0f,
            startPointerFraction = 2f,
            pointerFraction = 2f,
            accumulatedDragPx = 0f,
            tabWidthPx = tabWidthPx,
            itemCount = 4,
        )
        assertEquals(0f, atDragStart, 1e-5f)

        val midPickup = resolveZenLensDragPickupFraction(
            startLensPosition = 0f,
            startPointerFraction = 2f,
            pointerFraction = 2.15f,
            accumulatedDragPx = 25f,
            tabWidthPx = tabWidthPx,
            itemCount = 4,
        )
        assertTrue(midPickup > 0f && midPickup < 2.15f, "Expected smooth blend between 0f and 2.15f, got $midPickup")

        val caughtUp = resolveZenLensDragPickupFraction(
            startLensPosition = 0f,
            startPointerFraction = 2f,
            pointerFraction = 2.4f,
            accumulatedDragPx = 100f,
            tabWidthPx = tabWidthPx,
            itemCount = 4,
        )
        assertEquals(2.4f, caughtUp, 1e-5f)
    }

    @Test
    fun pendingTargetReconciliationPreventsBackwardKickBeforeSelectionUpdates() {
        // Before onClick updates selectedIndex from 0 -> 1, pendingTargetIndex holds target at 1.
        assertEquals(
            1,
            resolveZenLensEffectiveTargetIndex(
                selectedIndex = 0,
                pendingTargetIndex = 1,
                itemCount = 4,
            ),
        )
        // Once selectedIndex catches up and pendingTargetIndex clears, effective target remains 1.
        assertEquals(
            1,
            resolveZenLensEffectiveTargetIndex(
                selectedIndex = 1,
                pendingTargetIndex = null,
                itemCount = 4,
            ),
        )
        // Out-of-bounds indices are safely clamped.
        assertEquals(
            3,
            resolveZenLensEffectiveTargetIndex(
                selectedIndex = 0,
                pendingTargetIndex = 10,
                itemCount = 4,
            ),
        )
        assertEquals(
            0,
            resolveZenLensEffectiveTargetIndex(
                selectedIndex = -2,
                pendingTargetIndex = null,
                itemCount = 4,
            ),
        )
    }

    @Test
    fun lensPathCacheRebuildsOncePerFrameAndInvalidatesOnGeometryChange() {
        val backingPath = StringBuilder()
        val cache = ZenLensPathCache(path = backingPath) { position, itemCount, barWidthPx, barHeightPx, _, _, _, _, liftProgress ->
            clear()
            append("$position:$itemCount:$barWidthPx:$barHeightPx:$liftProgress")
        }

        // Simulate 3 draw passes (lens background, base Difference clip, active Intersect clip) in one frame.
        val first = cache.obtain(
            position = 0.5f,
            itemCount = 4,
            barWidthPx = 360f,
            barHeightPx = 64f,
            horizontalPaddingPx = 8f,
            restingVerticalInsetPx = 4f,
            overflowVerticalPx = 5f,
            activeHorizontalExpandPx = 6f,
            liftProgress = 1f,
        )
        val second = cache.obtain(
            position = 0.5f,
            itemCount = 4,
            barWidthPx = 360f,
            barHeightPx = 64f,
            horizontalPaddingPx = 8f,
            restingVerticalInsetPx = 4f,
            overflowVerticalPx = 5f,
            activeHorizontalExpandPx = 6f,
            liftProgress = 1f,
        )
        val third = cache.obtain(
            position = 0.5f,
            itemCount = 4,
            barWidthPx = 360f,
            barHeightPx = 64f,
            horizontalPaddingPx = 8f,
            restingVerticalInsetPx = 4f,
            overflowVerticalPx = 5f,
            activeHorizontalExpandPx = 6f,
            liftProgress = 1f,
        )

        assertSame(backingPath, first)
        assertSame(backingPath, second)
        assertSame(backingPath, third)
        assertEquals(1, cache.rebuildCount)

        // Position changes on the next animation frame -> rebuilds once.
        cache.obtain(
            position = 0.75f,
            itemCount = 4,
            barWidthPx = 360f,
            barHeightPx = 64f,
            horizontalPaddingPx = 8f,
            restingVerticalInsetPx = 4f,
            overflowVerticalPx = 5f,
            activeHorizontalExpandPx = 6f,
            liftProgress = 1f,
        )
        assertEquals(2, cache.rebuildCount)

        // Lift changes -> rebuilds once.
        cache.obtain(
            position = 0.75f,
            itemCount = 4,
            barWidthPx = 360f,
            barHeightPx = 64f,
            horizontalPaddingPx = 8f,
            restingVerticalInsetPx = 4f,
            overflowVerticalPx = 5f,
            activeHorizontalExpandPx = 6f,
            liftProgress = 0.5f,
        )
        assertEquals(3, cache.rebuildCount)

        // Size changes -> rebuilds once.
        cache.obtain(
            position = 0.75f,
            itemCount = 4,
            barWidthPx = 400f,
            barHeightPx = 64f,
            horizontalPaddingPx = 8f,
            restingVerticalInsetPx = 4f,
            overflowVerticalPx = 5f,
            activeHorizontalExpandPx = 6f,
            liftProgress = 0.5f,
        )
        assertEquals(4, cache.rebuildCount)
    }

    @Test
    fun liftTargetStaysZeroUnderReducedMotionAndElevatesInStandardMode() {
        assertEquals(
            0f,
            resolveZenLensLiftTarget(
                reducedMotion = true,
                isDragging = true,
                currentPosition = 0.2f,
                targetIndex = 2,
            ),
            1e-5f,
        )
        assertEquals(
            0f,
            resolveZenLensLiftTarget(
                reducedMotion = true,
                isDragging = false,
                currentPosition = 0f,
                targetIndex = 1,
            ),
            1e-5f,
        )
        assertEquals(
            1f,
            resolveZenLensLiftTarget(
                reducedMotion = false,
                isDragging = true,
                currentPosition = 0f,
                targetIndex = 0,
            ),
            1e-5f,
        )
        assertEquals(
            1f,
            resolveZenLensLiftTarget(
                reducedMotion = false,
                isDragging = false,
                currentPosition = 0f,
                targetIndex = 1,
            ),
            1e-5f,
        )
        assertEquals(
            0f,
            resolveZenLensLiftTarget(
                reducedMotion = false,
                isDragging = false,
                currentPosition = 1f,
                targetIndex = 1,
            ),
            1e-5f,
        )
    }
}
