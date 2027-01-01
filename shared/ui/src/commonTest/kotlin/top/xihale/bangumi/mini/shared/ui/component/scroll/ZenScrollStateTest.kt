package top.xihale.bangumi.mini.shared.ui.component.scroll

import androidx.compose.runtime.MonotonicFrameClock
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.runTest
import kotlin.coroutines.Continuation
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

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

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun sideEffectFlingScrollAccumulatesTowardHideAndShowThresholds() = runTest {
        val harness = createChromeHarness(testScheduler)
        val state = harness.state

        // Short user drag below ZenHideThreshold (24dp) followed by SideEffect fling crossing threshold.
        state.nestedScrollConnection.onPostScroll(
            consumed = Offset(0f, -10f),
            available = Offset.Zero,
            source = NestedScrollSource.UserInput,
        )
        harness.stepFrames(5)
        assertEquals(0f, state.collapseFraction, 1e-5f)

        state.nestedScrollConnection.onPostScroll(
            consumed = Offset(0f, -16f),
            available = Offset.Zero,
            source = NestedScrollSource.SideEffect,
        )
        harness.stepFrames(40)
        assertEquals(1f, state.collapseFraction, 1e-2f)
        assertTrue(state.isHidden)

        // Short upward SideEffect fling crossing ZenShowThreshold (12dp) restores chrome.
        state.nestedScrollConnection.onPostScroll(
            consumed = Offset(0f, 14f),
            available = Offset.Zero,
            source = NestedScrollSource.SideEffect,
        )
        harness.stepFrames(40)
        assertEquals(0f, state.collapseFraction, 1e-2f)
        assertFalse(state.isHidden)

        harness.cancel()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun horizontalSwipeAndZeroVerticalConsumptionDoNotTriggerCollapse() = runTest {
        val harness = createChromeHarness(testScheduler)
        val state = harness.state

        state.nestedScrollConnection.onPostScroll(
            consumed = Offset(x = -200f, y = 0f),
            available = Offset(x = 0f, y = -100f),
            source = NestedScrollSource.UserInput,
        )
        state.nestedScrollConnection.onPostScroll(
            consumed = Offset(x = -200f, y = 0f),
            available = Offset(x = 0f, y = -100f),
            source = NestedScrollSource.SideEffect,
        )
        harness.stepFrames(20)
        assertEquals(0f, state.collapseFraction, 1e-5f)
        assertFalse(state.isHidden)

        harness.cancel()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun midCollapseReversalRedirectsSmoothlyWithPreservedSpringMomentum() = runTest {
        val harness = createChromeHarness(testScheduler)
        val state = harness.state

        state.collapse()
        harness.stepFrames(4)
        val fractionAtReversal = state.collapseFraction
        assertTrue(
            fractionAtReversal in 0.1f..0.85f,
            "Expected partial collapse mid-flight, got $fractionAtReversal",
        )

        // Reverse direction mid-collapse.
        state.expand()
        harness.stepFrames(1)
        val fractionOneFrameAfterReversal = state.collapseFraction
        // Because positive collapse velocity is preserved by the spring, it does not snap to 0
        // and continues smoothly with momentum before curving back toward 0.
        assertTrue(
            fractionOneFrameAfterReversal >= fractionAtReversal - 0.05f,
            "Expected smooth velocity-preserving reversal near $fractionAtReversal, got $fractionOneFrameAfterReversal",
        )

        harness.stepFrames(50)
        assertEquals(0f, state.collapseFraction, 1e-2f)
        assertFalse(state.isHidden)

        harness.cancel()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun reducedMotionSnapsCollapseAndExpandImmediatelyWithoutSpringFrames() = runTest {
        val harness = createChromeHarness(
            scheduler = testScheduler,
            initialReducedMotion = true,
        )
        val state = harness.state

        state.collapse()
        assertEquals(1f, state.collapseFraction, 1e-6f)
        assertTrue(state.isHidden)

        state.expand()
        assertEquals(0f, state.collapseFraction, 1e-6f)
        assertFalse(state.isHidden)

        harness.cancel()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun enablingReducedMotionMidFlightSnapsToCurrentTargetImmediately() = runTest {
        val harness = createChromeHarness(
            scheduler = testScheduler,
            initialReducedMotion = false,
        )
        val state = harness.state

        state.collapse()
        harness.stepFrames(3)
        assertTrue(
            state.collapseFraction in 0.05f..0.95f,
            "Expected in-flight collapse before enabling reduced motion, got ${state.collapseFraction}",
        )

        state.updateMotion(
            reducedMotion = true,
            animationSpec = androidx.compose.animation.core.snap(),
        )
        assertEquals(1f, state.collapseFraction, 1e-6f)
        assertTrue(state.isHidden)

        harness.cancel()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun createChromeHarness(
        scheduler: TestCoroutineScheduler,
        initialReducedMotion: Boolean = false,
    ): ChromeTestHarness {
        val clock = SteppingFrameClock()
        val job = SupervisorJob()
        val scope = CoroutineScope(StandardTestDispatcher(scheduler) + job + clock)
        val state = ZenChromeState(
            coroutineScope = scope,
            density = Density(density = 1f, fontScale = 1f),
            initialEnabled = true,
            initialReducedMotion = initialReducedMotion,
        )
        return ChromeTestHarness(
            state = state,
            clock = clock,
            scheduler = scheduler,
            job = job,
        )
    }

    private class ChromeTestHarness(
        val state: ZenChromeState,
        private val clock: SteppingFrameClock,
        private val scheduler: TestCoroutineScheduler,
        private val job: Job,
    ) {
        fun stepFrames(count: Int, frameDurationMs: Long = 16L) {
            scheduler.runCurrent()
            repeat(count) {
                clock.advanceByNanos(frameDurationMs * 1_000_000L)
                scheduler.runCurrent()
            }
        }

        fun cancel() {
            job.cancel()
        }
    }

    private class SteppingFrameClock : MonotonicFrameClock {
        private var currentNanos: Long = 0L
        private val waiters = mutableListOf<Pair<(Long) -> Any?, Continuation<Any?>>>()

        override suspend fun <R> withFrameNanos(onFrame: (frameTimeNanos: Long) -> R): R {
            @Suppress("UNCHECKED_CAST")
            return suspendCoroutine { cont ->
                waiters.add(onFrame to (cont as Continuation<Any?>))
            }
        }

        fun advanceByNanos(deltaNanos: Long) {
            currentNanos += deltaNanos
            val snapshot = waiters.toList()
            waiters.clear()
            for ((callback, cont) in snapshot) {
                cont.resume(callback(currentNanos))
            }
        }
    }
}
