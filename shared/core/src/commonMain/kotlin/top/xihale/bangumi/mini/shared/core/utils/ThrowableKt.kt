package top.xihale.bangumi.mini.shared.core.utils

import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.RedirectResponseException
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.ServerResponseException
import kotlinx.coroutines.CancellationException
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.error_dns_timeout
import top.xihale.bangumi.mini.core_resource.resources.error_invalid_parameter
import top.xihale.bangumi.mini.core_resource.resources.error_network_timeout
import top.xihale.bangumi.mini.core_resource.resources.error_request_cancelled
import top.xihale.bangumi.mini.core_resource.resources.error_request_failed
import top.xihale.bangumi.mini.core_resource.resources.error_request_redirect
import top.xihale.bangumi.mini.core_resource.resources.error_server
import top.xihale.bangumi.mini.core_resource.resources.error_unknown
import top.xihale.bangumi.mini.shared.core.exception.ApiException
import top.xihale.bangumi.mini.shared.core.exception.ApiHttpException
import top.xihale.bangumi.mini.shared.core.exception.DnsTimeoutException

private const val DEFAULT_API_ERROR_MESSAGE = "Api Error"
private val RAW_HTTP_STATUS_REGEX = Regex("^HTTP\\s+\\d{3}$", RegexOption.IGNORE_CASE)

/**
 * 将任意异常映射为面向用户展示的 [UiError]，并在调试模式下通过 [debugLog] 记录完整异常堆栈。
 *
 * @param fallback 无法匹配到具体异常类型时的兜底错误展示对象。
 */
fun Throwable?.toUiError(
    fallback: UiError = UiError.Resource(Res.string.error_unknown),
): UiError {
    if (this != null) debugLog { this@toUiError }
    return mapToUiError(fallback)
}

private fun Throwable?.mapToUiError(
    fallback: UiError,
): UiError = when (this) {
    is DnsTimeoutException -> UiError.Resource(Res.string.error_dns_timeout)
    is RedirectResponseException -> UiError.Resource(Res.string.error_request_redirect)
    is ClientRequestException -> UiError.Resource(Res.string.error_request_failed)
    is ServerResponseException -> UiError.Resource(Res.string.error_server)
    is ResponseException -> UiError.Resource(Res.string.error_request_failed)
    is ConnectTimeoutException -> UiError.Resource(Res.string.error_network_timeout)
    is SocketTimeoutException -> UiError.Resource(Res.string.error_network_timeout)
    is CancellationException -> UiError.Resource(Res.string.error_request_cancelled)
    is NullPointerException -> UiError.Resource(Res.string.error_unknown)
    is IllegalArgumentException -> UiError.Resource(Res.string.error_invalid_parameter)
    is ApiHttpException -> mapApiHttpException(fallback)
    is ApiException -> mapApiException(fallback)
    else -> fallback
}

private fun ApiHttpException.mapApiHttpException(
    fallback: UiError,
): UiError {
    val readable = errorMsg.toReadableServerMessage()
    if (readable != null) {
        return UiError.Text(readable)
    }
    return when (code) {
        in 500..599 -> UiError.Resource(Res.string.error_server)
        in 400..499 -> UiError.Resource(Res.string.error_request_failed)
        else -> fallback
    }
}

private fun ApiException.mapApiException(
    fallback: UiError,
): UiError {
    val readable = message.toReadableServerMessage()
    if (readable != null) {
        return UiError.Text(readable)
    }
    val underlying = cause
    if (underlying != null && underlying !== this) {
        return underlying.mapToUiError(UiError.Resource(Res.string.error_request_failed))
    }
    return UiError.Resource(Res.string.error_request_failed)
}

private fun String?.toReadableServerMessage(): String? {
    val trimmed = this?.trim().orEmpty()
    if (trimmed.isEmpty()) return null
    if (trimmed.equals(DEFAULT_API_ERROR_MESSAGE, ignoreCase = true)) return null
    if (RAW_HTTP_STATUS_REGEX.matches(trimmed)) return null
    return trimmed
}

/**
 * 在调试模式下输出异常堆栈。
 */
fun Throwable?.printTrace() {
    if (this != null) {
        debugLog { this@printTrace }
    }
}
