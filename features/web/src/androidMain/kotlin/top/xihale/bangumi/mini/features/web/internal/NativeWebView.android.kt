package top.xihale.bangumi.mini.features.web.internal

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.http.SslError
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import io.ktor.http.Cookie
import top.xihale.bangumi.mini.features.web.business.WebLoadError

private fun String?.isNavigableWebUrl(): Boolean {
    val trimmed = this?.trim().orEmpty()
    return trimmed.isNotBlank() &&
        !trimmed.equals("about:blank", ignoreCase = true) &&
        !trimmed.startsWith("chrome-error://", ignoreCase = true)
}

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
    onLoadError: (WebLoadError) -> Unit,
    onInterceptHttpUrl: (String) -> Boolean,
    onHandleProtocol: (String) -> Unit,
    onPageFinished: (String) -> Unit,
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var canGoBack by remember { mutableStateOf(false) }
    var mainFrameHasStarted by remember { mutableStateOf(false) }
    var pendingMainFrameUrl by remember { mutableStateOf(url) }
    val surfaceColor = MaterialTheme.colorScheme.surface.toArgb()

    val currentUrl by rememberUpdatedState(url)
    val currentOnTitleChange by rememberUpdatedState(onTitleChange)
    val currentOnProgressChange by rememberUpdatedState(onProgressChange)
    val currentOnUrlChange by rememberUpdatedState(onUrlChange)
    val currentOnPageStarted by rememberUpdatedState(onPageStarted)
    val currentOnLoadError by rememberUpdatedState(onLoadError)
    val currentOnInterceptHttpUrl by rememberUpdatedState(onInterceptHttpUrl)
    val currentOnHandleProtocol by rememberUpdatedState(onHandleProtocol)
    val currentOnPageFinished by rememberUpdatedState(onPageFinished)

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = canGoBack,
        onBackCompleted = { webViewRef?.goBack() },
    )

    LaunchedEffect(reloadKey) {
        if (reloadKey > 0) {
            val view = webViewRef ?: return@LaunchedEffect
            mainFrameHasStarted = false
            val loadedUrl = view.url
            if (!loadedUrl.isNavigableWebUrl()) {
                pendingMainFrameUrl = currentUrl
                view.loadUrl(currentUrl)
            } else {
                pendingMainFrameUrl = loadedUrl.orEmpty()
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
                setBackgroundColor(surfaceColor)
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
                            val intercepted = currentOnInterceptHttpUrl(targetUrl)
                            if (!intercepted && request?.isForMainFrame == true) {
                                pendingMainFrameUrl = targetUrl
                                mainFrameHasStarted = false
                            }
                            intercepted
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
                            ?.takeIf { it.isNavigableWebUrl() }
                            ?.let { validUrl ->
                                mainFrameHasStarted = true
                                pendingMainFrameUrl = validUrl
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
                        currentOnProgressChange(1f)
                        currentOnLoadError(
                            WebLoadError.Network(
                                description = error?.description?.toString()?.takeIf { it.isNotBlank() },
                            ),
                        )
                    }

                    override fun onReceivedHttpError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        errorResponse: WebResourceResponse?,
                    ) {
                        super.onReceivedHttpError(view, request, errorResponse)
                        if (request?.isForMainFrame != true) return
                        val statusCode = errorResponse?.statusCode ?: return
                        if (statusCode < 400) return
                        currentOnProgressChange(1f)
                        currentOnLoadError(
                            WebLoadError.Http(
                                statusCode = statusCode,
                                reasonPhrase = errorResponse.reasonPhrase?.takeIf { it.isNotBlank() },
                            ),
                        )
                    }

                    override fun onReceivedSslError(
                        view: WebView?,
                        handler: SslErrorHandler?,
                        error: SslError?,
                    ) {
                        handler?.cancel()
                        val mainUrl = view?.url?.takeIf { it.isNavigableWebUrl() } ?: pendingMainFrameUrl
                        if (!shouldReportSslError(
                                errorUrl = error?.url,
                                mainFrameUrl = mainUrl,
                                mainFrameHasStarted = mainFrameHasStarted,
                            )
                        ) {
                            return
                        }
                        currentOnProgressChange(1f)
                        currentOnLoadError(
                            WebLoadError.Ssl(primaryError = error?.primaryError),
                        )
                    }

                    override fun onPageFinished(view: WebView?, finishedUrl: String?) {
                        super.onPageFinished(view, finishedUrl)
                        canGoBack = view?.canGoBack() == true
                        currentOnProgressChange(1f)
                        finishedUrl
                            ?.takeIf { it.isNavigableWebUrl() }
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
                            ?.takeIf { it.isNavigableWebUrl() }
                            ?.let(currentOnUrlChange)
                    }
                }

                webChromeClient = object : WebChromeClient() {
                    override fun onReceivedTitle(view: WebView?, title: String?) {
                        super.onReceivedTitle(view, title)
                        if (view?.url?.startsWith("chrome-error://", ignoreCase = true) == true) return
                        currentOnTitleChange(title.orEmpty())
                    }

                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                        super.onProgressChanged(view, newProgress)
                        currentOnProgressChange(newProgress / 100f)
                    }
                }

                pendingMainFrameUrl = url
                mainFrameHasStarted = false
                loadUrl(url)
                webViewRef = this
            }
        },
        update = { view ->
            view.setBackgroundColor(surfaceColor)
        },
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
