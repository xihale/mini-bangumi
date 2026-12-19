@file:Suppress("SpellCheckingInspection")

package com.xiaoyv.bangumi.features.web.business

import com.multiplatform.webview.cookie.WebViewCookieManager
import com.multiplatform.webview.request.WebRequest
import com.xiaoyv.bangumi.core_resource.resources.Res
import com.xiaoyv.bangumi.core_resource.resources.web_unsupported_protocol
import com.xiaoyv.bangumi.shared.core.mvi.BaseViewModel
import com.xiaoyv.bangumi.shared.core.mvi.UiSideEffect
import com.xiaoyv.bangumi.shared.core.mvi.UiState
import com.xiaoyv.bangumi.shared.core.mvi.postToast
import com.xiaoyv.bangumi.shared.core.mvi.reduceData
import com.xiaoyv.bangumi.shared.core.mvi.reduceError
import com.xiaoyv.bangumi.shared.core.utils.debugLog
import com.xiaoyv.bangumi.shared.core.utils.toUrl
import com.xiaoyv.bangumi.shared.data.api.client.cookie.ApiCookiesStorage
import com.xiaoyv.bangumi.shared.ui.component.navigation.Screen
import io.ktor.http.Cookie
import kotlinx.collections.immutable.toPersistentList
import org.jetbrains.compose.resources.getString
import org.orbitmvi.orbit.syntax.Syntax

/**
 * [WebViewModel]
 *
 * @author why
 * @since 2025/1/12
 */
class WebViewModel(
    private val args: Screen.Web,
    private val cookieStorage: ApiCookiesStorage,
) : BaseViewModel<WebState, WebSideEffect, WebEvent.Action>() {
    private val webViewCookieManager = WebViewCookieManager()

    override fun initBaseState(): UiState<WebState> = initBaseLoadingState()

    override fun createInitialState() = WebState(
        url = args.url,
    )

    override fun onEvent(event: WebEvent.Action) {
        when (event) {
            is WebEvent.Action.OnHandleProtocol -> onHandleProtocol(event.request)
            is WebEvent.Action.OnTitleChange -> onTitleChange(event.title)
            is WebEvent.Action.OnSyncWebCookieToApiStorge -> onSyncWebCookieToApiStorge(event.url)
            else -> Unit
        }
    }

    override suspend fun Syntax<UiState<WebState>, UiSideEffect<WebSideEffect>>.refreshSync() {
        runCatching { cookieStorage.get(args.url.toUrl()) }
            .onFailure { reduceError { it } }
            .onSuccess {
                reduceData { state.copy(cookies = it.toPersistentList()) }
            }
    }

    private fun onTitleChange(title: String?) = intent {
        reduceData { state.copy(title = title) }
    }

    private fun onHandleProtocol(request: WebRequest) = intent {
        val url = request.url.toUrl()
        postToast { getString(Res.string.web_unsupported_protocol, url.protocol.name) }
    }

    private fun onSyncWebCookieToApiStorge(url: String) = intent {
        val cookie = webViewCookieManager.getCookies(url).find { it.name == "cf_clearance" }
        if (cookie != null) {
            debugLog { "CloudFlare Cookie 同步" }
            webViewCookieManager.getCookies(url).forEach { cookie ->
                cookieStorage.addCookie(
                    url, Cookie(
                        name = cookie.name,
                        value = cookie.value,
                        path = cookie.path,
                        domain = cookie.domain,
                    )
                )
            }
        }
    }
}