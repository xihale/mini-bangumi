package top.xihale.bangumi.mini.shared.ui.component.layout

import androidx.compose.animation.core.exponentialDecay
import androidx.compose.runtime.MonotonicFrameClock
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class BgmCollapsingScaffoldStateTest {

    private class TestFrameClock(
        private val scheduler: TestCoroutineScheduler,
        private val frameDurationMs: Long = 16L,
    ) : MonotonicFrameClock {
        override suspend fun <R> withFrameNanos(onFrame: (frameTimeNanos: Long) -> R): R {
            delay(frameDurationMs)
            return onFrame(scheduler.currentTime * 1_000_000L)
        }
    }

    private fun testDecaySpec() = exponentialDecay<Float>()

    @Test
    fun upwardPreFlingUsesDynamicOffsetLimitAndReturnsUnusedVelocity() = runTest {
        val state = BgmCollapsingScaffoldState(initialOffset = 0f, initialOffsetLimit = 0)
        // Simulate post-layout measurement updating offsetLimit from 0 to -300.
        state.offsetLimit = -300

        val frameClock = TestFrameClock(testScheduler)
        val initialVelocity = -4000f
        val consumedVelocity = withContext(frameClock) {
            state.consumePreFling(initialVelocity, testDecaySpec())
        }

        assertEquals(-300f, state.currentOffset)
        assertTrue(state.isCollapsed)
        // Upward velocity is negative; header should consume part of it and leave negative remainder for child.
        assertTrue(consumedVelocity < 0f, "Expected negative consumed velocity, got $consumedVelocity")
        assertTrue(
            consumedVelocity > initialVelocity,
            "Expected unused velocity to remain for child scrollable: consumed=$consumedVelocity, initial=$initialVelocity",
        )
    }

    @Test
    fun downwardPostFlingUsesDynamicOffsetLimitAndExpandsHeader() = runTest {
        val state = BgmCollapsingScaffoldState(initialOffset = 0f, initialOffsetLimit = 0)
        state.offsetLimit = -300
        state.currentOffset = -300f

        val frameClock = TestFrameClock(testScheduler)
        val initialVelocity = 4000f
        val consumedVelocity = withContext(frameClock) {
            state.consumePostFling(initialVelocity, testDecaySpec())
        }

        assertEquals(0f, state.currentOffset)
        assertTrue(state.isExpanded)
        assertTrue(consumedVelocity > 0f, "Expected positive consumed velocity, got $consumedVelocity")
        assertTrue(
            consumedVelocity < initialVelocity,
            "Expected remaining velocity after hitting 0f bound: consumed=$consumedVelocity, initial=$initialVelocity",
        )
    }

    @Test
    fun slowDecayFlingStopsMidHeaderAndConsumesAllVelocity() = runTest {
        val state = BgmCollapsingScaffoldState(initialOffset = 0f, initialOffsetLimit = -1000)
        val frameClock = TestFrameClock(testScheduler)
        val initialVelocity = -300f

        val remainingVelocity = withContext(frameClock) {
            state.performDecayFling(initialVelocity, testDecaySpec())
        }

        assertEquals(0f, remainingVelocity)
        assertTrue(state.currentOffset < 0f && state.currentOffset > -1000f)
    }

    @Test
    fun performDecayFlingRethrowsExternalCancellationAndPreservesOffset() = runTest {
        val state = BgmCollapsingScaffoldState(initialOffset = 0f, initialOffsetLimit = -1000)
        val frameClock = TestFrameClock(testScheduler)
        var caughtExternalCancellation = false

        val flingJob = launch(frameClock) {
            try {
                state.performDecayFling(-2500f, testDecaySpec())
            } catch (e: CancellationException) {
                caughtExternalCancellation = true
                throw e
            }
        }

        advanceTimeBy(80L)
        runCurrent()
        val offsetMidFling = state.currentOffset
        assertTrue(
            offsetMidFling < 0f && offsetMidFling > -1000f,
            "Expected header mid-fling, got $offsetMidFling",
        )

        flingJob.cancel()
        advanceUntilIdle()

        assertTrue(caughtExternalCancellation, "External cancellation must propagate out of performDecayFling")
        assertEquals(offsetMidFling, state.currentOffset)
    }

    @Test
    fun cancellingCollapseMidFlightPreservesCurrentOffsetWithoutSnapping() = runTest {
        val state = BgmCollapsingScaffoldState(initialOffset = 0f, initialOffsetLimit = -400)
        val frameClock = TestFrameClock(testScheduler)

        val collapseJob = launch(frameClock) {
            state.collapse()
        }

        advanceTimeBy(80L)
        runCurrent()
        val interruptedOffset = state.currentOffset
        assertTrue(
            interruptedOffset < 0f && interruptedOffset > -400f,
            "Expected mid-flight offset during collapse, got $interruptedOffset",
        )

        collapseJob.cancel()
        advanceUntilIdle()

        assertEquals(interruptedOffset, state.currentOffset)
        assertFalse(state.isCollapsed)
    }

    @Test
    fun cancellingExpandMidFlightPreservesCurrentOffsetWithoutSnapping() = runTest {
        val state = BgmCollapsingScaffoldState(initialOffset = -400f, initialOffsetLimit = -400)
        val frameClock = TestFrameClock(testScheduler)

        val expandJob = launch(frameClock) {
            state.expand()
        }

        advanceTimeBy(80L)
        runCurrent()
        val interruptedOffset = state.currentOffset
        assertTrue(
            interruptedOffset < 0f && interruptedOffset > -400f,
            "Expected mid-flight offset during expand, got $interruptedOffset",
        )

        expandJob.cancel()
        advanceUntilIdle()

        assertEquals(interruptedOffset, state.currentOffset)
        assertFalse(state.isExpanded)
    }

    @Test
    fun overlappingAnimationsAreMutuallyExclusiveViaMutatorMutex() = runTest {
        val state = BgmCollapsingScaffoldState(initialOffset = 0f, initialOffsetLimit = -400)
        val frameClock = TestFrameClock(testScheduler)
        var collapseWasCancelled = false

        val collapseJob = launch(frameClock) {
            try {
                state.collapse()
            } catch (e: CancellationException) {
                collapseWasCancelled = true
                throw e
            }
        }

        advanceTimeBy(80L)
        runCurrent()
        assertTrue(state.currentOffset < 0f && state.currentOffset > -400f)

        val expandJob = launch(frameClock) {
            state.expand()
        }

        advanceUntilIdle()

        assertTrue(collapseWasCancelled, "Prior collapse animation must be cancelled by subsequent expand")
        assertTrue(collapseJob.isCompleted)
        assertTrue(expandJob.isCompleted)
        assertEquals(0f, state.currentOffset)
        assertTrue(state.isExpanded)
    }

    @Test
    fun expandSnapCancelsActiveAnimationAndResetsToZero() = runTest {
        val state = BgmCollapsingScaffoldState(initialOffset = 0f, initialOffsetLimit = -400)
        val frameClock = TestFrameClock(testScheduler)
        var collapseCancelled = false

        val collapseJob = launch(frameClock) {
            try {
                state.collapse()
            } catch (e: CancellationException) {
                collapseCancelled = true
                throw e
            }
        }

        advanceTimeBy(80L)
        runCurrent()
        assertTrue(state.currentOffset < 0f)

        state.expandSnap()
        advanceUntilIdle()

        assertTrue(collapseCancelled, "expandSnap must cancel active animation")
        assertTrue(collapseJob.isCompleted)
        assertEquals(0f, state.currentOffset)
    }

    @Test
    fun dragStartAndScrollInputsCancelActiveFlingImmediately() = runTest {
        val state = BgmCollapsingScaffoldState(initialOffset = 0f, initialOffsetLimit = -1000)
        val frameClock = TestFrameClock(testScheduler)
        var flingCancelled = false

        val flingJob = launch(frameClock) {
            try {
                state.performDecayFling(-2500f, testDecaySpec())
            } catch (e: CancellationException) {
                flingCancelled = true
                throw e
            }
        }

        advanceTimeBy(64L)
        runCurrent()
        val offsetBeforeGrab = state.currentOffset
        assertTrue(offsetBeforeGrab < 0f && offsetBeforeGrab > -1000f)

        state.onDragStarted()
        val consumedDrag = state.dispatchDragDelta(20f)
        advanceUntilIdle()

        assertTrue(flingCancelled, "onDragStarted must cancel active decay fling")
        assertTrue(flingJob.isCompleted)
        assertEquals(20f, consumedDrag)
        assertEquals((offsetBeforeGrab + 20f).coerceIn(-1000f, 0f), state.currentOffset)
    }

    @Test
    fun nestedScrollCancelsActiveCollapseAnimation() = runTest {
        val state = BgmCollapsingScaffoldState(initialOffset = 0f, initialOffsetLimit = -400)
        val frameClock = TestFrameClock(testScheduler)
        var collapseCancelled = false

        val collapseJob = launch(frameClock) {
            try {
                state.collapse()
            } catch (e: CancellationException) {
                collapseCancelled = true
                throw e
            }
        }

        advanceTimeBy(80L)
        runCurrent()
        val offsetBeforeScroll = state.currentOffset
        assertTrue(offsetBeforeScroll < 0f && offsetBeforeScroll > -400f)

        val consumed = state.consumePostScroll(30f)
        advanceUntilIdle()

        assertTrue(collapseCancelled, "Nested scroll must cancel active collapse animation")
        assertTrue(collapseJob.isCompleted)
        assertEquals(30f, consumed)
        assertEquals((offsetBeforeScroll + 30f).coerceAtMost(0f), state.currentOffset)
    }

    @Test
    fun saverRoundTripsOffsetAndOffsetLimit() {
        val original = BgmCollapsingScaffoldState(initialOffset = -125.5f, initialOffsetLimit = -320)
        @Suppress("UNCHECKED_CAST")
        val saver = BgmCollapsingScaffoldState.Saver as Saver<BgmCollapsingScaffoldState, Any>
        val saverScope = SaverScope { true }
        val saved = with(saver) { saverScope.save(original) }
        val restored = saver.restore(saved!!)

        assertEquals(original.currentOffset, restored?.currentOffset)
        assertEquals(original.offsetLimit, restored?.offsetLimit)
    }

    @Test
    fun performDecayFlingIsNoOpWhenOffsetLimitIsZero() = runTest {
        val state = BgmCollapsingScaffoldState(initialOffset = 0f, initialOffsetLimit = 0)
        val frameClock = TestFrameClock(testScheduler)

        val remaining = withContext(frameClock) {
            state.performDecayFling(-1500f, testDecaySpec())
        }

        assertEquals(-1500f, remaining)
        assertEquals(0f, state.currentOffset)
    }
}
