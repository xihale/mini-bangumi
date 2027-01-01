package top.xihale.bangumi.mini.features.settings.main

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * [AboutSheetDismissController] 单次退场防重入与动画完成后回调测试。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AboutSheetDismissControllerTest {

    @Test
    fun dismissThenHidesSheetBeforeCallbackAndIgnoresReentrantTaps() = runTest {
        val hideGate = CompletableDeferred<Unit>()
        var hideCalls = 0
        var forkRepoCalls = 0
        var upstreamRepoCalls = 0
        var dismissCalls = 0
        val sheetScope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
        try {
            val controller = AboutSheetDismissController(
                scope = sheetScope,
                isVisible = { true },
                hideSheet = {
                    hideCalls += 1
                    hideGate.await()
                },
            )

            controller.dismissThen { forkRepoCalls += 1 }
            runCurrent()

            assertTrue(controller.isDismissing)
            assertEquals(1, hideCalls)
            assertEquals(0, forkRepoCalls)

            // 退场动画进行中连点任意按钮均应被拦截，避免重复 hide 或多次打开浏览器
            controller.dismissThen { forkRepoCalls += 1 }
            controller.dismissThen { upstreamRepoCalls += 1 }
            controller.dismissThen { dismissCalls += 1 }
            runCurrent()

            assertEquals(1, hideCalls)
            assertEquals(0, forkRepoCalls)
            assertEquals(0, upstreamRepoCalls)
            assertEquals(0, dismissCalls)

            hideGate.complete(Unit)
            advanceUntilIdle()

            assertFalse(controller.isDismissing)
            assertEquals(1, hideCalls)
            assertEquals(1, forkRepoCalls)
            assertEquals(0, upstreamRepoCalls)
            assertEquals(0, dismissCalls)
        } finally {
            sheetScope.cancel()
        }
    }

    @Test
    fun dismissThenSkipsHideWhenSheetNotVisibleAndInvokesCallbackOnce() = runTest {
        var hideCalls = 0
        var dismissCalls = 0
        val sheetScope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
        try {
            val controller = AboutSheetDismissController(
                scope = sheetScope,
                isVisible = { false },
                hideSheet = { hideCalls += 1 },
            )

            controller.dismissThen { dismissCalls += 1 }
            advanceUntilIdle()

            assertFalse(controller.isDismissing)
            assertEquals(0, hideCalls)
            assertEquals(1, dismissCalls)
        } finally {
            sheetScope.cancel()
        }
    }

    @Test
    fun dismissThenSuppressesCallbackWhenScopeCancelledDuringHide() = runTest {
        val hideGate = CompletableDeferred<Unit>()
        var hideCalls = 0
        var actionCalls = 0
        val sheetScope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
        try {
            val controller = AboutSheetDismissController(
                scope = sheetScope,
                isVisible = { true },
                hideSheet = {
                    hideCalls += 1
                    hideGate.await()
                },
            )

            controller.dismissThen { actionCalls += 1 }
            runCurrent()
            assertEquals(1, hideCalls)
            assertEquals(0, actionCalls)

            sheetScope.cancel()
            advanceUntilIdle()

            assertFalse(controller.isDismissing)
            assertEquals(0, actionCalls)
        } finally {
            sheetScope.cancel()
        }
    }
}
