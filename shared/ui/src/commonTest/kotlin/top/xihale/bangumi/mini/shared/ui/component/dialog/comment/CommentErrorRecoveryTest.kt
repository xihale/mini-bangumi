package top.xihale.bangumi.mini.shared.ui.component.dialog.comment

import androidx.compose.ui.text.input.TextFieldValue
import top.xihale.bangumi.mini.shared.core.types.TopicType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CommentErrorRecoveryTest {

    @Test
    fun commentStateDefaultsToNoErrorAndZeroRefreshKey() {
        val state = CommentState()
        assertNull(state.errorMessage)
        assertEquals(0L, state.turnstileRefreshKey)
        assertEquals("", state.turnstile)
    }

    @Test
    fun nextTurnstileRefreshKeyStrictlyIncreasesEvenWithinSameMillisecond() {
        val current = 1_700_000_000_000L
        val sameMs = nextTurnstileRefreshKey(currentKey = current, nowMillis = current)
        assertEquals(current + 1L, sameMs)

        val earlierMs = nextTurnstileRefreshKey(currentKey = current, nowMillis = current - 500L)
        assertEquals(current + 1L, earlierMs)

        val laterMs = nextTurnstileRefreshKey(currentKey = current, nowMillis = current + 250L)
        assertEquals(current + 250L, laterMs)
    }

    @Test
    fun failureStateUpdatePreservesDraftAndAnchorWhileClearingToken() {
        val anchor = CommentDialogAnchor(CommentTarget.Topic(TopicType.TYPE_SUBJECT, 42L))
        val draft = TextFieldValue("保留这段草稿内容")
        val initial = CommentState(
            anchor = anchor,
            comment = draft,
            sending = true,
            turnstile = "consumed-token",
            turnstileRefreshKey = 10L,
        )

        val failed = initial.copy(
            sending = false,
            errorMessage = "网络异常，请检查连接",
            turnstile = "",
            turnstileRefreshKey = nextTurnstileRefreshKey(initial.turnstileRefreshKey, nowMillis = 10L),
        )

        assertEquals(anchor, failed.anchor)
        assertEquals(draft, failed.comment)
        assertEquals(false, failed.sending)
        assertEquals("网络异常，请检查连接", failed.errorMessage)
        assertEquals("", failed.turnstile)
        assertTrue(failed.turnstileRefreshKey > initial.turnstileRefreshKey)
    }
}
