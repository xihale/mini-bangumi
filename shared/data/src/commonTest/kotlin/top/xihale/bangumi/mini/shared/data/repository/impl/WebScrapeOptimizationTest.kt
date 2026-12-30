package top.xihale.bangumi.mini.shared.data.repository.impl

import androidx.paging.PagingConfig
import com.fleeksoft.ksoup.Ksoup
import de.jensklingenberg.ktorfit.Ktorfit
import de.jensklingenberg.ktorfit.converter.Converter
import de.jensklingenberg.ktorfit.converter.KtorfitResult
import de.jensklingenberg.ktorfit.converter.TypeData
import de.jensklingenberg.ktorfit.ktorfit
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.atomicfu.atomic
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import top.xihale.bangumi.mini.shared.core.exception.ApiHttpException
import top.xihale.bangumi.mini.shared.core.utils.fromJson
import top.xihale.bangumi.mini.shared.data.api.BgmWebApi
import top.xihale.bangumi.mini.shared.data.api.client.ApiClient
import top.xihale.bangumi.mini.shared.data.api.client.converter.HttpCodeConverterFactory
import top.xihale.bangumi.mini.shared.data.api.client.converter.HttpDocumentConverterFactory
import top.xihale.bangumi.mini.shared.data.api.client.cookie.ApiCookiesStorage
import top.xihale.bangumi.mini.shared.data.api.createBgmWebApi
import top.xihale.bangumi.mini.shared.data.manager.app.PreferenceStore
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeUnRead
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.parser.bgm.SubjectParser
import top.xihale.bangumi.mini.shared.test.fixtures.InMemoryCacheRepository
import top.xihale.bangumi.mini.shared.test.fixtures.InMemoryDatabaseRepository
import top.xihale.bangumi.mini.shared.test.fixtures.NoOpMultiLevelCache
import top.xihale.bangumi.mini.shared.test.fixtures.TestUserManagerFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.TimeSource

/**
 * 验证 Web API 免 DOM 解析优化与个人条目标签缓存/去重/失效逻辑的回归测试。
 */
class WebScrapeOptimizationTest {

    @Test
    fun fetchUserUnreadNotificationDecodesJsonDirectlyWithoutDocumentConverterEvenOnNonJsonContentType() = runBlocking {
        val documentConverterCalls = atomic(0)
        val mockEngine = MockEngine { request ->
            assertTrue(request.url.encodedPath.endsWith("json/notify"))
            val contentType = when (request.url.parameters["_"]) {
                "1" -> ContentType.Application.Json.toString()
                "2" -> ContentType.Text.Html.toString()
                else -> ContentType.Text.Plain.toString()
            }
            respond(
                content = """{"count": 7}""",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, contentType),
            )
        }
        val api = createTrackingWebApi(mockEngine) { documentConverterCalls.incrementAndGet() }

        for (ts in 1L..3L) {
            val raw = api.fetchUserUnreadNotification(ts)
            val parsed = UserRepositoryImpl.parseUnreadNotification(raw)
            assertEquals(7, parsed.count)
        }
        assertEquals(
            expected = 0,
            actual = documentConverterCalls.value,
            message = "json/notify must not route through HttpDocumentConverterFactory / Ksoup.parse",
        )
    }

    @Test
    fun parseUnreadNotificationPreserves401CheckWhenCountIsNull() {
        val error = assertFailsWith<ApiHttpException> {
            UserRepositoryImpl.parseUnreadNotification("""{"count": null}""")
        }
        assertEquals(401, error.code)
    }

    @Test
    fun submitDeleteTimelineValidatesHttpStatusWithoutDocumentConverter() = runBlocking {
        val documentConverterCalls = atomic(0)
        val mockEngine = MockEngine { request ->
            when {
                request.url.encodedPath.endsWith("erase/tml/101") -> respond(
                    content = """{"status":"ok"}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Text.Html.toString()),
                )

                else -> respond(
                    content = "Forbidden",
                    status = HttpStatusCode.Forbidden,
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Text.Plain.toString()),
                )
            }
        }
        val api = createTrackingWebApi(mockEngine) { documentConverterCalls.incrementAndGet() }

        val okResponse = api.submitDeleteTimeline(timelineId = 101L, gh = "hash123")
        assertEquals(HttpStatusCode.OK, okResponse.status)

        val err = assertFailsWith<ApiHttpException> {
            api.submitDeleteTimeline(timelineId = 102L, gh = "hash123")
        }
        assertEquals(403, err.code)
        assertEquals(
            expected = 0,
            actual = documentConverterCalls.value,
            message = "erase/tml must not route through HttpDocumentConverterFactory / Ksoup.parse",
        )
    }

    @Test
    fun benchmarkDirectUnreadJsonDecodeOutperformsKsoupDocumentParse() {
        val payload = """{"count": 12}"""
        val iterations = 300

        // Warmup
        repeat(20) {
            UserRepositoryImpl.parseUnreadNotification(payload)
            requireNotNull(Ksoup.parse(payload).text().fromJson<ComposeUnRead>())
        }

        val markDirect = TimeSource.Monotonic.markNow()
        repeat(iterations) {
            val res = UserRepositoryImpl.parseUnreadNotification(payload)
            assertEquals(12, res.count)
        }
        val directElapsed = markDirect.elapsedNow()

        val markKsoup = TimeSource.Monotonic.markNow()
        repeat(iterations) {
            val res = requireNotNull(Ksoup.parse(payload).text().fromJson<ComposeUnRead>())
            assertEquals(12, res.count)
        }
        val ksoupElapsed = markKsoup.elapsedNow()

        assertTrue(
            directElapsed < ksoupElapsed,
            "Expected direct JSON decode ($directElapsed) to be faster than Ksoup.parse ($ksoupElapsed)",
        )
    }

    @Test
    fun fetchMySubjectTagsDeduplicatesConcurrentRequestsCachesRepeatOpensAndReusesWebInfoScrape() = runBlocking {
        val user = ComposeUser(id = 1L, username = "alice")
        val userManager = TestUserManagerFactory.create(user = user)
        val fetchCount = atomic(0)
        val gate = CompletableDeferred<Unit>()
        val repo = createSubjectRepository(
            userManager = userManager,
            maxCacheEntries = 2,
            webDetailFetcher = { subjectId ->
                fetchCount.incrementAndGet()
                if (subjectId == 100L) {
                    gate.await()
                }
                Result.success(Ksoup.parse(sampleSubjectHtml("tag-$subjectId", "fav")))
            },
        )

        // 1. Concurrent calls for the same subject deduplicate via SingleFlight.
        val d1 = async { repo.fetchMySubjectTags(100L) }
        val d2 = async { repo.fetchMySubjectTags(100L) }
        gate.complete(Unit)
        val (r1, r2) = awaitAll(d1, d2)
        assertEquals(listOf("tag-100", "fav"), r1.getOrThrow().map { it.name })
        assertEquals(listOf("tag-100", "fav"), r2.getOrThrow().map { it.name })
        assertEquals(1, fetchCount.value)

        // 2. Repeat open hits cache with zero extra network calls.
        val r3 = repo.fetchMySubjectTags(100L).getOrThrow()
        assertEquals(listOf("tag-100", "fav"), r3.map { it.name })
        assertEquals(1, fetchCount.value)

        // 3. fetchSubjectWebInfoAndTags populates the same personal tags cache.
        repo.fetchSubjectWebInfoAndTags(200L).getOrThrow()
        assertEquals(2, fetchCount.value)
        val r200 = repo.fetchMySubjectTags(200L).getOrThrow()
        assertEquals(listOf("tag-200", "fav"), r200.map { it.name })
        assertEquals(2, fetchCount.value)

        // 4. Bounded LRU eviction (capacity = 2): fetching 300 evicts 100 (oldest), keeps 200.
        repo.fetchMySubjectTags(300L).getOrThrow()
        assertEquals(3, fetchCount.value)
        repo.fetchMySubjectTags(200L).getOrThrow()
        assertEquals(3, fetchCount.value)
        repo.fetchMySubjectTags(100L).getOrThrow()
        assertEquals(4, fetchCount.value)
    }

    @Test
    fun fetchMySubjectTagsInvalidatesOnCollectionMutationAndLogout() = runBlocking {
        val user = ComposeUser(id = 1L, username = "alice")
        val userManager = TestUserManagerFactory.create(user = user)
        val fetchCount = atomic(0)
        val repo = createSubjectRepository(
            userManager = userManager,
            webDetailFetcher = { subjectId ->
                val count = fetchCount.incrementAndGet()
                Result.success(Ksoup.parse(sampleSubjectHtml("v$count-$subjectId")))
            },
        )

        val initial = repo.fetchMySubjectTags(55L).getOrThrow()
        assertEquals(listOf("v1-55"), initial.map { it.name })
        assertEquals(1, fetchCount.value)

        // Invalidate single entry on collection update.
        repo.invalidateMySubjectTags(55L)
        val afterUpdate = repo.fetchMySubjectTags(55L).getOrThrow()
        assertEquals(listOf("v2-55"), afterUpdate.map { it.name })
        assertEquals(2, fetchCount.value)

        // Invalidate on collection snapshot stale notification.
        repo.markMyCollectionSnapshotsStale()
        val afterStale = repo.fetchMySubjectTags(55L).getOrThrow()
        assertEquals(listOf("v3-55"), afterStale.map { it.name })
        assertEquals(3, fetchCount.value)

        // Invalidate on logout (both explicit clearUserCollectionSnapshotCache and UserManager.logout).
        userManager.logout()
        val afterLogout = repo.fetchMySubjectTags(55L).getOrThrow()
        assertEquals(listOf("v4-55"), afterLogout.map { it.name })
        assertEquals(4, fetchCount.value)
    }

    private fun createTrackingWebApi(
        engine: MockEngine,
        onDocumentConverterUsed: () -> Unit,
    ): BgmWebApi {
        val delegate = HttpDocumentConverterFactory()
        val trackingFactory = object : Converter.Factory {
            override fun suspendResponseConverter(
                typeData: TypeData,
                ktorfit: Ktorfit,
            ): Converter.SuspendResponseConverter<HttpResponse, *>? {
                val converter = delegate.suspendResponseConverter(typeData, ktorfit) ?: return null
                return object : Converter.SuspendResponseConverter<HttpResponse, Any> {
                    override suspend fun convert(result: KtorfitResult): Any {
                        onDocumentConverterUsed()
                        return converter.convert(result)!!
                    }
                }
            }
        }
        val instance = ktorfit {
            httpClient(HttpClient(engine))
            baseUrl("https://bgm.tv/")
            converterFactories(trackingFactory, HttpCodeConverterFactory())
        }
        return instance.createBgmWebApi()
    }

    private fun createSubjectRepository(
        userManager: top.xihale.bangumi.mini.shared.data.manager.app.UserManager,
        maxCacheEntries: Int = 128,
        webDetailFetcher: suspend (Long) -> Result<com.fleeksoft.ksoup.nodes.Document>,
    ): SubjectRepositoryImpl {
        val databaseRepository = InMemoryDatabaseRepository()
        val preferenceStore = PreferenceStore(
            cacheRepository = InMemoryCacheRepository(),
            databaseRepository = databaseRepository,
        )
        val client = ApiClient(
            cookieStorage = ApiCookiesStorage(),
            preferenceStore = preferenceStore,
        )
        return SubjectRepositoryImpl(
            client = client,
            pagingConfig = PagingConfig(pageSize = 20),
            subjectParser = SubjectParser(),
            databaseRepository = databaseRepository,
            userManager = userManager,
            multiLevelCache = NoOpMultiLevelCache(),
            subjectWebDetailFetcher = webDetailFetcher,
            mySubjectTagsCacheMaxEntries = maxCacheEntries,
        )
    }

    private fun sampleSubjectHtml(vararg myTags: String): String {
        val links = myTags.joinToString("") { "<a href=\"/anime/tag/$it\">$it</a>" }
        return """
            <html>
              <body>
                <div class="tagList">
                  <span>我的标签</span>
                  <div>$links</div>
                </div>
              </body>
            </html>
        """.trimIndent()
    }
}
