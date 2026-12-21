package top.xihale.bangumi.mini.features.web.internal

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import io.ktor.http.Cookie

@SuppressLint("SetJavaScriptEnabled")
@Composable
actual fun NativeWebView(
    url: String,
    cookies: List<Cookie>,
    reloadKey: Int,
    modifier: Modifier,
    onTitleChange: (String) -> Unit,
    onProgressChange: (Float) -> Unit,
    onInterceptHttpUrl: (String) -> Boolean,
    onHandleProtocol: (String) -> Unit,
    onPageFinished: (String) -> Unit,
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var canGoBack by remember { mutableStateOf(false) }

    BackHandler(enabled = canGoBack) {
        webViewRef?.goBack()
    }

    LaunchedEffect(reloadKey, url) {
        if (reloadKey > 0) {
            webViewRef?.loadUrl(url)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                (parent as? ViewGroup)?.removeView(this)
                stopLoading()
                webViewClient = WebViewClient()
                webChromeClient = null
                destroy()
            }
            webViewRef = null
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            val cookieManager = CookieManager.getInstance()
            cookieManager.setAcceptCookie(true)
            cookies.forEach { cookie ->
                val header = buildString {
                    append("${cookie.name}=${cookie.value}")
                    cookie.domain?.takeIf { it.isNotBlank() }?.let { append("; Domain=$it") }
                    cookie.path?.takeIf { it.isNotBlank() }?.let { append("; Path=$it") }
                    if (cookie.secure) append("; Secure")
                    if (cookie.httpOnly) append("; HttpOnly")
                    cookie.maxAge?.let { append("; Max-Age=$it") }
                }
                cookieManager.setCookie(url, header)
            }
            cookieManager.flush()

            WebView(context).apply {
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    loadWithOverviewMode = true
                    useWideViewPort = true
                    builtInZoomControls = true
                    displayZoomControls = false
                    setSupportZoom(true)
                }

                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?,
                    ): Boolean {
                        val targetUrl = request?.url?.toString().orEmpty()
                        if (targetUrl.isBlank()) return false
                        return if (targetUrl.startsWith("http", ignoreCase = true)) {
                            onInterceptHttpUrl(targetUrl)
                        } else {
                            view?.stopLoading()
                            onHandleProtocol(targetUrl)
                            true
                        }
                    }

                    override fun onPageFinished(view: WebView?, finishedUrl: String?) {
                        super.onPageFinished(view, finishedUrl)
                        canGoBack = view?.canGoBack() == true
                        finishedUrl?.let(onPageFinished)
                    }

                    override fun doUpdateVisitedHistory(
                        view: WebView?,
                        historyUrl: String?,
                        isReload: Boolean,
                    ) {
                        super.doUpdateVisitedHistory(view, historyUrl, isReload)
                        canGoBack = view?.canGoBack() == true
                    }
                }

                webChromeClient = object : WebChromeClient() {
                    override fun onReceivedTitle(view: WebView?, title: String?) {
                        super.onReceivedTitle(view, title)
                        title?.takeIf { it.isNotBlank() }?.let(onTitleChange)
                    }

                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                        super.onProgressChanged(view, newProgress)
                        onProgressChange(newProgress / 100f)
                    }
                }

                loadUrl(url)
                webViewRef = this
            }
        }
    )
}

actual fun getNativeWebViewCookies(url: String): List<Cookie> {
    val raw = CookieManager.getInstance().getCookie(url).orEmpty()
    if (raw.isBlank()) return emptyList()
    return raw.split(";")
        .mapNotNull { part ->
            val trimmed = part.trim()
            val eqIndex = trimmed.indexOf('=')
            if (eqIndex <= 0) return@mapNotNull null
            val name = trimmed.substring(0, eqIndex).trim()
            val value = trimmed.substring(eqIndex + 1).trim()
            Cookie(name = name, value = value)
        }
}
