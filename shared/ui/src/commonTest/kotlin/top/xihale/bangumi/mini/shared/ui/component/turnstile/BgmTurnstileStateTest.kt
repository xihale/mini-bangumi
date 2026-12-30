package top.xihale.bangumi.mini.shared.ui.component.turnstile

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class BgmTurnstileStateTest {

    @Test
    fun pageFinishedTransitionsLoadingToReady() {
        assertEquals(
            TurnstileLoadState.Ready,
            reduceTurnstilePageFinished(TurnstileLoadState.Loading),
        )
    }

    @Test
    fun pageFinishedDoesNotOverwriteErrorState() {
        val error = TurnstileLoadState.Error("ERR_INTERNET_DISCONNECTED")
        assertEquals(
            error,
            reduceTurnstilePageFinished(error),
        )
    }

    @Test
    fun errorOverridesLoadingAndReadyStates() {
        assertEquals(
            TurnstileLoadState.Error("HTTP 503"),
            reduceTurnstileError("HTTP 503"),
        )
        assertEquals(
            TurnstileLoadState.Error(null),
            reduceTurnstileError(null),
        )
    }

    @Test
    fun timeoutOnlyTransitionsLoadingToError() {
        assertEquals(
            TurnstileLoadState.Error(),
            reduceTurnstileTimeout(TurnstileLoadState.Loading),
        )
        assertEquals(
            TurnstileLoadState.Ready,
            reduceTurnstileTimeout(TurnstileLoadState.Ready),
        )
        val existingError = TurnstileLoadState.Error("SSL error")
        assertEquals(
            existingError,
            reduceTurnstileTimeout(existingError),
        )
    }

    @Test
    fun tokenReceivedTransitionsLoadingToReadyOnlyWhenNonBlank() {
        assertEquals(
            TurnstileLoadState.Ready,
            reduceTurnstileTokenReceived(TurnstileLoadState.Loading, "valid-token"),
        )
        assertEquals(
            TurnstileLoadState.Loading,
            reduceTurnstileTokenReceived(TurnstileLoadState.Loading, ""),
        )
        assertEquals(
            TurnstileLoadState.Loading,
            reduceTurnstileTokenReceived(TurnstileLoadState.Loading, "   "),
        )
    }

    @Test
    fun timeoutConstantIsFifteenSeconds() {
        assertEquals(15_000L, TURNSTILE_LOAD_TIMEOUT_MILLIS)
    }

    @Test
    fun webViewCompositionIsGatedUntilProxyIsReady() {
        assertFalse(shouldComposeTurnstileWebView(TurnstileLoadState.Loading, isProxyReady = false))
        assertFalse(shouldComposeTurnstileWebView(TurnstileLoadState.Ready, isProxyReady = false))
        assertFalse(shouldComposeTurnstileWebView(TurnstileLoadState.Error("err"), isProxyReady = false))

        assertTrue(shouldComposeTurnstileWebView(TurnstileLoadState.Loading, isProxyReady = true))
        assertTrue(shouldComposeTurnstileWebView(TurnstileLoadState.Ready, isProxyReady = true))
        assertFalse(shouldComposeTurnstileWebView(TurnstileLoadState.Error("err"), isProxyReady = true))
    }

    @Test
    fun proxySessionDelaysReadyGateUntilStartCompletesAndClosesOnCancel() = runTest {
        val startGate = CompletableDeferred<Int>()
        val closeDispatcher = StandardTestDispatcher(testScheduler)
        var proxyReady = false
        var closeCount = 0

        val job = launch {
            runTurnstileProxySession(
                startProxy = { startGate.await() },
                closeProxy = { closeCount += 1 },
                onProxyReady = { proxyReady = true },
                onError = {},
                closeDispatcher = closeDispatcher,
            )
        }

        advanceUntilIdle()
        assertFalse(proxyReady, "WebView gate must stay closed while startAsync() is pending")
        assertEquals(0, closeCount)

        startGate.complete(18080)
        advanceUntilIdle()
        assertTrue(proxyReady, "WebView gate should open after startAsync() completes")
        assertEquals(0, closeCount)
        assertTrue(job.isActive, "Proxy session should stay alive until composition leaves")

        job.cancel()
        advanceUntilIdle()
        assertEquals(1, closeCount, "Proxy must be closed on cancellation")
    }

    @Test
    fun proxySessionReleasesWebViewGateWhenStartFails() = runTest {
        val closeDispatcher = StandardTestDispatcher(testScheduler)
        var proxyReady = false
        var closeCount = 0
        val errors = mutableListOf<Throwable>()

        val job = launch {
            runTurnstileProxySession(
                startProxy = { error("PROXY_OVERRIDE unsupported") },
                closeProxy = { closeCount += 1 },
                onProxyReady = { proxyReady = true },
                onError = { errors.add(it) },
                closeDispatcher = closeDispatcher,
            )
        }

        advanceUntilIdle()
        assertEquals(1, errors.size)
        assertTrue(proxyReady, "WebView gate must be released on proxy startup failure for direct loading")

        job.cancel()
        advanceUntilIdle()
        assertEquals(1, closeCount)
    }

    @Test
    fun proxySessionCancellingDuringStartKeepsGateClosedAndClosesProxy() = runTest {
        val startGate = CompletableDeferred<Int>()
        val closeDispatcher = StandardTestDispatcher(testScheduler)
        var proxyReady = false
        var closeCount = 0

        val job = launch {
            runTurnstileProxySession(
                startProxy = { startGate.await() },
                closeProxy = { closeCount += 1 },
                onProxyReady = { proxyReady = true },
                onError = {},
                closeDispatcher = closeDispatcher,
            )
        }

        advanceUntilIdle()
        assertFalse(proxyReady)

        job.cancel()
        advanceUntilIdle()
        assertFalse(proxyReady, "Cancelled startup must not open WebView gate")
        assertEquals(1, closeCount, "Cancelled startup must still close proxy via NonCancellable")
    }
}
