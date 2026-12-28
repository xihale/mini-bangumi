package top.xihale.bangumi.mini.shared.core.mvi

import androidx.compose.runtime.Immutable
import top.xihale.bangumi.mini.shared.core.utils.UiError

/**
 * Page-level loading and error status.
 */
@Immutable
sealed interface PageStatus {
    data object Idle : PageStatus

    data object Loading : PageStatus

    @Immutable
    data class Error(
        val uiError: UiError,
        val throwable: Throwable? = null,
        val message: String = "",
    ) : PageStatus
}

/**
 * Keeps page data available while its loading status changes.
 *
 * [revision] forces observers to receive successful refreshes whose data is
 * structurally equal to the previous value.
 */
@Immutable
data class UiState<T>(
    val data: T,
    val status: PageStatus = PageStatus.Idle,
    val revision: Long = 0L,
) {
    val isLoading: Boolean
        get() = status is PageStatus.Loading

    val isError: Boolean
        get() = status is PageStatus.Error

    val isIdle: Boolean
        get() = status is PageStatus.Idle

    val uiError: UiError?
        get() = (status as? PageStatus.Error)?.uiError

    val errorMessage: String?
        get() = (status as? PageStatus.Error)?.message?.ifBlank { null }
}
