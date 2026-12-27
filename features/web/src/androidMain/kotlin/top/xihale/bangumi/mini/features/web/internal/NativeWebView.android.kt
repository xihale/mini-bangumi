package top.xihale.bangumi.mini.features.web.internal

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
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
import androidx.compose.runtime.rememberUpdatedState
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
    onUrlChange: (String) -> Unit,
    onPageStarted: (String) -> Unit,
    onLoadError: (String?) -> Unit,
    onInterceptHttpUrl: (String) -> Boolean,
    onHandleProtocol: (String) -> Unit,
    onPageFinished: (String) -> Unit,
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var canGoBack by remember { mutableStateOf(false) }

    val currentUrl by rememberUpdatedState(url)
    val currentOnTitleChange by rememberUpdatedState(onTitleChange)
    val currentOnProgressChange by rememberUpdatedState(onProgressChange)
    val currentOnUrlChange by rememberUpdatedState(onUrlChange)
    val currentOnPageStarted by rememberUpdatedState(onPageStarted)
    val currentOnLoadError by rememberUpdatedState(onLoadError)
    val currentOnInterceptHttpUrl by rememberUpdatedState(onInterceptHttpUrl)
    val currentOnHandleProtocol by rememberUpdatedState(onHandleProtocol)
    val currentOnPageFinished by rememberUpdatedState(onPageFinished)

    BackHandler(enabled = canGoBack) {
        webViewRef?.goBack()
    }

    LaunchedEffect(reloadKey) {
        if (reloadKey > 0) {
            val view = webViewRef ?: return@LaunchedEffect
            val loadedUrl = view.url
            if (loadedUrl.isNullOrBlank() || loadedUrl == "about:blank") {
                view.loadUrl(currentUrl)
            } else {
                view.reload()
            }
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
                            currentOnInterceptHttpUrl(targetUrl)
                        } else {
                            view?.stopLoading()
                            currentOnHandleProtocol(targetUrl)
                            true
                        }
                    }

                    override fun onPageStarted(
                        view: WebView?,
                        startedUrl: String?,
                        favicon: Bitmap?,
                    ) {
                        super.onPageStarted(view, startedUrl, favicon)
                        canGoBack = view?.canGoBack() == true
                        startedUrl
                            ?.takeIf { it.isNotBlank() && it != "about:blank" }
                            ?.let { validUrl ->
                                currentOnPageStarted(validUrl)
                                currentOnUrlChange(validUrl)
                            }
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: WebResourceError?,
                    ) {
                        super.onReceivedError(view, request, error)
                        if (request?.isForMainFrame != true) return
                        currentOnLoadError(error?.description?.toString()?.takeIf { it.isNotBlank() })
                    }

                    override fun onPageFinished(view: WebView?, finishedUrl: String?) {
                        super.onPageFinished(view, finishedUrl)
                        canGoBack = view?.canGoBack() == true
                        finishedUrl
                            ?.takeIf { it.isNotBlank() && it != "about:blank" }
                            ?.let { validUrl ->
                                currentOnUrlChange(validUrl)
                                currentOnPageFinished(validUrl)
                            }
                    }

                    override fun doUpdateVisitedHistory(
                        view: WebView?,
                        historyUrl: String?,
                        isReload: Boolean,
                    ) {
                        super.doUpdateVisitedHistory(view, historyUrl, isReload)
                        canGoBack = view?.canGoBack() == true
                        historyUrl
                            ?.takeIf { it.isNotBlank() && it != "about:blank" }
                            ?.let(currentOnUrlChange)
                    }
                }

                webChromeClient = object : WebChromeClient() {
                    override fun onReceivedTitle(view: WebView?, title: String?) {
                        super.onReceivedTitle(view, title)
                        title?.takeIf { it.isNotBlank() }?.let(currentOnTitleChange)
                    }

                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                        super.onProgressChanged(view, newProgress)
                        currentOnProgressChange(newProgress / 100f)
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
