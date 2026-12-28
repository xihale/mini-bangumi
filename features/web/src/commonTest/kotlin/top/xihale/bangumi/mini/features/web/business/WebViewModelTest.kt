package top.xihale.bangumi.mini.features.web.business

import io.ktor.http.Cookie
import io.ktor.http.Url
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import top.xihale.bangumi.mini.features.web.internal.shouldReportSslError
import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.data.api.client.cookie.BaseCookiesStorage
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WebViewModelTest {

    private class FakeCookiesStorage(
        private var failuresRemaining: Int = 0,
    ) : BaseCookiesStorage() {
        var getCalls: Int = 0
            private set

        override suspend fun get(requestUrl: Url): List<Cookie> {
            getCalls++
            if (failuresRemaining > 0) {
                failuresRemaining--
                throw IllegalStateException("cookie db unavailable")
            }
            return super.get(requestUrl)
        }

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

    @Test
    fun onRefreshRetriesCookieStorageWhenInErrorState() = runBlocking {
        val storage = FakeCookiesStorage(failuresRemaining = 1)
        val viewModel = WebViewModel(
            args = Screen.Web("https://bgm.tv/rakuen/topiclist"),
            cookieStorage = storage,
        )
        try {
            val errorState = withTimeout(5_000) {
                viewModel.container.stateFlow.first { it.status is PageStatus.Error }
            }
            assertIs<PageStatus.Error>(errorState.status)
            assertEquals(1, storage.getCalls)

            viewModel.onEvent(WebEvent.Action.OnRefresh(loading = true))

            val recoveredState = withTimeout(5_000) {
                viewModel.container.stateFlow.first { it.status == PageStatus.Idle }
            }
            assertEquals(PageStatus.Idle, recoveredState.status)
            assertEquals(2, storage.getCalls)
        } finally {
            viewModel.container.cancel()
        }
    }

    @Test
    fun onRefreshClearsLoadErrorAndEmitsReloadWhenPageIsActive() = runBlocking {
        val viewModel = WebViewModel(
            args = Screen.Web("https://bgm.tv/rakuen/topiclist"),
            cookieStorage = FakeCookiesStorage(),
        )
        try {
            withTimeout(5_000) {
                viewModel.container.stateFlow.first { it.status == PageStatus.Idle }
            }

            val httpError = WebLoadError.Http(statusCode = 502, reasonPhrase = "Bad Gateway")
            viewModel.onEvent(WebEvent.Action.OnLoadError(httpError))
            withTimeout(5_000) {
                viewModel.container.stateFlow.first { it.data.loadError == httpError }
            }

            val sideEffectDeferred = async {
                withTimeout(5_000) {
                    viewModel.container.sideEffectFlow.first()
                }
            }

            viewModel.onEvent(WebEvent.Action.OnRefresh(loading = true))

            assertEquals<UiSideEffect<WebSideEffect>>(
                UiSideEffect.Wrapped(WebSideEffect.OnReload),
                sideEffectDeferred.await(),
            )
            val clearedState = withTimeout(5_000) {
                viewModel.container.stateFlow.first { it.data.loadError == null }
            }
            assertNull(clearedState.data.loadError)
        } finally {
            viewModel.container.cancel()
        }
    }

    @Test
    fun onReloadClearsSslErrorAndEmitsReload() = runBlocking {
        val viewModel = WebViewModel(
            args = Screen.Web("https://bgm.tv/rakuen/topiclist"),
            cookieStorage = FakeCookiesStorage(),
        )
        try {
            val sslError = WebLoadError.Ssl(primaryError = 3)
            viewModel.onEvent(WebEvent.Action.OnLoadError(sslError))
            withTimeout(5_000) {
                viewModel.container.stateFlow.first { it.data.loadError == sslError }
            }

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
            val cleared = withTimeout(5_000) {
                viewModel.container.stateFlow.first { it.data.loadError == null }
            }
            assertNull(cleared.data.loadError)
        } finally {
            viewModel.container.cancel()
        }
    }

    @Test
    fun onPageStartedClearsNetworkErrorAndResetsTitleOnNavigation() = runBlocking {
        val viewModel = WebViewModel(
            args = Screen.Web("https://bgm.tv/rakuen/topiclist"),
            cookieStorage = FakeCookiesStorage(),
        )
        try {
            viewModel.onEvent(WebEvent.Action.OnTitleChange("Old Title"))
            viewModel.onEvent(WebEvent.Action.OnLoadError(WebLoadError.Network("ERR_NAME_NOT_RESOLVED")))
            withTimeout(5_000) {
                viewModel.container.stateFlow.first {
                    it.data.title == "Old Title" && it.data.loadError is WebLoadError.Network
                }
            }

            viewModel.onEvent(WebEvent.Action.OnPageStarted("https://chii.in/ep/123"))
            val updated = withTimeout(5_000) {
                viewModel.container.stateFlow.first {
                    it.data.url == "https://chii.in/ep/123" && it.data.loadError == null
                }
            }
            assertNull(updated.data.loadError)
            assertNull(updated.data.title)
            assertEquals("chii.in", updated.data.displayTitleOrHost())
        } finally {
            viewModel.container.cancel()
        }
    }

    @Test
    fun blankTitleFallsBackToUrlHost() = runBlocking {
        val viewModel = WebViewModel(
            args = Screen.Web("https://bgm.tv/group/topic/404"),
            cookieStorage = FakeCookiesStorage(),
        )
        try {
            assertEquals("bgm.tv", viewModel.container.stateFlow.value.data.displayTitleOrHost())

            viewModel.onEvent(WebEvent.Action.OnTitleChange("Bangumi Topic"))
            val withTitle = withTimeout(5_000) {
                viewModel.container.stateFlow.first { it.data.title == "Bangumi Topic" }
            }
            assertEquals("Bangumi Topic", withTitle.data.displayTitleOrHost())

            viewModel.onEvent(WebEvent.Action.OnTitleChange("   "))
            val clearedTitle = withTimeout(5_000) {
                viewModel.container.stateFlow.first { it.data.title == null }
            }
            assertEquals("bgm.tv", clearedTitle.data.displayTitleOrHost())
            assertNull(WebState(url = "about:blank").displayTitleOrHost())
            assertNull(WebState(url = "chrome-error://chromewebdata/").displayTitleOrHost())
        } finally {
            viewModel.container.cancel()
        }
    }

    @Test
    fun shouldReportSslErrorFiltersMainFrameVsSubresource() {
        assertTrue(
            shouldReportSslError(
                errorUrl = "https://expired.badssl.com/",
                mainFrameUrl = "https://bgm.tv/rakuen",
                mainFrameHasStarted = false,
            )
        )
        assertTrue(
            shouldReportSslError(
                errorUrl = "https://bgm.tv/group/topic/1",
                mainFrameUrl = "https://bgm.tv/group/topic/1",
                mainFrameHasStarted = true,
            )
        )
        assertFalse(
            shouldReportSslError(
                errorUrl = "https://cdn.third-party.invalid/ad.png",
                mainFrameUrl = "https://bgm.tv/group/topic/1",
                mainFrameHasStarted = true,
            )
        )
    }
}
