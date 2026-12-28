@file:Suppress("SpellCheckingInspection")

package top.xihale.bangumi.mini.features.web.business

import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.web_unsupported_protocol
import top.xihale.bangumi.mini.features.web.internal.getNativeWebViewCookies
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.mvi.postEffect
import top.xihale.bangumi.mini.shared.core.mvi.postToast
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.mvi.reduceError
import top.xihale.bangumi.mini.shared.core.mvi.reduceStatus
import top.xihale.bangumi.mini.shared.core.utils.debugLog
import top.xihale.bangumi.mini.shared.core.utils.toUrl
import top.xihale.bangumi.mini.shared.data.api.client.cookie.BaseCookiesStorage
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import io.ktor.http.Cookie
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.CancellationException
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
    private val cookieStorage: BaseCookiesStorage,
) : BaseViewModel<WebState, WebSideEffect, WebEvent.Action>() {

    override fun initBaseState(): UiState<WebState> = initBaseLoadingState()

    override fun createInitialState() = WebState(
        url = args.url,
    )

    override fun onEvent(event: WebEvent.Action) {
        when (event) {
            is WebEvent.Action.OnRefresh -> onRefresh(event.loading)
            is WebEvent.Action.OnReload -> onReload()
            is WebEvent.Action.OnPageStarted -> onPageStarted(event.url)
            is WebEvent.Action.OnLoadError -> onLoadError(event.error)
            is WebEvent.Action.OnHandleProtocol -> onHandleProtocol(event.url)
            is WebEvent.Action.OnTitleChange -> onTitleChange(event.title)
            is WebEvent.Action.OnUrlChange -> onUrlChange(event.url)
            is WebEvent.Action.OnSyncWebCookieToApiStorge -> onSyncWebCookieToApiStorge(event.url)
        }
    }

    override suspend fun Syntax<UiState<WebState>, UiSideEffect<WebSideEffect>>.refreshSync() {
        runCatching { cookieStorage.get(args.url.toUrl()) }
            .onFailure { reduceError { it } }
            .onSuccess {
                reduceData { state.copy(cookies = it.toPersistentList()) }
            }
    }

    private fun onRefresh(loading: Boolean) = intent {
        if (state.status is PageStatus.Error) {
            if (loading) reduceStatus { PageStatus.Loading }
            try {
                refreshSync()
                if (state.status == PageStatus.Loading) reduceStatus { PageStatus.Idle }
            } catch (throwable: CancellationException) {
                throw throwable
            } catch (throwable: Throwable) {
                reduceError { throwable }
            }
        } else {
            if (state.data.loadError != null) {
                reduceData { state.copy(loadError = null) }
            }
            postEffect { WebSideEffect.OnReload }
        }
    }

    private fun onReload() = intent {
        if (state.data.loadError != null) {
            reduceData { state.copy(loadError = null) }
        }
        postEffect { WebSideEffect.OnReload }
    }

    private fun onPageStarted(url: String) = intent {
        val trimmed = url.trim()
        val nextUrl = if (trimmed.isNotBlank()) trimmed else state.data.url
        val urlChanged = nextUrl != state.data.url
        if (state.data.loadError != null || urlChanged) {
            reduceData {
                state.copy(
                    url = nextUrl,
                    title = if (urlChanged) null else state.title,
                    loadError = null,
                )
            }
        }
    }

    private fun onLoadError(error: WebLoadError) = intent {
        reduceData { state.copy(loadError = error) }
    }

    private fun onTitleChange(title: String?) = intent {
        val normalized = title?.trim()?.takeIf { it.isNotBlank() }
        if (normalized == state.data.title) return@intent
        reduceData { state.copy(title = normalized) }
    }

    private fun onUrlChange(url: String) = intent {
        if (url.isBlank() || url == state.data.url) return@intent
        reduceData { state.copy(url = url) }
    }

    private fun onHandleProtocol(rawUrl: String) = intent {
        val url = rawUrl.toUrl()
        postToast { getString(Res.string.web_unsupported_protocol, url.protocol.name) }
    }

    private fun onSyncWebCookieToApiStorge(url: String) = intent {
        val webCookies = getNativeWebViewCookies(url)
        val hasCloudFlare = webCookies.any { it.name == "cf_clearance" }
        if (hasCloudFlare) {
            debugLog { "CloudFlare Cookie 同步" }
            val parsedUrl = url.toUrl()
            webCookies.forEach { cookie ->
                cookieStorage.addCookie(
                    parsedUrl,
                    Cookie(
                        name = cookie.name,
                        value = cookie.value,
                        path = cookie.path ?: "/",
                        domain = cookie.domain ?: parsedUrl.host,
                    )
                )
            }
        }
    }
}
