@file:Suppress("FunctionName", "SpellCheckingInspection")

package top.xihale.bangumi.mini.shared.data.api.client

import top.xihale.bangumi.mini.shared.core.utils.debugLog
import top.xihale.bangumi.mini.shared.data.api.AuthApi
import top.xihale.bangumi.mini.shared.data.api.BgmWebApi
import top.xihale.bangumi.mini.shared.data.api.ChoreApi
import top.xihale.bangumi.mini.shared.data.api.DouBanApi
import top.xihale.bangumi.mini.shared.data.api.ImageApi
import top.xihale.bangumi.mini.shared.data.api.TraceApi
import top.xihale.bangumi.mini.shared.data.api.anilist.AniListApi
import top.xihale.bangumi.mini.shared.data.api.anilist.createAniListApi
import top.xihale.bangumi.mini.shared.data.api.app.AppApi
import top.xihale.bangumi.mini.shared.data.api.app.createAppApi
import top.xihale.bangumi.mini.shared.data.api.client.cookie.ApiCookiesStorage
import top.xihale.bangumi.mini.shared.data.api.client.cookie.EmptyCookiesStorage
import top.xihale.bangumi.mini.shared.data.api.client.plugin.BmoPlugin
import top.xihale.bangumi.mini.shared.data.api.createAuthApi
import top.xihale.bangumi.mini.shared.data.api.createBgmWebApi
import top.xihale.bangumi.mini.shared.data.api.createChoreApi
import top.xihale.bangumi.mini.shared.data.api.createDouBanApi
import top.xihale.bangumi.mini.shared.data.api.createImageApi
import top.xihale.bangumi.mini.shared.data.api.createTraceApi
import top.xihale.bangumi.mini.shared.data.api.next.BlogApi
import top.xihale.bangumi.mini.shared.data.api.next.CharacterApi
import top.xihale.bangumi.mini.shared.data.api.next.CollectionApi
import top.xihale.bangumi.mini.shared.data.api.next.EpisodeApi
import top.xihale.bangumi.mini.shared.data.api.next.GroupApi
import top.xihale.bangumi.mini.shared.data.api.next.HomeApi
import top.xihale.bangumi.mini.shared.data.api.next.IndexApi
import top.xihale.bangumi.mini.shared.data.api.next.PersonApi
import top.xihale.bangumi.mini.shared.data.api.next.RelationshipApi
import top.xihale.bangumi.mini.shared.data.api.next.SearchApi
import top.xihale.bangumi.mini.shared.data.api.next.SubjectApi
import top.xihale.bangumi.mini.shared.data.api.next.TerminalApi
import top.xihale.bangumi.mini.shared.data.api.next.TimelineApi
import top.xihale.bangumi.mini.shared.data.api.next.TopicApi
import top.xihale.bangumi.mini.shared.data.api.next.UserApi
import top.xihale.bangumi.mini.shared.data.api.next.WikiApi
import top.xihale.bangumi.mini.shared.data.api.next.createBlogApi
import top.xihale.bangumi.mini.shared.data.api.next.createCharacterApi
import top.xihale.bangumi.mini.shared.data.api.next.createCollectionApi
import top.xihale.bangumi.mini.shared.data.api.next.createEpisodeApi
import top.xihale.bangumi.mini.shared.data.api.next.createGroupApi
import top.xihale.bangumi.mini.shared.data.api.next.createHomeApi
import top.xihale.bangumi.mini.shared.data.api.next.createIndexApi
import top.xihale.bangumi.mini.shared.data.api.next.createPersonApi
import top.xihale.bangumi.mini.shared.data.api.next.createRelationshipApi
import top.xihale.bangumi.mini.shared.data.api.next.createSearchApi
import top.xihale.bangumi.mini.shared.data.api.next.createSubjectApi
import top.xihale.bangumi.mini.shared.data.api.next.createTerminalApi
import top.xihale.bangumi.mini.shared.data.api.next.createTimelineApi
import top.xihale.bangumi.mini.shared.data.api.next.createTopicApi
import top.xihale.bangumi.mini.shared.data.api.next.createUserApi
import top.xihale.bangumi.mini.shared.data.api.next.createWikiApi
import top.xihale.bangumi.mini.shared.data.constant.WebConstant
import top.xihale.bangumi.mini.shared.data.manager.app.PreferenceStore
import top.xihale.bangumi.mini.shared.data.marker.AppHttpDsl
import top.xihale.bangumi.mini.shared.data.repository.impl.UserRepositoryImpl.Companion.createBgmToken
import io.ktor.client.HttpClient
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.http.Url
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlin.coroutines.CoroutineContext

/**
 * [ApiClient]
 *
 * @author why
 * @since 2025/1/14
 */
@AppHttpDsl
class ApiClient(
    private val cookieStorage: ApiCookiesStorage,
    private val preferenceStore: PreferenceStore,
) {
    val config get() = preferenceStore.settings.network

    /**
     * 在 Auth 插件中刷新 Token 用，未安装任何 Auth 避免递归死锁
     */
    val authClient by lazy {
        createHttpClient(
            config = config,
            cookieStorage = EmptyCookiesStorage,
        )
    }

    val bgmHttpClient by lazy {
        createBgmHttpClient()
    }

    private val bgmHttpClientNoRedirect by lazy {
        createBgmHttpClient(
            redirect = false,
            poolKey = POOL_API_CRITICAL,
            maxRequests = CRITICAL_MAX_REQUESTS,
            maxRequestsPerHost = CRITICAL_MAX_REQUESTS_PER_HOST,
            maxIdleConnections = CRITICAL_MAX_IDLE_CONNECTIONS,
        )
    }

    /**
     * 后台列表预取与批量任务专用客户端，复用关键 API 连接池以共享 HTTP/2 长连接，同时保持独立低并发上限。
     */
    val bgmBackgroundHttpClient by lazy {
        createBgmHttpClient(
            redirect = false,
            poolKey = POOL_API_CRITICAL,
            maxRequests = BACKGROUND_MAX_REQUESTS,
            maxRequestsPerHost = BACKGROUND_MAX_REQUESTS_PER_HOST,
            maxIdleConnections = CRITICAL_MAX_IDLE_CONNECTIONS,
        )
    }

    private val bgmWebScrapeHttpClient by lazy {
        createBgmHttpClient(
            connectTimeoutMillis = WEB_SCRAPE_CONNECT_TIMEOUT_MILLIS,
            socketTimeoutMillis = WEB_SCRAPE_SOCKET_TIMEOUT_MILLIS,
            // 复用关键 API 连接池以共享启动期预热的 bgm.tv HTTP/2 长连接，同时保持独立低并发 Dispatcher。
            poolKey = POOL_API_CRITICAL,
            maxRequests = BACKGROUND_MAX_REQUESTS,
            maxRequestsPerHost = BACKGROUND_MAX_REQUESTS_PER_HOST,
            maxIdleConnections = CRITICAL_MAX_IDLE_CONNECTIONS,
        )
    }

    val imageHttpClient by lazy {
        createHttpClient(
            config = config,
            cookieStorage = cookieStorage,
            logLevel = LogLevel.NONE,
            enableJsonContentNegotiation = false,
            poolKey = POOL_IMAGE,
            maxRequests = IMAGE_MAX_REQUESTS,
            maxRequestsPerHost = IMAGE_MAX_REQUESTS_PER_HOST,
            maxIdleConnections = IMAGE_MAX_IDLE_CONNECTIONS,
            enableDebugEventListener = false,
            enableKeepAlivePing = false,
            block = { install(BmoPlugin) }
        )
    }

    val dnsHttpClient by lazy {
        val cfBestIpHost = runCatching { Url(WebConstant.CLOUDFLARE_BEST_IP_ENDPOINT).host }
            .getOrDefault("")
        createHttpClient(
            config = config.copy(connectTimeoutMillis = 10_000L, socketTimeoutMillis = 10_000L),
            enableJsonContentNegotiation = false,
            extraTlsFragmentationDomains = if (cfBestIpHost.isNotBlank()) setOf(cfBestIpHost) else emptySet(),
            poolKey = POOL_API_THIRD_PARTY,
            maxRequests = THIRD_PARTY_MAX_REQUESTS,
            maxRequestsPerHost = THIRD_PARTY_MAX_REQUESTS_PER_HOST,
            maxIdleConnections = THIRD_PARTY_MAX_IDLE_CONNECTIONS,
            enableKeepAlivePing = false,
        )
    }

    private val authKtorfit by lazy {
        createApiKtorfit(authClient, config.bgmHost)
    }

    private val webKtorfit by lazy {
        createDocumentKtorfit(bgmHttpClient, config.bgmHost)
    }

    private val webKtorfitNoRedirect by lazy {
        createDocumentKtorfit(bgmHttpClientNoRedirect, config.bgmHost)
    }

    private val webScrapeKtorfit by lazy {
        createDocumentKtorfit(bgmWebScrapeHttpClient, config.bgmHost)
    }

    private val nextApiKtorfit by lazy {
        createApiKtorfit(bgmHttpClientNoRedirect, WebConstant.URL_BASE_NEXT_API)
    }

    private val nextBackgroundApiKtorfit by lazy {
        createApiKtorfit(bgmBackgroundHttpClient, WebConstant.URL_BASE_NEXT_API)
    }

    private val appApiKtorfit by lazy {
        createDocumentKtorfit(
            client = createHttpClient(
                config = config,
                enableHttpCache = true,
                poolKey = POOL_API_THIRD_PARTY,
                maxRequests = THIRD_PARTY_MAX_REQUESTS,
                maxRequestsPerHost = THIRD_PARTY_MAX_REQUESTS_PER_HOST,
                maxIdleConnections = THIRD_PARTY_MAX_IDLE_CONNECTIONS,
                enableKeepAlivePing = false,
            ),
            url = WebConstant.URL_BASE_APP_API,
        )
    }

    private val dbApiKtorfit by lazy {
        createApiKtorfit(
            client = createHttpClient(
                config = config,
                enableHttpCache = true,
                poolKey = POOL_API_THIRD_PARTY,
                maxRequests = THIRD_PARTY_MAX_REQUESTS,
                maxRequestsPerHost = THIRD_PARTY_MAX_REQUESTS_PER_HOST,
                maxIdleConnections = THIRD_PARTY_MAX_IDLE_CONNECTIONS,
                enableKeepAlivePing = false,
            ) { installDbAuth(config) },
            url = WebConstant.URL_BASE_API_DOUBAN,
        )
    }

    val authApi by lazy { authKtorfit.createAuthApi() }

    val bgmWebApi by lazy { webKtorfit.createBgmWebApi() }
    val bgmWebApiNoRedirect by lazy { webKtorfitNoRedirect.createBgmWebApi() }
    val bgmWebScrapeApi by lazy { webScrapeKtorfit.createBgmWebApi() }

    val nextRelationshipApi by lazy { nextApiKtorfit.createRelationshipApi() }
    val nextUserApi by lazy { nextApiKtorfit.createUserApi() }
    val nextWikiApi by lazy { nextApiKtorfit.createWikiApi() }
    val nextGroupApi by lazy { nextApiKtorfit.createGroupApi() }
    val nextHomeApi by lazy { nextApiKtorfit.createHomeApi() }
    val nextCharacterApi by lazy { nextApiKtorfit.createCharacterApi() }
    val nextSubjectApi by lazy { nextApiKtorfit.createSubjectApi() }
    val nextBackgroundSubjectApi by lazy { nextBackgroundApiKtorfit.createSubjectApi() }
    val nextBackgroundCollectionApi by lazy { nextBackgroundApiKtorfit.createCollectionApi() }
    val nextBackgroundUserApi by lazy { nextBackgroundApiKtorfit.createUserApi() }
    val nextPersonApi by lazy { nextApiKtorfit.createPersonApi() }
    val nextEpisodeApi by lazy { nextApiKtorfit.createEpisodeApi() }
    val nextCollectionApi by lazy { nextApiKtorfit.createCollectionApi() }
    val nextTimelineApi by lazy { nextApiKtorfit.createTimelineApi() }
    val nextSearchApi by lazy { nextApiKtorfit.createSearchApi() }
    val nextIndexApi by lazy { nextApiKtorfit.createIndexApi() }
    val nextTopicApi by lazy { nextApiKtorfit.createTopicApi() }
    val nextBlogApi by lazy { nextApiKtorfit.createBlogApi() }
    val nextTerminalApi by lazy { nextApiKtorfit.createTerminalApi() }

    /**
     * 第三方 API
     */
    val appApi: AppApi by lazy { appApiKtorfit.createAppApi() }
    val traceApi: TraceApi by lazy { appApiKtorfit.createTraceApi() }
    val imageApi: ImageApi by lazy { appApiKtorfit.createImageApi() }
    val dbApi: DouBanApi by lazy { dbApiKtorfit.createDouBanApi() }
    val choreApi: ChoreApi by lazy { appApiKtorfit.createChoreApi() }
    val aniListApi: AniListApi by lazy { appApiKtorfit.createAniListApi() }

    suspend fun <R> requestAuthApi(block: suspend AuthApi.() -> R) = requestApi(authApi, block = block)

    suspend fun <R> requestChoreApi(block: suspend ChoreApi.() -> R) = requestApi(choreApi, block = block)
    suspend fun <R> requestAniListApi(block: suspend AniListApi.() -> R) = requestApi(aniListApi, block = block)
    suspend fun <R> requestTraceApi(block: suspend TraceApi.() -> R) = requestApi(traceApi, block = block)
    suspend fun <R> requestImageApi(block: suspend ImageApi.() -> R) = requestApi(imageApi, block = block)
    suspend fun <R> requestDouBanApi(block: suspend DouBanApi.() -> R) = requestApi(dbApi, block = block)

    suspend fun <R> requestNextHomeApi(block: suspend HomeApi.() -> R) = requestApi(nextHomeApi, block = block)
    suspend fun <R> requestNextGroupApi(block: suspend GroupApi.() -> R) = requestApi(nextGroupApi, block = block)
    suspend fun <R> requestNextUserApi(block: suspend UserApi.() -> R) = requestApi(nextUserApi, block = block)
    suspend fun <R> requestNextWikiApi(block: suspend WikiApi.() -> R) = requestApi(nextWikiApi, block = block)
    suspend fun <R> requestNextRelationshipApi(block: suspend RelationshipApi.() -> R) = requestApi(nextRelationshipApi, block = block)
    suspend fun <R> requestNextCharacterApi(block: suspend CharacterApi.() -> R) = requestApi(nextCharacterApi, block = block)
    suspend fun <R> requestNextSubjectApi(block: suspend SubjectApi.() -> R) = requestApi(nextSubjectApi, block = block)
    suspend fun <R> requestNextBackgroundSubjectApi(block: suspend SubjectApi.() -> R) = requestApi(nextBackgroundSubjectApi, block = block)
    suspend fun <R> requestNextBackgroundCollectionApi(block: suspend CollectionApi.() -> R) = requestApi(nextBackgroundCollectionApi, block = block)
    suspend fun <R> requestNextBackgroundUserApi(block: suspend UserApi.() -> R) = requestApi(nextBackgroundUserApi, block = block)
    suspend fun <R> requestNextSearchApi(block: suspend SearchApi.() -> R) = requestApi(nextSearchApi, block = block)
    suspend fun <R> requestNextPersonApi(block: suspend PersonApi.() -> R) = requestApi(nextPersonApi, block = block)
    suspend fun <R> requestNextEpisodeApi(block: suspend EpisodeApi.() -> R) = requestApi(nextEpisodeApi, block = block)
    suspend fun <R> requestNextCollectionApi(block: suspend CollectionApi.() -> R) = requestApi(nextCollectionApi, block = block)
    suspend fun <R> requestNextTimelineApi(block: suspend TimelineApi.() -> R) = requestApi(nextTimelineApi, block = block)
    suspend fun <R> requestNextIndexApi(block: suspend IndexApi.() -> R) = requestApi(nextIndexApi, block = block)
    suspend fun <R> requestNextTopicApi(block: suspend TopicApi.() -> R) = requestApi(nextTopicApi, block = block)
    suspend fun <R> requestNextBlogApi(block: suspend BlogApi.() -> R) = requestApi(nextBlogApi, block = block)
    suspend fun <R> requestNextTerminalApi(block: suspend TerminalApi.() -> R) = requestApi(nextTerminalApi, block = block)


    /**
     * 请求 BgmJsonApi 数据 DSL
     */
    suspend fun <R> requestWebApi(
        context: CoroutineContext = Dispatchers.IO,
        disableRedirect: Boolean = false,
        block: suspend BgmWebApi.() -> R,
    ) = requestApi(
        api = if (disableRedirect) bgmWebApiNoRedirect else bgmWebApi,
        context = context,
        block = block,
    )

    /**
     * 使用较短超时请求非关键 Web 页面抓取接口，避免阻塞或长时间挂起。
     *
     * @param context 执行协程上下文。
     * @param block 针对 [BgmWebApi] 的请求块。
     */
    suspend fun <R> requestWebScrapeApi(
        context: CoroutineContext = Dispatchers.IO,
        block: suspend BgmWebApi.() -> R,
    ) = requestApi(
        api = bgmWebScrapeApi,
        context = context,
        block = block,
    )

    suspend fun <API : Any, R> requestApi(
        api: API,
        context: CoroutineContext = Dispatchers.IO,
        block: suspend API.() -> R,
    ) = runCatching { withContext(context) { block(api) } }
        .onFailure { debugLog { it } }


    private fun createBgmHttpClient(
        redirect: Boolean = true,
        connectTimeoutMillis: Long? = null,
        socketTimeoutMillis: Long? = null,
        poolKey: String = POOL_API_CRITICAL,
        maxRequests: Int = CRITICAL_MAX_REQUESTS,
        maxRequestsPerHost: Int = CRITICAL_MAX_REQUESTS_PER_HOST,
        maxIdleConnections: Int = CRITICAL_MAX_IDLE_CONNECTIONS,
    ): HttpClient {
        val baseConfig = config
        val effectiveConfig = if (connectTimeoutMillis != null || socketTimeoutMillis != null) {
            baseConfig.copy(
                connectTimeoutMillis = connectTimeoutMillis ?: baseConfig.connectTimeoutMillis,
                socketTimeoutMillis = socketTimeoutMillis ?: baseConfig.socketTimeoutMillis,
            )
        } else {
            baseConfig
        }
        return createHttpClient(
            redirect = redirect,
            config = effectiveConfig,
            cookieStorage = cookieStorage,
            enableHttpCache = true,
            poolKey = poolKey,
            maxRequests = maxRequests,
            maxRequestsPerHost = maxRequestsPerHost,
            maxIdleConnections = maxIdleConnections,
            block = {
                installBgmAuth(
                    preferenceStore = preferenceStore,
                    refreshToken = { refreshToken ->
                        authApi.sendBgmAuthToken(
                            grantType = "refresh_token",
                            refreshToken = refreshToken,
                        )
                    },
                    reauthorize = {
                        createBgmToken(preferenceStore.userInfo.formHash).getOrThrow()
                    },
                )
            },
        )
    }

    private companion object {
        const val WEB_SCRAPE_CONNECT_TIMEOUT_MILLIS = 6_000L
        const val WEB_SCRAPE_SOCKET_TIMEOUT_MILLIS = 8_000L
        const val POOL_API_CRITICAL = "api_critical"
        const val POOL_API_THIRD_PARTY = "api_third_party"
        const val POOL_IMAGE = "image"
        const val CRITICAL_MAX_REQUESTS = 32
        const val CRITICAL_MAX_REQUESTS_PER_HOST = 12
        const val CRITICAL_MAX_IDLE_CONNECTIONS = 8
        const val THIRD_PARTY_MAX_REQUESTS = 12
        const val THIRD_PARTY_MAX_REQUESTS_PER_HOST = 4
        const val THIRD_PARTY_MAX_IDLE_CONNECTIONS = 4
        const val BACKGROUND_MAX_REQUESTS = 16
        const val BACKGROUND_MAX_REQUESTS_PER_HOST = 4
        const val IMAGE_MAX_REQUESTS = 16
        const val IMAGE_MAX_REQUESTS_PER_HOST = 4
        const val IMAGE_MAX_IDLE_CONNECTIONS = 6
    }
}
