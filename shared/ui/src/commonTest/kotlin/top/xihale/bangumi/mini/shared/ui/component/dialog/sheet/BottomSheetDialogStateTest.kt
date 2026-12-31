package top.xihale.bangumi.mini.shared.ui.component.dialog.sheet

import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class BottomSheetDialogStateTest {

    private fun createSheetState(
        initialValue: SheetValue = SheetValue.Expanded,
    ): SheetState = SheetState(
        initialValue = initialValue,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        positionalThreshold = { 0f },
        velocityThreshold = { 0f },
    )

    @Test
    fun dismissHidesSheetBeforeClearingShowingAndIgnoresDuplicateCalls() = runTest {
        val hideGate = CompletableDeferred<Unit>()
        var hideCalls = 0
        val sheetScope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
        try {
            val state = BottomSheetDialogState(
                sheetState = createSheetState(SheetValue.Expanded),
                cancelable = true,
                scope = sheetScope,
                hideSheet = {
                    hideCalls += 1
                    hideGate.await()
                },
            )
            state.show()
            assertTrue(state.showing)

            state.dismiss()
            runCurrent()

            // 退场动画进行中时应保持挂载，且重复调用 dismiss 不会重启隐藏动画
            assertEquals(1, hideCalls)
            assertTrue(state.showing)

            state.dismiss()
            state.dismiss()
            runCurrent()
            assertEquals(1, hideCalls)
            assertTrue(state.showing)

            hideGate.complete(Unit)
            advanceUntilIdle()

            assertFalse(state.showing)
        } finally {
            sheetScope.cancel()
        }
    }

    @Test
    fun showCancelsInFlightDismissAndKeepsShowingTrue() = runTest {
        val hideGate = CompletableDeferred<Unit>()
        var hideStarted = false
        var hideCancelled = false
        val sheetScope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
        try {
            val state = BottomSheetDialogState(
                sheetState = createSheetState(SheetValue.Expanded),
                cancelable = true,
                scope = sheetScope,
                hideSheet = {
                    hideStarted = true
                    try {
                        hideGate.await()
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        hideCancelled = true
                        throw e
                    }
                },
            )
            state.show()
            state.dismiss()
            runCurrent()

            assertTrue(hideStarted)
            assertTrue(state.showing)

            // 退场途中重新打开，应取消旧退场任务并保持显示
            state.show()
            advanceUntilIdle()

            assertTrue(hideCancelled)
            assertTrue(state.showing)
        } finally {
            sheetScope.cancel()
        }
    }

    @Test
    fun dismissFallsBackImmediatelyWithoutScopeOrWhenAlreadyHidden() = runTest {
        val noScopeState = BottomSheetDialogState(
            sheetState = createSheetState(SheetValue.Expanded),
            cancelable = true,
        )
        noScopeState.show()
        assertTrue(noScopeState.showing)

        noScopeState.dismiss()
        assertFalse(noScopeState.showing)

        var hideCalls = 0
        val sheetScope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
        try {
            val alreadyHiddenState = BottomSheetDialogState(
                sheetState = createSheetState(SheetValue.Hidden),
                cancelable = true,
                scope = sheetScope,
                hideSheet = { hideCalls += 1 },
            )
            alreadyHiddenState.show()
            alreadyHiddenState.dismiss()

            assertFalse(alreadyHiddenState.showing)
            assertEquals(0, hideCalls)
        } finally {
            sheetScope.cancel()
        }
    }

    @Test
    fun dismissNowCancelsPendingDismissHidesAndClearsShowing() = runTest {
        val firstHideGate = CompletableDeferred<Unit>()
        val secondHideGate = CompletableDeferred<Unit>()
        var hideCalls = 0
        var firstHideCancelled = false
        val sheetScope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
        try {
            val state = BottomSheetDialogState(
                sheetState = createSheetState(SheetValue.Expanded),
                cancelable = true,
                scope = sheetScope,
                hideSheet = {
                    val call = ++hideCalls
                    if (call == 1) {
                        try {
                            firstHideGate.await()
                        } catch (e: kotlinx.coroutines.CancellationException) {
                            firstHideCancelled = true
                            throw e
                        }
                    } else {
                        secondHideGate.await()
                    }
                },
            )
            state.show()
            state.dismiss()
            runCurrent()
            assertEquals(1, hideCalls)
            assertTrue(state.showing)

            val dismissNowJob = launch { state.dismissNow() }
            runCurrent()

            assertTrue(firstHideCancelled)
            assertEquals(2, hideCalls)
            assertTrue(state.showing)

            secondHideGate.complete(Unit)
            advanceUntilIdle()
            dismissNowJob.join()

            assertFalse(state.showing)
        } finally {
            sheetScope.cancel()
        }
    }
}
