package top.xihale.bangumi.mini.shared.data.repository.impl

import kotlinx.atomicfu.atomic
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.list.ListSubjectType
import top.xihale.bangumi.mini.shared.data.api.client.ApiClient
import top.xihale.bangumi.mini.shared.data.api.client.cookie.ApiCookiesStorage
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.manager.app.PreferenceStore
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.ListSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectRelatedBody
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposePage
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeUnRead
import top.xihale.bangumi.mini.shared.data.model.response.bgm.home.ComposeHome
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRecommendation
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.parser.bgm.SubjectParser
import top.xihale.bangumi.mini.shared.data.repository.datasource.createPagingConfig
import top.xihale.bangumi.mini.shared.test.fixtures.InMemoryCacheRepository
import top.xihale.bangumi.mini.shared.test.fixtures.InMemoryDatabaseRepository
import top.xihale.bangumi.mini.shared.test.fixtures.NoOpCookiesStorage
import top.xihale.bangumi.mini.shared.test.fixtures.NoOpMultiLevelCache
import top.xihale.bangumi.mini.shared.test.fixtures.StubUserRepository
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * [SubjectRepositoryImpl] 条目相似推荐请求去重、归一化与分页列表映射测试。
 */
class SubjectRepositoryRecommendationTest {

    @Test
    fun fetchSubjectRecommendationsDeduplicatesConcurrentRequestsAndNormalizesSubjects() = runBlocking {
        val callCount = atomic(0)
        var capturedOffset = -1
        var capturedLimit = -1

        val repository = createRepository { subjectId, offset, limit ->
            callCount.incrementAndGet()
            capturedOffset = offset
            capturedLimit = limit
            delay(60)
            ComposePage(
                total = 1,
                result = listOf(
                    ComposeSubjectRecommendation(
                        subject = ComposeSubject(
                            id = subjectId + 1,
                            name = "Dungeon Meshi",
                            nameCn = "迷宫饭",
                            summary = "[b]Delicious[/b]",
                            info = "24话 / 2024年1月4日 / 宫岛善博",
                            type = SubjectType.ANIME,
                        ),
                        sim = 0.92,
                        count = 35,
                    ),
                ),
            )
        }

        val results = listOf(
            async { repository.fetchSubjectRecommendations(subjectId = 42L, offset = 0, limit = 20) },
            async { repository.fetchSubjectRecommendations(subjectId = 42L, offset = 0, limit = 10) },
        ).awaitAll()

        assertEquals(1, callCount.value)
        assertEquals(0, capturedOffset)
        assertEquals(10, capturedLimit)
        results.forEach { result ->
            val items = result.getOrThrow()
            assertEquals(1, items.size)
            assertEquals(43L, items.first().subject.id)
            assertEquals("<strong>Delicious</strong>", items.first().subject.summary)
            assertEquals(35, items.first().count)
        }
    }

    @Test
    fun fetchSubjectListMapsRecommendationsForSubjectRecommendationType() = runBlocking {
        var capturedArgs: Triple<Long, Int, Int>? = null
        val repository = createRepository { subjectId, offset, limit ->
            capturedArgs = Triple(subjectId, offset, limit)
            ComposePage(
                total = 2,
                result = listOf(
                    ComposeSubjectRecommendation(
                        subject = ComposeSubject(id = 201L, name = "Title A", type = SubjectType.ANIME),
                        sim = 0.88,
                        count = 18,
                    ),
                    ComposeSubjectRecommendation(
                        subject = ComposeSubject(id = 202L, name = "Title B", type = SubjectType.ANIME),
                        sim = 0.74,
                        count = 9,
                    ),
                ),
            )
        }

        val param = ListSubjectParam(
            type = ListSubjectType.SUBJECT_RECOMMENDATION,
            related = SubjectRelatedBody(subjectId = 88L),
        )
        val items = repository.fetchSubjectList(param = param, offset = 10, pageSize = 10).getOrThrow()

        assertEquals(Triple(88L, 10, 10), capturedArgs)
        assertEquals(listOf(201L, 202L), items.map { it.subject.id })
        assertEquals(listOf(18, 9), items.map { it.order })
    }

    private fun createRepository(
        recommendationsPageFetcher: suspend (Long, Int, Int) -> ComposePage<ComposeSubjectRecommendation>,
    ): SubjectRepositoryImpl {
        val initialUser = ComposeUser(id = 1L, username = "tester")
        val databaseRepository = InMemoryDatabaseRepository(initialUser)
        val preferenceStore = PreferenceStore(
            cacheRepository = InMemoryCacheRepository(),
            databaseRepository = databaseRepository,
        ).apply {
            userInfo = initialUser
        }
        val multiLevelCache = NoOpMultiLevelCache()
        val userManager = UserManager(
            userRepository = object : StubUserRepository() {
                override suspend fun fetchUserHomeInfo(): Result<ComposeHome> = Result.success(ComposeHome())
                override suspend fun fetchUserUnreadNotification(): Result<ComposeUnRead> = Result.success(ComposeUnRead())
                override suspend fun fetchUserProfile(): Result<ComposeUser> = Result.success(ComposeUser.Empty)
            },
            preferenceStore = preferenceStore,
            cookieStorage = NoOpCookiesStorage(),
            personalStateStore = PersonalStateStore(),
            multiLevelCache = multiLevelCache,
        )
        val apiClient = ApiClient(
            cookieStorage = ApiCookiesStorage(),
            preferenceStore = preferenceStore,
        )
        return SubjectRepositoryImpl(
            client = apiClient,
            pagingConfig = createPagingConfig(20),
            subjectParser = SubjectParser(),
            databaseRepository = databaseRepository,
            userManager = userManager,
            multiLevelCache = multiLevelCache,
            subjectRecommendationsPageFetcher = recommendationsPageFetcher,
        )
    }
}
