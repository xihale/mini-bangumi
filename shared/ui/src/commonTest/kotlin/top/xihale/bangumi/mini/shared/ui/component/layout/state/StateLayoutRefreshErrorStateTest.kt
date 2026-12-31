package top.xihale.bangumi.mini.shared.ui.component.layout.state

import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.core.utils.UiError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class StateLayoutRefreshErrorStateTest {

    @Test
    fun resolveStateLayoutBucketPreservesContentOnlyForPullRefreshAfterContentRendered() {
        val error = PageStatus.Error(uiError = UiError.Text("network error"))

        // Cold start loading shows full-screen loading.
        assertEquals(
            StateLayoutBucket.LOADING,
            resolveStateLayoutBucket(
                status = PageStatus.Loading,
                isPullRefreshing = false,
                enablePullRefresh = true,
                hasShownContent = false,
            ),
        )

        // Cold start failure with no rendered content still shows full-screen error layout.
        assertEquals(
            StateLayoutBucket.ERROR,
            resolveStateLayoutBucket(
                status = error,
                isPullRefreshing = false,
                enablePullRefresh = true,
                hasShownContent = false,
            ),
        )

        // Pull-to-refresh failure after content has rendered keeps content visible.
        assertEquals(
            StateLayoutBucket.CONTENT,
            resolveStateLayoutBucket(
                status = error,
                isPullRefreshing = false,
                enablePullRefresh = true,
                hasShownContent = true,
            ),
        )

        // Screens without pull-to-refresh preserve existing full-screen error behavior.
        assertEquals(
            StateLayoutBucket.ERROR,
            resolveStateLayoutBucket(
                status = error,
                isPullRefreshing = false,
                enablePullRefresh = false,
                hasShownContent = true,
            ),
        )
    }

    @Test
    fun resolveVisibleStateRefreshErrorHidesBannerWithoutContentAndTracksDismissalPerInstance() {
        val firstError = PageStatus.Error(uiError = UiError.Text("first failure"))
        val secondError = PageStatus.Error(uiError = UiError.Text("second failure"))

        assertNull(
            resolveVisibleStateRefreshError(
                status = firstError,
                hasContent = false,
                dismissedError = null,
            ),
        )

        assertSame(
            firstError,
            resolveVisibleStateRefreshError(
                status = firstError,
                hasContent = true,
                dismissedError = null,
            ),
        )

        // Dismissing hides only the dismissed error instance.
        assertNull(
            resolveVisibleStateRefreshError(
                status = firstError,
                hasContent = true,
                dismissedError = firstError,
            ),
        )

        // A new failure instance displays the banner again.
        assertSame(
            secondError,
            resolveVisibleStateRefreshError(
                status = secondError,
                hasContent = true,
                dismissedError = firstError,
            ),
        )
    }

    @Test
    fun resolveDismissedStateRefreshErrorResetsWhenLeavingErrorStatus() {
        val error = PageStatus.Error(uiError = UiError.Text("offline"))

        assertSame(
            error,
            resolveDismissedStateRefreshError(
                status = error,
                dismissedError = error,
            ),
        )

        assertNull(
            resolveDismissedStateRefreshError(
                status = PageStatus.Idle,
                dismissedError = error,
            ),
        )

        assertNull(
            resolveDismissedStateRefreshError(
                status = PageStatus.Loading,
                dismissedError = error,
            ),
        )
    }

    @Test
    fun resolveDisplayedRefreshErrorRetainsLastNonNullPayloadDuringExit() {
        val firstError = PageStatus.Error(uiError = UiError.Text("first failure"))
        val secondError = PageStatus.Error(uiError = UiError.Text("second failure"))

        // Initial null state stays null.
        assertNull(
            resolveDisplayedRefreshError<PageStatus.Error>(
                visibleError = null,
                previousDisplayedError = null,
            ),
        )

        // Active error becomes the displayed payload.
        assertSame(
            firstError,
            resolveDisplayedRefreshError(
                visibleError = firstError,
                previousDisplayedError = null,
            ),
        )

        // Dismissing keeps the previous error payload so exit collapse does not blank out.
        assertSame(
            firstError,
            resolveDisplayedRefreshError(
                visibleError = null,
                previousDisplayedError = firstError,
            ),
        )

        // A newer error replaces the retained payload.
        assertSame(
            secondError,
            resolveDisplayedRefreshError(
                visibleError = secondError,
                previousDisplayedError = firstError,
            ),
        )
    }
}
