package top.xihale.bangumi.mini.features.web.business

import io.ktor.http.Cookie
import io.ktor.http.Url
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.data.api.client.cookie.BaseCookiesStorage
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlin.test.Test
import kotlin.test.assertEquals

class WebViewModelTest {

    private class FakeCookiesStorage : BaseCookiesStorage() {
        override fun normalizeCookie(requestUrl: Url, cookie: Cookie): Cookie = cookie
        override fun storedCookieJsons(): List<String?> = emptyList()
        override fun inTransaction(block: () -> Unit) = block()
        override fun deleteCookie(name: String, domain: String, path: String?) = Unit
        override fun insertCookie(name: String, domain: String, path: String?, expires: Long?, cookieJson: String) = Unit
        override fun deleteExpiredCookies(timestamp: Long) = Unit
        override fun clearCookies() = Unit
    }

    @Test
    fun onReloadActionEmitsReloadSideEffect() = runBlocking {
        val viewModel = WebViewModel(
            args = Screen.Web("https://bgm.tv/rakuen/topiclist"),
            cookieStorage = FakeCookiesStorage(),
        )
        try {
            val sideEffectDeferred = async {
                withTimeout(5_000) {
                    viewModel.container.sideEffectFlow.first()
                }
            }

            viewModel.onEvent(WebEvent.Action.OnReload)

            assertEquals<UiSideEffect<WebSideEffect>>(
                UiSideEffect.Wrapped(WebSideEffect.OnReload),
                sideEffectDeferred.await(),
            )
        } finally {
            viewModel.container.cancel()
        }
    }

    @Test
    fun onUrlChangeUpdatesStateUrlAndIgnoresBlankValues() = runBlocking {
        val initialUrl = "https://bgm.tv/rakuen/topiclist"
        val updatedUrl = "https://bgm.tv/group/boring/members"
        val viewModel = WebViewModel(
            args = Screen.Web(initialUrl),
            cookieStorage = FakeCookiesStorage(),
        )
        try {
            assertEquals(initialUrl, viewModel.container.stateFlow.value.data.url)

            viewModel.onEvent(WebEvent.Action.OnUrlChange(updatedUrl))
            withTimeout(5_000) {
                viewModel.container.stateFlow.first { it.data.url == updatedUrl }
            }
            assertEquals(updatedUrl, viewModel.container.stateFlow.value.data.url)

            viewModel.onEvent(WebEvent.Action.OnUrlChange("   "))
            // Dispatch a title change afterwards so we wait for the blank URL intent to be processed
            viewModel.onEvent(WebEvent.Action.OnTitleChange("Members"))
            withTimeout(5_000) {
                viewModel.container.stateFlow.first { it.data.title == "Members" }
            }
            assertEquals(updatedUrl, viewModel.container.stateFlow.value.data.url)
        } finally {
            viewModel.container.cancel()
        }
    }
}
