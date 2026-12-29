package top.xihale.bangumi.mini.features.preivew.main

import coil3.compose.AsyncImagePainter
import coil3.network.HttpException
import coil3.network.NetworkResponse
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.error_dns_timeout
import top.xihale.bangumi.mini.core_resource.resources.error_network_timeout
import top.xihale.bangumi.mini.core_resource.resources.error_request_failed
import top.xihale.bangumi.mini.core_resource.resources.error_server
import top.xihale.bangumi.mini.core_resource.resources.error_unknown
import top.xihale.bangumi.mini.shared.core.exception.DnsTimeoutException
import top.xihale.bangumi.mini.shared.core.utils.UiError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * 全屏图片预览加载状态与错误映射单元测试。
 */
class PreviewImageLoadStateTest {

    @Test
    fun `maps Coil HTTP 4xx and 5xx exceptions to localized UiError resources`() {
        val notFound = HttpException(NetworkResponse(code = 404))
        val serverError = HttpException(NetworkResponse(code = 502))

        assertEquals(UiError.Resource(Res.string.error_request_failed), notFound.toPreviewImageUiError())
        assertEquals(UiError.Resource(Res.string.error_server), serverError.toPreviewImageUiError())
    }

    @Test
    fun `maps timeout and DNS exceptions to localized timeout errors`() {
        assertEquals(
            UiError.Resource(Res.string.error_network_timeout),
            ConnectTimeoutException("connect timeout").toPreviewImageUiError(),
        )
        assertEquals(
            UiError.Resource(Res.string.error_network_timeout),
            SocketTimeoutException("socket timeout").toPreviewImageUiError(),
        )
        assertEquals(
            UiError.Resource(Res.string.error_network_timeout),
            HttpRequestTimeoutException("https://lain.bgm.tv/pic.jpg", 10_000L).toPreviewImageUiError(),
        )
        assertEquals(
            UiError.Resource(Res.string.error_dns_timeout),
            DnsTimeoutException("lain.bgm.tv").toPreviewImageUiError(),
        )
    }

    @Test
    fun `unwraps single nested cause and never leaks raw exception text`() {
        val wrappedTimeout = RuntimeException(
            "Internal coil decode failure at /data/user/0/...",
            SocketTimeoutException("read timed out"),
        )
        val rawRuntime = RuntimeException("Secret stack trace detail")

        assertEquals(
            UiError.Resource(Res.string.error_network_timeout),
            wrappedTimeout.toPreviewImageUiError(),
        )
        assertEquals(
            UiError.Resource(Res.string.error_unknown),
            rawRuntime.toPreviewImageUiError(),
        )
        assertEquals(
            UiError.Resource(Res.string.error_unknown),
            (null as Throwable?).toPreviewImageUiError(),
        )
    }

    @Test
    fun `resolves AsyncImagePainter empty and loading states to Loading`() {
        assertEquals(
            PreviewImageLoadState.Loading,
            resolvePreviewImageLoadState(AsyncImagePainter.State.Empty),
        )
        assertEquals(
            PreviewImageLoadState.Loading,
            resolvePreviewImageLoadState(AsyncImagePainter.State.Loading(painter = null)),
        )
    }

    @Test
    fun `shows loading indicator on retry even when cached thumbnail key exists`() {
        assertTrue(
            shouldShowPreviewLoadingIndicator(
                loadState = PreviewImageLoadState.Loading,
                trackedCacheKey = null,
                retryAttempt = 0,
            ),
        )
        assertFalse(
            shouldShowPreviewLoadingIndicator(
                loadState = PreviewImageLoadState.Loading,
                trackedCacheKey = "https://lain.bgm.tv/thumb.jpg",
                retryAttempt = 0,
            ),
        )
        assertTrue(
            shouldShowPreviewLoadingIndicator(
                loadState = PreviewImageLoadState.Loading,
                trackedCacheKey = "https://lain.bgm.tv/thumb.jpg",
                retryAttempt = 1,
            ),
        )
        assertFalse(
            shouldShowPreviewLoadingIndicator(
                loadState = PreviewImageLoadState.Error(UiError.Resource(Res.string.error_unknown)),
                trackedCacheKey = null,
                retryAttempt = 1,
            ),
        )
        assertFalse(
            shouldShowPreviewLoadingIndicator(
                loadState = PreviewImageLoadState.Success,
                trackedCacheKey = null,
                retryAttempt = 1,
            ),
        )
    }
}
