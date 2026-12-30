package top.xihale.bangumi.mini.shared.data.repository.impl

import kotlinx.atomicfu.atomic
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okio.FileSystem
import okio.Path
import top.xihale.bangumi.mini.shared.core.types.EpisodeType
import top.xihale.bangumi.mini.shared.data.api.client.ApiClient
import top.xihale.bangumi.mini.shared.data.api.client.cookie.ApiCookiesStorage
import top.xihale.bangumi.mini.shared.data.cache.FakeCacheIndexStore
import top.xihale.bangumi.mini.shared.data.cache.MemoryLruCache
import top.xihale.bangumi.mini.shared.data.cache.MultiLevelCacheImpl
import top.xihale.bangumi.mini.shared.data.cache.OkioDiskCacheStore
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.manager.app.PreferenceStore
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMonoInfo
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposePage
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeUnRead
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.parser.bgm.MonoParser
import top.xihale.bangumi.mini.shared.data.parser.bgm.SubjectParser
import top.xihale.bangumi.mini.shared.data.repository.datasource.createPagingConfig
import top.xihale.bangumi.mini.shared.test.fixtures.InMemoryCacheRepository
import top.xihale.bangumi.mini.shared.test.fixtures.InMemoryDatabaseRepository
import top.xihale.bangumi.mini.shared.test.fixtures.NoOpCookiesStorage
import top.xihale.bangumi.mini.shared.test.fixtures.StubUserRepository
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * [MonoRepositoryImpl.fetchCharacterCasts] 与 [SubjectRepositoryImpl.fetchSubjectAllEpisodes]
 * 受限并发全量分页拉取回归测试。
 */
class RepositoryLoadAllDataPaginationTest {

    private lateinit var testDir: Path
    private lateinit var backgroundScope: CoroutineScope

    @BeforeTest
    fun setUp() {
        val dirName = "mini_bangumi_load_all_pagination_test_${dirCounter.incrementAndGet()}"
        testDir = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / dirName
        FileSystem.SYSTEM.deleteRecursively(testDir)
        FileSystem.SYSTEM.createDirectories(testDir)
        backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }

    @AfterTest
    fun tearDown() {
        backgroundScope.cancel()
        FileSystem.SYSTEM.deleteRecursively(testDir)
    }

    @Test
    fun fetchCharacterCastsExactMultipleIssuesSingleRequest() = runBlocking(Dispatchers.Default) {
        val requestedPages = mutableListOf<Pair<Int, Int>>()
        val harness = createMonoHarness { characterId, offset, limit ->
            assertEquals(123L, characterId)
            requestedPages += offset to limit
            val end = minOf(offset + limit, 100)
            ComposePage(
                result = (offset until end).map { index -> castItem(index + 1L) },
                limit = limit,
                offset = offset,
                total = 100,
            )
        }
        try {
            val result = harness.repository.fetchCharacterCasts(123L).getOrThrow()

            assertEquals(100, result.size)
            assertEquals((1L..100L).toList(), result.map { it.subject.id })
            assertEquals(listOf(0 to 100), requestedPages)
        } finally {
            harness.dispose()
        }
    }

    @Test
    fun fetchCharacterCastsMultiPageRunsConcurrentlyWithCapThreeAndPreservesOffsetOrder() = runBlocking(Dispatchers.Default) {
        val total = 500
        val active = atomic(0)
        val peakActive = atomic(0)
        val mutex = Mutex()
        val requestedOffsets = mutableListOf<Int>()

        val harness = createMonoHarness { characterId, offset, limit ->
            assertEquals(456L, characterId)
            assertEquals(100, limit)
            mutex.withLock {
                requestedOffsets += offset
            }
            val current = active.incrementAndGet()
            recordPeak(peakActive, current)
            try {
                when (offset) {
                    100 -> delay(80L)
                    200 -> delay(60L)
                    300 -> delay(40L)
                    400 -> delay(10L)
                }
                val end = minOf(offset + limit, total)
                ComposePage(
                    result = (offset until end).map { index -> castItem(index + 1L) },
                    limit = limit,
                    offset = offset,
                    total = total,
                )
            } finally {
                active.decrementAndGet()
            }
        }
        try {
            val result = harness.repository.fetchCharacterCasts(456L).getOrThrow()

            assertEquals((1L..total.toLong()).toList(), result.map { it.subject.id })
            assertEquals(setOf(0, 100, 200, 300, 400), requestedOffsets.toSet())
            assertEquals(5, requestedOffsets.size)
            assertEquals(3, peakActive.value)
            assertEquals(0, active.value)
        } finally {
            harness.dispose()
        }
    }

    @Test
    fun fetchCharacterCastsFailureCancelsSiblingInFlightRequestsAndReturnsFailure() = runBlocking(Dispatchers.Default) {
        val siblingStarted = CompletableDeferred<Unit>()
        val siblingCancelled = CompletableDeferred<Unit>()

        val harness = createMonoHarness { _, offset, limit ->
            when (offset) {
                0 -> ComposePage(
                    result = (0 until limit).map { index -> castItem(index + 1L) },
                    limit = limit,
                    offset = 0,
                    total = 400,
                )
                100 -> {
                    siblingStarted.complete(Unit)
                    try {
                        delay(5_000L)
                        ComposePage(result = emptyList(), limit = limit, offset = 100, total = 400)
                    } catch (e: CancellationException) {
                        siblingCancelled.complete(Unit)
                        throw e
                    }
                }
                200 -> {
                    siblingStarted.await()
                    throw IllegalStateException("character casts page 2 failed")
                }
                else -> {
                    delay(5_000L)
                    ComposePage(result = emptyList(), limit = limit, offset = offset, total = 400)
                }
            }
        }
        try {
            val result = harness.repository.fetchCharacterCasts(789L)

            assertTrue(result.isFailure)
            val exception = assertIs<IllegalStateException>(result.exceptionOrNull())
            assertEquals("character casts page 2 failed", exception.message)
            siblingCancelled.await()
            assertTrue(siblingCancelled.isCompleted)
        } finally {
            harness.dispose()
        }
    }

    @Test
    fun fetchSubjectAllEpisodesExactMultipleIssuesSingleRequest() = runBlocking(Dispatchers.Default) {
        val requestedPages = mutableListOf<Pair<Int, Int>>()
        val harness = createSubjectHarness { subjectId, type, offset, limit ->
            assertEquals(321L, subjectId)
            assertEquals(EpisodeType.TYPE_MAIN, type)
            requestedPages += offset to limit
            val end = minOf(offset + limit, 1000)
            ComposePage(
                result = (offset until end).map { index -> episodeItem(index + 1L) },
                limit = limit,
                offset = offset,
                total = 1000,
            )
        }
        try {
            val result = harness.repository.fetchSubjectAllEpisodes(
                subjectId = 321L,
                type = EpisodeType.TYPE_MAIN,
            ).getOrThrow()

            assertEquals(1000, result.size)
            assertEquals((1L..1000L).toList(), result.map { it.id })
            assertEquals(listOf(0 to 1000), requestedPages)
        } finally {
            harness.dispose()
        }
    }

    @Test
    fun fetchSubjectAllEpisodesMultiPageRunsConcurrentlyWithCapThreeAndPreservesOffsetOrder() = runBlocking(Dispatchers.Default) {
        val total = 5000
        val active = atomic(0)
        val peakActive = atomic(0)
        val mutex = Mutex()
        val requestedOffsets = mutableListOf<Int>()

        val harness = createSubjectHarness { subjectId, type, offset, limit ->
            assertEquals(654L, subjectId)
            assertEquals(null, type)
            assertEquals(1000, limit)
            mutex.withLock {
                requestedOffsets += offset
            }
            val current = active.incrementAndGet()
            recordPeak(peakActive, current)
            try {
                when (offset) {
                    1000 -> delay(80L)
                    2000 -> delay(60L)
                    3000 -> delay(40L)
                    4000 -> delay(10L)
                }
                val end = minOf(offset + limit, total)
                ComposePage(
                    result = (offset until end).map { index -> episodeItem(index + 1L) },
                    limit = limit,
                    offset = offset,
                    total = total,
                )
            } finally {
                active.decrementAndGet()
            }
        }
        try {
            val result = harness.repository.fetchSubjectAllEpisodes(
                subjectId = 654L,
                type = null,
            ).getOrThrow()

            assertEquals((1L..total.toLong()).toList(), result.map { it.id })
            assertEquals(setOf(0, 1000, 2000, 3000, 4000), requestedOffsets.toSet())
            assertEquals(5, requestedOffsets.size)
            assertEquals(3, peakActive.value)
            assertEquals(0, active.value)
        } finally {
            harness.dispose()
        }
    }

    @Test
    fun fetchSubjectAllEpisodesFailureCancelsSiblingInFlightRequestsAndReturnsFailure() = runBlocking(Dispatchers.Default) {
        val siblingStarted = CompletableDeferred<Unit>()
        val siblingCancelled = CompletableDeferred<Unit>()

        val harness = createSubjectHarness { _, _, offset, limit ->
            when (offset) {
                0 -> ComposePage(
                    result = (0 until limit).map { index -> episodeItem(index + 1L) },
                    limit = limit,
                    offset = 0,
                    total = 4000,
                )
                1000 -> {
                    siblingStarted.complete(Unit)
                    try {
                        delay(5_000L)
                        ComposePage(result = emptyList(), limit = limit, offset = 1000, total = 4000)
                    } catch (e: CancellationException) {
                        siblingCancelled.complete(Unit)
                        throw e
                    }
                }
                2000 -> {
                    siblingStarted.await()
                    throw IllegalStateException("subject episodes page 2 failed")
                }
                else -> {
                    delay(5_000L)
                    ComposePage(result = emptyList(), limit = limit, offset = offset, total = 4000)
                }
            }
        }
        try {
            val result = harness.repository.fetchSubjectAllEpisodes(subjectId = 987L, type = null)

            assertTrue(result.isFailure)
            val exception = assertIs<IllegalStateException>(result.exceptionOrNull())
            assertEquals("subject episodes page 2 failed", exception.message)
            siblingCancelled.await()
            assertTrue(siblingCancelled.isCompleted)
        } finally {
            harness.dispose()
        }
    }

    private fun createMonoHarness(
        characterCastsPageFetcher: suspend (characterId: Long, offset: Int, limit: Int) -> ComposePage<ComposeMonoInfo>,
    ): RepositoryHarness<MonoRepositoryImpl> {
        val deps = createDependencies()
        val repository = MonoRepositoryImpl(
            client = deps.apiClient,
            pagingConfig = createPagingConfig(20),
            monoParser = MonoParser(),
            userManager = deps.userManager,
            multiLevelCache = deps.multiLevelCache,
            characterCastsPageFetcher = characterCastsPageFetcher,
        )
        return RepositoryHarness(repository = repository, userManager = deps.userManager)
    }

    private fun createSubjectHarness(
        subjectEpisodesPageFetcher: suspend (
            subjectId: Long,
            type: Int?,
            offset: Int,
            limit: Int,
        ) -> ComposePage<ComposeEpisode>,
    ): RepositoryHarness<SubjectRepositoryImpl> {
        val deps = createDependencies()
        val repository = SubjectRepositoryImpl(
            client = deps.apiClient,
            pagingConfig = createPagingConfig(20),
            subjectParser = SubjectParser(),
            databaseRepository = deps.databaseRepository,
            userManager = deps.userManager,
            multiLevelCache = deps.multiLevelCache,
            subjectEpisodesPageFetcher = subjectEpisodesPageFetcher,
        )
        return RepositoryHarness(repository = repository, userManager = deps.userManager)
    }

    private fun createDependencies(): SharedDependencies {
        val memoryCache = MemoryLruCache(
            maxEntries = 32,
            maxBytes = 1024L * 1024L,
        )
        val diskCache = OkioDiskCacheStore(
            fileSystem = FileSystem.SYSTEM,
            directory = testDir,
            indexStore = FakeCacheIndexStore(),
            maxBytes = 2L * 1024L * 1024L,
            maxEntries = 64,
            maxEntryBytes = 1024L * 1024L,
            ioDispatcher = Dispatchers.Default,
        )
        val multiLevelCache = MultiLevelCacheImpl(
            memoryCache = memoryCache,
            diskCache = diskCache,
            backgroundScope = backgroundScope,
            ioDispatcher = Dispatchers.Default,
        )
        val databaseRepository = InMemoryDatabaseRepository()
        val preferenceStore = PreferenceStore(InMemoryCacheRepository(), databaseRepository)
        val userManager = UserManager(
            userRepository = object : StubUserRepository() {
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
        return SharedDependencies(
            apiClient = apiClient,
            databaseRepository = databaseRepository,
            userManager = userManager,
            multiLevelCache = multiLevelCache,
        )
    }

    private fun castItem(id: Long): ComposeMonoInfo = ComposeMonoInfo(
        subject = ComposeSubject(id = id, name = "Subject $id"),
    )

    private fun episodeItem(id: Long): ComposeEpisode = ComposeEpisode(
        id = id,
        name = "Episode $id",
    )

    private fun recordPeak(peakActive: kotlinx.atomicfu.AtomicInt, current: Int) {
        while (true) {
            val prevPeak = peakActive.value
            if (current <= prevPeak || peakActive.compareAndSet(prevPeak, current)) {
                break
            }
        }
    }

    private class SharedDependencies(
        val apiClient: ApiClient,
        val databaseRepository: InMemoryDatabaseRepository,
        val userManager: UserManager,
        val multiLevelCache: MultiLevelCacheImpl,
    )

    private class RepositoryHarness<T>(
        val repository: T,
        private val userManager: UserManager,
    ) {
        fun dispose() {
            userManager.cancel()
        }
    }

    private companion object {
        val dirCounter = atomic(0)
    }
}
