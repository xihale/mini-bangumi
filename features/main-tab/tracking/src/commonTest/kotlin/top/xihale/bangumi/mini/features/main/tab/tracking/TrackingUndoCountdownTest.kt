package top.xihale.bangumi.mini.features.main.tab.tracking

import kotlin.test.Test
import kotlin.test.assertEquals

class TrackingUndoCountdownTest {

    @Test
    fun countdownRemainingFractionDrainsLinearlyAndClampsBounds() {
        assertEquals(1f, resolveUndoCountdownRemainingFraction(elapsedMillis = 0L, durationMillis = 4000L), 1e-6f)
        assertEquals(1f, resolveUndoCountdownRemainingFraction(elapsedMillis = -50L, durationMillis = 4000L), 1e-6f)
        assertEquals(0.75f, resolveUndoCountdownRemainingFraction(elapsedMillis = 1000L, durationMillis = 4000L), 1e-6f)
        assertEquals(0.5f, resolveUndoCountdownRemainingFraction(elapsedMillis = 2000L, durationMillis = 4000L), 1e-6f)
        assertEquals(0f, resolveUndoCountdownRemainingFraction(elapsedMillis = 4000L, durationMillis = 4000L), 1e-6f)
        assertEquals(0f, resolveUndoCountdownRemainingFraction(elapsedMillis = 6000L, durationMillis = 4000L), 1e-6f)
    }

    @Test
    fun countdownRemainingFractionReturnsZeroForNonPositiveDuration() {
        assertEquals(0f, resolveUndoCountdownRemainingFraction(elapsedMillis = 0L, durationMillis = 0L), 1e-6f)
        assertEquals(0f, resolveUndoCountdownRemainingFraction(elapsedMillis = 100L, durationMillis = -1000L), 1e-6f)
    }
}
