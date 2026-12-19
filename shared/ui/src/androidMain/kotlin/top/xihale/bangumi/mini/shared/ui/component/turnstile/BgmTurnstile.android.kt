package top.xihale.bangumi.mini.shared.ui.component.turnstile

import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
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
 * @param modifier 修饰符
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
actual fun TurnstileWebView(
    url: String,
    callback: String,
    onToken: (String) -> Unit,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val currentOnToken by rememberUpdatedState(onToken)
    val currentCallback by rememberUpdatedState(callback)

    val webView = remember(context, url) {
        WebView(context).apply {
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
