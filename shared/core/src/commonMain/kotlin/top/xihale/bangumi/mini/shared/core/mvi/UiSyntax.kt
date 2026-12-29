package top.xihale.bangumi.mini.shared.core.mvi

import androidx.annotation.CheckResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect.Loading
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect.RequireLogin
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect.Toast
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect.Wrapped
import top.xihale.bangumi.mini.shared.core.utils.toUiError
import org.orbitmvi.orbit.syntax.IntentContext
import org.orbitmvi.orbit.syntax.Syntax

/** Updates business data without changing the current page status. */
suspend inline fun <T : Any, SIDE_EFFECT : Any> Syntax<UiState<T>, UiSideEffect<SIDE_EFFECT>>.reduceData(
    forceRefresh: Boolean = false,
    crossinline reducer: IntentContext<T>.() -> T,
) = reduce {
    state.copy(
        data = IntentContext(state.data).reducer(),
        revision = if (forceRefresh) state.revision + 1 else state.revision,
    )
}

/**
 * Updates only the page-level status.
 */
suspend inline fun <T : Any, SIDE_EFFECT : Any> Syntax<UiState<T>, UiSideEffect<SIDE_EFFECT>>.reduceStatus(
    crossinline reducer: IntentContext<PageStatus>.() -> PageStatus,
) = reduce {
    state.copy(status = IntentContext(state.status).reducer())
}

suspend inline fun <T : Any, SIDE_EFFECT : Any> Syntax<UiState<T>, UiSideEffect<SIDE_EFFECT>>.reduceError(
    crossinline reducer: IntentContext<UiState<T>>.() -> Throwable,
) = reduce {
    val throwable = IntentContext(state).reducer()
    state.copy(
        status = PageStatus.Error(
            uiError = throwable.toUiError(),
            throwable = throwable,
        ),
        revision = state.revision + 1,
    )
}

suspend inline fun <T : Any, SIDE_EFFECT : Any> Syntax<UiState<T>, UiSideEffect<SIDE_EFFECT>>.postToast(
    crossinline block: suspend IntentContext<T>.() -> String,
) = postSideEffect(Toast(block(IntentContext(state.data))))

suspend inline fun <T : Any, SIDE_EFFECT : Any> Syntax<UiState<T>, UiSideEffect<SIDE_EFFECT>>.postLoading(
    crossinline block: suspend IntentContext<T>.() -> Boolean,
) = postSideEffect(Loading(block(IntentContext(state.data))))

suspend inline fun <T : Any, SIDE_EFFECT : Any> Syntax<UiState<T>, UiSideEffect<SIDE_EFFECT>>.postEffect(
    crossinline block: suspend IntentContext<T>.() -> SIDE_EFFECT,
) = postSideEffect(Wrapped(block(IntentContext(state.data))))

/**
 * 发送需要登录的公共副作用，引导未登录用户前往登录页。
 */
suspend fun <T : Any, SIDE_EFFECT : Any> Syntax<UiState<T>, UiSideEffect<SIDE_EFFECT>>.postRequireLogin() =
    postSideEffect(RequireLogin())

/**
 * Runs an action with the app-wide loading side effect.
 *
 * When [showError] is `true` (default), this helper owns posting the error toast on failure.
 * Callers must not chain another `.onFailure { postToast(...) }` unless [showError] is set to `false`.
 *
 * @param showError 是否在失败时由本方法统一弹出错误提示，默认为 `true`。
 * @param enable 是否展示全局加载弹窗。
 * @param autoDismiss 成功时是否自动关闭全局加载弹窗。
 * @param block 实际执行的挂起业务操作。
 */
@CheckResult
suspend inline fun <T : Any, SIDE_EFFECT : Any, R> Syntax<UiState<T>, UiSideEffect<SIDE_EFFECT>>.withActionLoading(
    showError: Boolean = true,
    enable: Boolean = true,
    autoDismiss: Boolean = true,
    crossinline block: suspend IntentContext<T>.() -> Result<R>,
): Result<R> {
    if (enable) postLoading { true }

    return block(IntentContext(state.data))
        .onFailure {
            if (enable) postLoading { false }
            if (showError) postToast { it.toUiError().resolve() }
        }
        .onSuccess {
            if (enable && autoDismiss) postLoading { false }
        }
}

@Composable
fun <T : Any> rememberInterceptEvent(
    onUiEvent: (T) -> Unit,
    interceptor: (T) -> Boolean,
): (T) -> Unit {
    val currentOnUiEvent = rememberUpdatedState(onUiEvent)
    val currentInterceptor = rememberUpdatedState(interceptor)

    return remember {
        { event -> if (!currentInterceptor.value(event)) currentOnUiEvent.value(event) }
    }
}
