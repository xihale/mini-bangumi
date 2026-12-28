package top.xihale.bangumi.mini.shared.ui.component.turnstile

import kotlin.test.Test
import kotlin.test.assertEquals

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
}
