package top.xihale.bangumi.mini.shared.core.exception

import top.xihale.bangumi.mini.shared.core.utils.UiError

/**
 * 携带强类型 [UiError] 的业务提示异常。
 *
 * 用于在 MVI 或领域层将明确的本地化字符串资源或可读提示通过异常通道传递给
 * [top.xihale.bangumi.mini.shared.core.utils.toUiError]，避免直接抛出通用异常导致文案被吞掉。
 *
 * @param uiError 面向用户展示的强类型错误信息。
 * @param cause 可选的底层异常原因。
 */
class UiMessageException(
    val uiError: UiError,
    cause: Throwable? = null,
) : Exception(
    when (uiError) {
        is UiError.Text -> uiError.message
        is UiError.Resource -> null
    },
    cause,
)
