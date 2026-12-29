package top.xihale.bangumi.mini.shared.core.utils

import com.fleeksoft.ksoup.Ksoup
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.RedirectResponseException
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.ServerResponseException
import io.ktor.client.request.get
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.error_cloudflare_optimize_failed
import top.xihale.bangumi.mini.core_resource.resources.error_dns_timeout
import top.xihale.bangumi.mini.core_resource.resources.error_invalid_parameter
import top.xihale.bangumi.mini.core_resource.resources.error_network_timeout
import top.xihale.bangumi.mini.core_resource.resources.error_request_cancelled
import top.xihale.bangumi.mini.core_resource.resources.error_request_failed
import top.xihale.bangumi.mini.core_resource.resources.error_request_redirect
import top.xihale.bangumi.mini.core_resource.resources.error_server
import top.xihale.bangumi.mini.core_resource.resources.error_unknown
import top.xihale.bangumi.mini.core_resource.resources.index_dialog_login_required
import top.xihale.bangumi.mini.core_resource.resources.notification_no_data
import top.xihale.bangumi.mini.core_resource.resources.publish_not_supported
import top.xihale.bangumi.mini.shared.core.exception.ApiException
import top.xihale.bangumi.mini.shared.core.exception.ApiHttpException
import top.xihale.bangumi.mini.shared.core.exception.DnsTimeoutException
import top.xihale.bangumi.mini.shared.core.exception.UiMessageException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * [Throwable.toUiError] 异常映射规则单元测试。
 */
class ThrowableToUiErrorTest {

    @Test
    fun mapsKtorResponseExceptionsToLocalizedResources() = runBlocking {
        val response302 = createMockResponse(HttpStatusCode.Found)
        val response400 = createMockResponse(HttpStatusCode.BadRequest)
        val response500 = createMockResponse(HttpStatusCode.InternalServerError)
        val response418 = createMockResponse(HttpStatusCode(418, "Teapot"))

        assertEquals(
            UiError.Resource(Res.string.error_request_redirect),
            RedirectResponseException(response302, "Moved").toUiError(),
        )
        assertEquals(
            UiError.Resource(Res.string.error_request_failed),
            ClientRequestException(response400, "Bad Request").toUiError(),
        )
        assertEquals(
            UiError.Resource(Res.string.error_server),
            ServerResponseException(response500, "Internal Server Error").toUiError(),
        )
        assertEquals(
            UiError.Resource(Res.string.error_request_failed),
            ResponseException(response418, "HTTP 418").toUiError(),
        )
    }

    @Test
    fun mapsTimeoutAndCancellationExceptionsToLocalizedResources() {
        assertEquals(
            UiError.Resource(Res.string.error_network_timeout),
            ConnectTimeoutException("connect timed out").toUiError(),
        )
        assertEquals(
            UiError.Resource(Res.string.error_network_timeout),
            SocketTimeoutException("socket timed out").toUiError(),
        )
        assertEquals(
            UiError.Resource(Res.string.error_dns_timeout),
            DnsTimeoutException("api.bgm.tv").toUiError(),
        )
        assertEquals(
            UiError.Resource(Res.string.error_request_cancelled),
            CancellationException("job cancelled").toUiError(),
        )
    }

    @Test
    fun neverLeaksRawMessagesForNullPointerIllegalArgumentOrUnknownExceptions() {
        assertEquals(
            UiError.Resource(Res.string.error_unknown),
            NullPointerException("Attempt to invoke virtual method").toUiError(),
        )
        assertEquals(
            UiError.Resource(Res.string.error_invalid_parameter),
            IllegalArgumentException("raw internal param detail").toUiError(),
        )
        assertEquals(
            UiError.Resource(Res.string.error_unknown),
            IllegalStateException("timeout").toUiError(),
        )
        assertEquals(
            UiError.Resource(Res.string.error_unknown),
            RuntimeException("secret stack detail").toUiError(),
        )
        assertEquals(
            UiError.Resource(Res.string.error_unknown),
            (null as Throwable?).toUiError(),
        )
    }

    @Test
    fun mapsPlaceholderApiAndApiHttpExceptionsToLocalizedResources() {
        assertEquals(
            UiError.Resource(Res.string.error_server),
            ApiHttpException(code = 500, errorMsg = null).toUiError(),
        )
        assertEquals(
            UiError.Resource(Res.string.error_request_failed),
            ApiHttpException(code = 400, errorMsg = null).toUiError(),
        )
        assertEquals(
            UiError.Resource(Res.string.error_request_failed),
            ApiHttpException(code = 404, errorMsg = "   ").toUiError(),
        )
        assertEquals(
            UiError.Resource(Res.string.error_server),
            ApiHttpException(code = 502, errorMsg = "HTTP 502").toUiError(),
        )
        assertEquals(
            UiError.Resource(Res.string.error_request_failed),
            ApiException().toUiError(),
        )
        assertEquals(
            UiError.Resource(Res.string.error_request_failed),
            ApiException("Api Error").toUiError(),
        )
        assertEquals(
            UiError.Resource(Res.string.error_network_timeout),
            ApiException(cause = ConnectTimeoutException("timeout")).toUiError(),
        )
    }

    @Test
    fun preservesHumanReadableServerMessagesFromApiExceptions() {
        assertEquals(
            UiError.Text("收藏失败：条目不存在"),
            ApiHttpException(code = 404, errorMsg = "  收藏失败：条目不存在  ").toUiError(),
        )
        assertEquals(
            UiError.Text("请先完成验证后再试"),
            ApiException("请先完成验证后再试").toUiError(),
        )
    }

    @Test
    fun usesCustomFallbackForUnknownExceptions() {
        val customFallback = UiError.Resource(Res.string.error_cloudflare_optimize_failed)
        assertEquals(
            customFallback,
            IllegalStateException("Failed to fetch Cloudflare candidate IPs").toUiError(fallback = customFallback),
        )
    }

    @Test
    fun mapsUiMessageExceptionDirectlyToItsTypedUiError() {
        assertEquals(
            UiError.Resource(Res.string.notification_no_data),
            UiMessageException(UiError.Resource(Res.string.notification_no_data)).toUiError(),
        )
        assertEquals(
            UiError.Resource(Res.string.index_dialog_login_required),
            UiMessageException(UiError.Resource(Res.string.index_dialog_login_required)).toUiError(),
        )
        assertEquals(
            UiError.Resource(Res.string.publish_not_supported),
            UiMessageException(UiError.Resource(Res.string.publish_not_supported)).toUiError(),
        )
        assertEquals(
            UiError.Text("自定义业务提示"),
            UiMessageException(UiError.Text("自定义业务提示")).toUiError(
                fallback = UiError.Resource(Res.string.error_cloudflare_optimize_failed),
            ),
        )
    }

    @Test
    fun rejectsEnglishHttpReasonPhrasesAndLiteralError() {
        assertEquals(
            UiError.Resource(Res.string.error_request_failed),
            ApiHttpException(code = 404, errorMsg = "Not Found").toUiError(),
        )
        assertEquals(
            UiError.Resource(Res.string.error_request_failed),
            ApiHttpException(code = 403, errorMsg = "Forbidden").toUiError(),
        )
        assertEquals(
            UiError.Resource(Res.string.error_request_failed),
            ApiHttpException(code = 400, errorMsg = "bad request").toUiError(),
        )
        assertEquals(
            UiError.Resource(Res.string.error_request_failed),
            ApiHttpException(code = 401, errorMsg = "UNAUTHORIZED").toUiError(),
        )
        assertEquals(
            UiError.Resource(Res.string.error_server),
            ApiHttpException(code = 500, errorMsg = "Internal Server Error").toUiError(),
        )
        assertEquals(
            UiError.Resource(Res.string.error_server),
            ApiHttpException(code = 502, errorMsg = "Bad Gateway").toUiError(),
        )
        assertEquals(
            UiError.Resource(Res.string.error_server),
            ApiHttpException(code = 503, errorMsg = "Service Unavailable").toUiError(),
        )
        assertEquals(
            UiError.Resource(Res.string.error_request_failed),
            ApiHttpException(code = 404, errorMsg = "Error").toUiError(),
        )
        assertEquals(
            UiError.Resource(Res.string.error_server),
            ApiHttpException(code = 500, errorMsg = "  error  ").toUiError(),
        )
        assertEquals(
            UiError.Resource(Res.string.error_request_failed),
            ApiException("Not Found").toUiError(),
        )
        assertEquals(
            UiError.Resource(Res.string.error_request_failed),
            ApiException("Error").toUiError(),
        )
    }

    @Test
    fun elementRequireNoErrorThrowsApiExceptionWithServerNotice() = runBlocking {
        val doc = Ksoup.parse("""<div id="colunmNotice"><div class="text">你已经加入该小组</div></div>""")
        val exception = assertFailsWith<ApiException> {
            doc.requireNoError()
        }
        assertEquals(
            UiError.Text("你已经加入该小组"),
            exception.toUiError(),
        )
    }

    private suspend fun createMockResponse(status: HttpStatusCode) = HttpClient(
        MockEngine {
            respond(
                content = "",
                status = status,
            )
        }
    ).use { client ->
        client.get("https://api.bgm.tv/test")
    }
}
