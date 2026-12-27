package top.xihale.bangumi.mini.features.web.internal

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.ktor.http.Cookie

/**
 * 原生 WebView 组件，支持进度回调、标题回调、URL 拦截与返回键处理。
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
    onLoadError: (String?) -> Unit = {},
    onInterceptHttpUrl: (String) -> Boolean,
    onHandleProtocol: (String) -> Unit,
    onPageFinished: (String) -> Unit,
)

/**
 * 读取指定 URL 在系统 WebView 中保存的 Cookie 列表。
 */
expect fun getNativeWebViewCookies(url: String): List<Cookie>
