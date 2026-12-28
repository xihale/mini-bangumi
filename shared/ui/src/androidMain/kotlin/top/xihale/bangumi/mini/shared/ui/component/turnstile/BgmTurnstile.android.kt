package top.xihale.bangumi.mini.shared.ui.component.turnstile

import android.annotation.SuppressLint
import android.graphics.Color
import android.net.http.SslError
import android.webkit.SslErrorHandler
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import top.xihale.bangumi.mini.shared.core.utils.toUrl

/**
 * Android 平台原生 [WebView] 实现的 Turnstile 验证容器。
 *
 * @param url 验证页面地址
 * @param callback 拦截的回调前缀，如 "bangumi://"
 * @param onToken 提取到 token 时的回调
 * @param onPageFinished 主页面加载完成时的回调
 * @param onError 主页面加载失败时的回调
 * @param modifier 修饰符
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
actual fun TurnstileWebView(
    url: String,
    callback: String,
    onToken: (String) -> Unit,
    onPageFinished: () -> Unit,
    onError: (String?) -> Unit,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val currentOnToken by rememberUpdatedState(onToken)
    val currentOnPageFinished by rememberUpdatedState(onPageFinished)
    val currentOnError by rememberUpdatedState(onError)
    val currentCallback by rememberUpdatedState(callback)

    val webView = remember(context, url) {
        WebView(context).apply {
            setBackgroundColor(Color.TRANSPARENT)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?,
                ): Boolean {
                    val target = request?.url?.toString().orEmpty()
                    if (target.startsWith(currentCallback)) {
                        currentOnToken(target.toUrl().parameters["token"].orEmpty())
                        return true
                    }
                    return false
                }

                override fun onPageFinished(view: WebView?, finishedUrl: String?) {
                    super.onPageFinished(view, finishedUrl)
                    if (
                        finishedUrl.isNullOrBlank() ||
                        finishedUrl == "about:blank" ||
                        finishedUrl.startsWith("chrome-error://")
                    ) {
                        return
                    }
                    currentOnPageFinished()
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?,
                ) {
                    super.onReceivedError(view, request, error)
                    if (request?.isForMainFrame != true) return
                    val requestUrl = request.url?.toString().orEmpty()
                    if (requestUrl.startsWith(currentCallback)) return
                    currentOnError(error?.description?.toString()?.takeIf { it.isNotBlank() })
                }

                override fun onReceivedHttpError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    errorResponse: WebResourceResponse?,
                ) {
                    super.onReceivedHttpError(view, request, errorResponse)
                    if (request?.isForMainFrame != true) return
                    val requestUrl = request.url?.toString().orEmpty()
                    if (requestUrl.startsWith(currentCallback)) return
                    val statusCode = errorResponse?.statusCode ?: return
                    if (statusCode >= 400) {
                        currentOnError("HTTP $statusCode")
                    }
                }

                override fun onReceivedSslError(
                    view: WebView?,
                    handler: SslErrorHandler?,
                    error: SslError?,
                ) {
                    handler?.cancel()
                    currentOnError(error?.toString()?.takeIf { it.isNotBlank() })
                }
            }
            loadUrl(url)
        }
    }

    DisposableEffect(webView) {
        onDispose {
            webView.stopLoading()
            webView.destroy()
        }
    }

    AndroidView(
        factory = { webView },
        modifier = modifier,
    )
}
