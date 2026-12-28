package top.xihale.bangumi.mini.features.web.internal

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.ktor.http.Cookie
import top.xihale.bangumi.mini.features.web.business.WebLoadError
import top.xihale.bangumi.mini.features.web.business.extractUrlHost

/**
 * 原生 WebView 组件，支持进度回调、标题回调、错误回调、URL 拦截与返回键处理。
 */
@Composable
expect fun NativeWebView(
    url: String,
    cookies: List<Cookie>,
    reloadKey: Int,
    modifier: Modifier = Modifier,
    onTitleChange: (String) -> Unit,
    onProgressChange: (Float) -> Unit,
    onUrlChange: (String) -> Unit = {},
    onPageStarted: (String) -> Unit = {},
    onLoadError: (WebLoadError) -> Unit = {},
    onInterceptHttpUrl: (String) -> Boolean,
    onHandleProtocol: (String) -> Unit,
    onPageFinished: (String) -> Unit,
)

/**
 * 读取指定 URL 在系统 WebView 中保存的 Cookie 列表。
 */
expect fun getNativeWebViewCookies(url: String): List<Cookie>

/**
 * 判断 SSL 证书错误是否属于当前主文档请求，避免子资源证书错误覆盖已可读页面。
 */
internal fun shouldReportSslError(
    errorUrl: String?,
    mainFrameUrl: String?,
    mainFrameHasStarted: Boolean,
): Boolean {
    if (!mainFrameHasStarted) return true
    val normalizedErrorUrl = errorUrl?.trim().orEmpty()
    val normalizedMainUrl = mainFrameUrl?.trim().orEmpty()
    if (normalizedErrorUrl.isBlank() || normalizedMainUrl.isBlank()) return true
    val errorHost = extractUrlHost(normalizedErrorUrl)
    val mainHost = extractUrlHost(normalizedMainUrl)
    return if (errorHost != null && mainHost != null) {
        errorHost.equals(mainHost, ignoreCase = true)
    } else {
        normalizedErrorUrl.equals(normalizedMainUrl, ignoreCase = true)
    }
}
