package top.xihale.bangumi.mini.features.user.business

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.data.cache.MultiLevelCache
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.manager.app.PreferenceStore
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeCollectionInfo
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeSetting
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUserStats
import top.xihale.bangumi.mini.shared.data.repository.UserRepository
import top.xihale.bangumi.mini.shared.test.fixtures.InMemoryCacheRepository
import top.xihale.bangumi.mini.shared.test.fixtures.InMemoryDatabaseRepository
import top.xihale.bangumi.mini.shared.test.fixtures.NoOpCookiesStorage
import top.xihale.bangumi.mini.shared.test.fixtures.NoOpMultiLevelCache
import top.xihale.bangumi.mini.shared.test.fixtures.StubSubjectRepository
import top.xihale.bangumi.mini.shared.test.fixtures.StubUserRepository
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * [UserViewModel] 时光机按统计门控请求与分组构建逻辑单元测试。
 */
class UserViewModelTimeMachineTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun zeroCountsAcrossAllSubjectTypesTriggersZeroRequests() = runBlocking {
        val repository = RecordingUserRepository()
        val cache = NoOpMultiLevelCache()
        val userManager = createUserManager(loggedInUsername = null)
        try {
            val viewModel = createViewModel(
                targetUsername = "visitor_zero",
                userRepository = repository,
                multiLevelCache = cache,
                userManager = userManager,
            )
            val user = ComposeUser(
                username = "visitor_zero",
                stats = ComposeUserStats(subject = ComposeUserStats.Subject.Empty),
            )

            viewModel.refreshTimeMachine(user)
            viewModel.timeMachineJob?.join()

            assertEquals(0, repository.recordedRequests.size)
            assertTrue(viewModel.container.stateFlow.value.data.timeMachine.isEmpty())
            assertEquals(0, cache.putCount)
        } finally {
            userManager.cancel()
        }
    }

    @Test
    fun onlyWishOnHoldDroppedWithZeroCollectAndDoingTriggersZeroRequests() = runBlocking {
        val repository = RecordingUserRepository()
        val cache = NoOpMultiLevelCache()
        val userManager = createUserManager(loggedInUsername = null)
        try {
            val viewModel = createViewModel(
                targetUsername = "wish_only_user",
                userRepository = repository,
                multiLevelCache = cache,
                userManager = userManager,
            )
            val user = ComposeUser(
                username = "wish_only_user",
                stats = ComposeUserStats(
                    subject = ComposeUserStats.Subject(
                        anime = ComposeCollectionInfo(wish = 12, onHold = 3, dropped = 2, collect = 0, doing = 0),
                        book = ComposeCollectionInfo(wish = 4, collect = 0, doing = 0),
                    ),
                ),
            )

            val sections = viewModel.loadTimeMachineSections(user)

            assertEquals(0, repository.recordedRequests.size)
            assertTrue(sections.isEmpty())
        } finally {
            userManager.cancel()
        }
    }

    @Test
    fun onlyAnimeCollectPositiveTriggersSingleDoneRequest() = runBlocking {
        val animeSubject = ComposeSubject(id = 101L, name = "Frieren")
        val repository = RecordingUserRepository(
            responses = mapOf(
                (SubjectType.ANIME to CollectionType.DONE) to Result.success(listOf(ComposeSubjectRelation(subject = animeSubject))),
            ),
        )
        val cache = NoOpMultiLevelCache()
        val userManager = createUserManager(loggedInUsername = null)
        try {
            val viewModel = createViewModel(
                targetUsername = "anime_only",
                userRepository = repository,
                multiLevelCache = cache,
                userManager = userManager,
            )
            val user = ComposeUser(
                username = "anime_only",
                stats = ComposeUserStats(
                    subject = ComposeUserStats.Subject(
                        anime = ComposeCollectionInfo(collect = 5, doing = 0),
                    ),
                ),
            )

            val sections = viewModel.loadTimeMachineSections(user)

            assertEquals(
                listOf(CollectionRequest("anime_only", SubjectType.ANIME, CollectionType.DONE, 10)),
                repository.recordedRequests,
            )
            assertEquals(2, sections.size)
            assertEquals(SubjectType.ANIME.toString(), sections[0].key)
            assertEquals("section:${SubjectType.ANIME}", sections[0].header.title)
            assertEquals("label:${SubjectType.ANIME}:${CollectionType.DONE} 5", sections[0].header.subtitle)
            assertEquals("101", sections[1].key)
            assertEquals(animeSubject, sections[1].item)
        } finally {
            userManager.cancel()
        }
    }

    @Test
    fun mixedNonZeroStatsFetchesOnlyPositivePairsPreservingOrderHeadersAndDeduplication() = runBlocking {
        val animeDone1 = ComposeSubject(id = 1001L, name = "Anime Done 1")
        val animeShared = ComposeSubject(id = 1002L, name = "Anime Shared")
        val animeDoing2 = ComposeSubject(id = 1003L, name = "Anime Doing 2")
        val gameDoing = ComposeSubject(id = 2001L, name = "Game Doing")
        val realDone = ComposeSubject(id = 3001L, name = "Real Done")

        val repository = RecordingUserRepository(
            responses = mapOf(
                (SubjectType.ANIME to CollectionType.DONE) to Result.success(
                    listOf(ComposeSubjectRelation(subject = animeDone1), ComposeSubjectRelation(subject = animeShared))
                ),
                (SubjectType.ANIME to CollectionType.DOING) to Result.success(
                    listOf(ComposeSubjectRelation(subject = animeShared), ComposeSubjectRelation(subject = animeDoing2))
                ),
                (SubjectType.GAME to CollectionType.DOING) to Result.success(
                    listOf(ComposeSubjectRelation(subject = gameDoing))
                ),
                (SubjectType.REAL to CollectionType.DONE) to Result.success(
                    listOf(ComposeSubjectRelation(subject = realDone))
                ),
            ),
        )
        val cache = NoOpMultiLevelCache()
        val userManager = createUserManager(loggedInUsername = null)
        try {
            val viewModel = createViewModel(
                targetUsername = "mixed_user",
                userRepository = repository,
                multiLevelCache = cache,
                userManager = userManager,
            )
            val user = ComposeUser(
                username = "mixed_user",
                stats = ComposeUserStats(
                    subject = ComposeUserStats.Subject(
                        anime = ComposeCollectionInfo(collect = 10, doing = 2),
                        book = ComposeCollectionInfo.Empty,
                        game = ComposeCollectionInfo(collect = 0, doing = 1, wish = 3),
                        music = ComposeCollectionInfo.Empty,
                        real = ComposeCollectionInfo(collect = 4, doing = 0, wish = 1, onHold = 2, dropped = 1),
                    ),
                ),
            )

            val sections = viewModel.loadTimeMachineSections(user)

            // 原本固定发起 10 次请求，按统计门控后仅发起 4 次非零 (subjectType, collectionType) 请求
            assertEquals(4, repository.recordedRequests.size)
            assertEquals(
                setOf(
                    SubjectType.ANIME to CollectionType.DONE,
                    SubjectType.ANIME to CollectionType.DOING,
                    SubjectType.GAME to CollectionType.DOING,
                    SubjectType.REAL to CollectionType.DONE,
                ),
                repository.recordedRequests.map { it.subjectType to it.collectionType }.toSet(),
            )

            // 保持 ANIME -> GAME -> REAL 的既定顺序，且重复条目 animeShared(1002) 仅保留一次
            assertEquals(
                listOf(
                    SubjectType.ANIME.toString(),
                    "1001",
                    "1002",
                    "1003",
                    SubjectType.GAME.toString(),
                    "2001",
                    SubjectType.REAL.toString(),
                    "3001",
                ),
                sections.map { it.key },
            )

            // 验证副标题顺序与拼接格式（doing、wish、collect、onHold、dropped）
            val realHeader = sections.first { it.key == SubjectType.REAL.toString() }.header
            assertEquals("section:${SubjectType.REAL}", realHeader.title)
            assertEquals(
                listOf(
                    "label:${SubjectType.REAL}:${CollectionType.WISH} 1",
                    "label:${SubjectType.REAL}:${CollectionType.DONE} 4",
                    "label:${SubjectType.REAL}:${CollectionType.ASIDE} 2",
                    "label:${SubjectType.REAL}:${CollectionType.DROP} 1",
                ).joinToString("、"),
                realHeader.subtitle,
            )
        } finally {
            userManager.cancel()
        }
    }

    @Test
    fun singleRequestFailureRecoversWithoutBlockingOtherSections() = runBlocking {
        val bookDone = ComposeSubject(id = 4001L, name = "Book Done")
        val animeDoing = ComposeSubject(id = 4002L, name = "Anime Doing")
        val repository = RecordingUserRepository(
            responses = mapOf(
                (SubjectType.ANIME to CollectionType.DONE) to Result.failure(IllegalStateException("network timeout")),
                (SubjectType.ANIME to CollectionType.DOING) to Result.success(listOf(ComposeSubjectRelation(subject = animeDoing))),
                (SubjectType.BOOK to CollectionType.DONE) to Result.success(listOf(ComposeSubjectRelation(subject = bookDone))),
            ),
        )
        val cache = NoOpMultiLevelCache()
        val userManager = createUserManager(loggedInUsername = null)
        try {
            val viewModel = createViewModel(
                targetUsername = "partial_fail",
                userRepository = repository,
                multiLevelCache = cache,
                userManager = userManager,
            )
            val user = ComposeUser(
                username = "partial_fail",
                stats = ComposeUserStats(
                    subject = ComposeUserStats.Subject(
                        anime = ComposeCollectionInfo(collect = 3, doing = 1),
                        book = ComposeCollectionInfo(collect = 2, doing = 0),
                    ),
                ),
            )

            val sections = viewModel.loadTimeMachineSections(user)

            assertEquals(3, repository.recordedRequests.size)
            assertEquals(
                listOf(
                    SubjectType.ANIME.toString(),
                    "4002",
                    SubjectType.BOOK.toString(),
                    "4001",
                ),
                sections.map { it.key },
            )
        } finally {
            userManager.cancel()
        }
    }

    @Test
    fun allFailedRequestsDoNotOverwriteCachedTimeMachine() = runBlocking {
        val cachedSubject = ComposeSubject(id = 5001L, name = "Cached Anime")
        val user = ComposeUser(
            username = "cached_user",
            stats = ComposeUserStats(
                subject = ComposeUserStats.Subject(
                    anime = ComposeCollectionInfo(collect = 1, doing = 0),
                ),
            ),
        )
        val repository = RecordingUserRepository(
            responses = mapOf(
                (SubjectType.ANIME to CollectionType.DONE) to Result.success(listOf(ComposeSubjectRelation(subject = cachedSubject))),
            ),
            userInfoResult = Result.success(user),
        )
        val cache = NoOpMultiLevelCache()
        val userManager = createUserManager(loggedInUsername = null)
        try {
            val viewModel = createViewModel(
                targetUsername = "cached_user",
                userRepository = repository,
                multiLevelCache = cache,
                userManager = userManager,
            )

            // 首次刷新（由 init/refreshSync 触发）写入时光机数据并执行单次缓存写入
            awaitUntil {
                viewModel.container.stateFlow.value.data.timeMachine.isNotEmpty() && cache.putCount > 0
            }
            viewModel.timeMachineJob?.join()
            delay(20)
            val cachedSections = viewModel.container.stateFlow.value.data.timeMachine
            assertEquals(listOf(SubjectType.ANIME.toString(), "5001"), cachedSections.map { it.key })
            assertEquals(1, cache.putCount)

            // 第二次刷新全部网络失败时，保留既有 timeMachine 不被清空覆盖，也不再写入缓存
            val putsBeforeFailure = cache.putCount
            repository.responses = mapOf(
                (SubjectType.ANIME to CollectionType.DONE) to Result.failure(IllegalStateException("offline")),
            )
            viewModel.refreshTimeMachine(user)
            viewModel.timeMachineJob?.join()

            assertEquals(cachedSections, viewModel.container.stateFlow.value.data.timeMachine)
            assertEquals(putsBeforeFailure, cache.putCount)
        } finally {
            userManager.cancel()
        }
    }

    @Test
    fun selfProfileFallsBackToFetchingAllCategoriesToPreservePrivateCollections() = runBlocking {
        val privateAnime = ComposeSubject(id = 6001L, name = "Private Anime")
        val repository = RecordingUserRepository(
            responses = mapOf(
                (SubjectType.ANIME to CollectionType.DONE) to Result.success(listOf(ComposeSubjectRelation(subject = privateAnime))),
            ),
            userInfoResult = Result.failure(IllegalStateException("skip init")),
        )
        val cache = NoOpMultiLevelCache()
        val userManager = createUserManager(loggedInUsername = "myself")
        try {
            val viewModel = createViewModel(
                targetUsername = "myself",
                userRepository = repository,
                multiLevelCache = cache,
                userManager = userManager,
            )
            val user = ComposeUser(
                username = "myself",
                stats = ComposeUserStats(subject = ComposeUserStats.Subject.Empty),
            )

            val sections = viewModel.loadTimeMachineSections(user)

            // 本人主页回退全量拉取（5 分类 × 2 状态 = 10 次）以保留私密收藏
            assertEquals(10, repository.recordedRequests.size)
            assertEquals(listOf(SubjectType.ANIME.toString(), "6001"), sections.map { it.key })
            assertEquals("empty", sections[0].header.subtitle)
        } finally {
            userManager.cancel()
        }
    }

    private suspend fun awaitUntil(timeoutMs: Long = 2_000L, predicate: () -> Boolean) {
        val deadline = kotlin.time.Clock.System.now().toEpochMilliseconds() + timeoutMs
        while (!predicate() && kotlin.time.Clock.System.now().toEpochMilliseconds() < deadline) {
            delay(10)
        }
    }

    private fun createViewModel(
        targetUsername: String,
        userRepository: UserRepository,
        multiLevelCache: MultiLevelCache,
        userManager: UserManager,
    ): UserViewModel = UserViewModel(
        args = Screen.UserDetail(username = targetUsername),
        multiLevelCache = multiLevelCache,
        userRepository = userRepository,
        subjectRepository = object : StubSubjectRepository() {
            override suspend fun invalidateCollectionSnapshot(
                username: String,
                @SubjectType subjectType: Int,
                @CollectionType collectionType: Int,
            ) = Unit

            override suspend fun removeItemFromCollectionSnapshots(username: String, subjectId: Long) = Unit
        },
        personalStateStore = PersonalStateStore(),
        userManager = userManager,
    ).apply {
        timeMachineStringResolver = FakeTimeMachineStringResolver
    }

    private fun createUserManager(loggedInUsername: String?): UserManager {
        val loggedInUser = if (loggedInUsername != null) {
            ComposeUser(id = 42L, username = loggedInUsername)
        } else {
            ComposeUser.Empty
        }
        val preferenceStore = PreferenceStore(
            cacheRepository = InMemoryCacheRepository(),
            databaseRepository = InMemoryDatabaseRepository(currentUser = loggedInUser),
        ).apply {
            userInfo = loggedInUser
            settings = ComposeSetting.Default.copy(
                ui = ComposeSetting.UIConfig.Default.copy(timeMachineGridLimit = 10),
            )
        }
        return UserManager(
            userRepository = RecordingUserRepository(),
            preferenceStore = preferenceStore,
            cookieStorage = NoOpCookiesStorage(),
            multiLevelCache = NoOpMultiLevelCache(),
            personalStateStore = PersonalStateStore(),
        )
    }

    private data class CollectionRequest(
        val username: String,
        @SubjectType val subjectType: Int,
        @CollectionType val collectionType: Int,
        val limit: Int,
    )

    private class RecordingUserRepository(
        var responses: Map<Pair<Int, Int>, Result<List<ComposeSubjectRelation>>> = emptyMap(),
        private val userInfoResult: Result<ComposeUser> = Result.success(ComposeUser.Empty),
    ) : StubUserRepository() {
        private val mutex = Mutex()
        val recordedRequests = mutableListOf<CollectionRequest>()

        override suspend fun fetchUserCollectionSubject(
            username: String,
            @SubjectType subjectType: Int,
            @CollectionType type: Int,
            offset: Int,
            limit: Int,
        ): Result<List<ComposeSubjectRelation>> {
            mutex.withLock {
                recordedRequests += CollectionRequest(
                    username = username,
                    subjectType = subjectType,
                    collectionType = type,
                    limit = limit,
                )
            }
            return responses[subjectType to type] ?: Result.success(emptyList())
        }

        override suspend fun fetchUserInfo(username: String): Result<ComposeUser> = userInfoResult
    }
}
