package top.xihale.bangumi.mini.shared.data.repository.impl

import kotlinx.atomicfu.AtomicInt
import kotlinx.atomicfu.atomic
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.data.api.client.ApiClient
import top.xihale.bangumi.mini.shared.data.api.client.cookie.ApiCookiesStorage
import top.xihale.bangumi.mini.shared.data.manager.app.PreferenceStore
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposePage
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.test.fixtures.InMemoryCacheRepository
import top.xihale.bangumi.mini.shared.test.fixtures.InMemoryDatabaseRepository
import top.xihale.bangumi.mini.shared.test.fixtures.StubSubjectRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.measureTime

/**
 * [CollectionRepositoryImpl.fetchMyDoingGameCollections] 并发分页拉取与边界行为单元测试。
 */
class CollectionRepositoryDoingGamePaginationTest {

    @Test
    fun fetchMyDoingGameCollectionsRunsConcurrentlyWithCapThreeAndPreservesOffsetOrder() = runBlocking(Dispatchers.Default) {
        val total = 500
        val active = atomic(0)
        val peakActive = atomic(0)
        val mutex = Mutex()
        val requestedOffsets = mutableListOf<Int>()

        val repository = createRepository { offset, limit ->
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
                Result.success(
                    ComposePage(
                        result = (offset until end).map { index -> gameSubject(index + 1L) },
                        limit = limit,
                        offset = offset,
                        total = total,
                    ),
                )
            } finally {
                active.decrementAndGet()
            }
        }

        val result = repository.fetchMyDoingGameCollections().getOrThrow()

        assertEquals((1L..total.toLong()).toList(), result.map { it.id })
        assertEquals(setOf(0, 100, 200, 300, 400), requestedOffsets.toSet())
        assertEquals(5, requestedOffsets.size)
        assertEquals(3, peakActive.value)
        assertEquals(0, active.value)
    }

    @Test
    fun fetchMyDoingGameCollectionsEnforcesSafeMaxItems() = runBlocking(Dispatchers.Default) {
        val mutex = Mutex()
        val requestedPages = mutableListOf<Pair<Int, Int>>()

        val repository = createRepository { offset, limit ->
            mutex.withLock {
                requestedPages += offset to limit
            }
            val end = minOf(offset + limit, 500)
            Result.success(
                ComposePage(
                    result = (offset until end).map { index -> gameSubject(index + 1L) },
                    limit = limit,
                    offset = offset,
                    total = 500,
                ),
            )
        }

        val result = repository.fetchMyDoingGameCollections(pageSize = 100, maxItems = 250).getOrThrow()

        assertEquals(250, result.size)
        assertEquals((1L..250L).toList(), result.map { it.id })
        assertEquals(setOf(0 to 100, 100 to 100, 200 to 50), requestedPages.toSet())
        assertEquals(3, requestedPages.size)
    }

    @Test
    fun fetchMyDoingGameCollectionsDeduplicatesPositiveSubjectIds() = runBlocking(Dispatchers.Default) {
        val repository = createRepository { offset, limit ->
            val items = when (offset) {
                0 -> listOf(gameSubject(1L), gameSubject(2L), gameSubject(0L), gameSubject(2L))
                4 -> listOf(gameSubject(2L), gameSubject(3L), gameSubject(0L), gameSubject(4L))
                else -> emptyList()
            }
            Result.success(
                ComposePage(
                    result = items,
                    limit = limit,
                    offset = offset,
                    total = 8,
                ),
            )
        }

        val result = repository.fetchMyDoingGameCollections(pageSize = 4, maxItems = 10).getOrThrow()

        assertEquals(listOf(1L, 2L, 0L, 3L, 0L, 4L), result.map { it.id })
    }

    @Test
    fun fetchMyDoingGameCollectionsExitsEarlyOnEmptyOrShortFirstPage() = runBlocking(Dispatchers.Default) {
        val emptyCalls = atomic(0)
        val emptyRepo = createRepository { offset, limit ->
            emptyCalls.incrementAndGet()
            Result.success(ComposePage(result = emptyList(), limit = limit, offset = offset, total = 200))
        }
        assertEquals(emptyList(), emptyRepo.fetchMyDoingGameCollections().getOrThrow())
        assertEquals(1, emptyCalls.value)

        val shortCalls = atomic(0)
        val shortRepo = createRepository { offset, limit ->
            shortCalls.incrementAndGet()
            Result.success(
                ComposePage(
                    result = (1L..35L).map { gameSubject(it) },
                    limit = limit,
                    offset = offset,
                    total = 200,
                ),
            )
        }
        val shortResult = shortRepo.fetchMyDoingGameCollections(pageSize = 100, maxItems = 500).getOrThrow()
        assertEquals((1L..35L).toList(), shortResult.map { it.id })
        assertEquals(1, shortCalls.value)
    }

    @Test
    fun fetchMyDoingGameCollectionsPropagatesFailureAndCancelsSiblingRequests() = runBlocking(Dispatchers.Default) {
        val siblingStarted = CompletableDeferred<Unit>()
        val siblingCancelled = CompletableDeferred<Unit>()

        val repository = createRepository { offset, limit ->
            when (offset) {
                0 -> Result.success(
                    ComposePage(
                        result = (1L..100L).map { gameSubject(it) },
                        limit = limit,
                        offset = 0,
                        total = 400,
                    ),
                )
                100 -> {
                    siblingStarted.complete(Unit)
                    try {
                        delay(5_000L)
                        Result.success(ComposePage(result = emptyList(), limit = limit, offset = 100, total = 400))
                    } catch (e: CancellationException) {
                        siblingCancelled.complete(Unit)
                        throw e
                    }
                }
                200 -> {
                    siblingStarted.await()
                    Result.failure(IllegalStateException("doing games page 2 failed"))
                }
                else -> {
                    delay(5_000L)
                    Result.success(ComposePage(result = emptyList(), limit = limit, offset = offset, total = 400))
                }
            }
        }

        val result = repository.fetchMyDoingGameCollections()

        assertTrue(result.isFailure)
        val exception = assertIs<IllegalStateException>(result.exceptionOrNull())
        assertEquals("doing games page 2 failed", exception.message)
        siblingCancelled.await()
        assertTrue(siblingCancelled.isCompleted)
    }

    @Test
    fun fetchMyDoingGameCollectionsFivePageParallelTimingBeatsSerial() = runBlocking(Dispatchers.Default) {
        val pageDelayMs = 50L
        val total = 500
        val repository = createRepository { offset, limit ->
            delay(pageDelayMs)
            val end = minOf(offset + limit, total)
            Result.success(
                ComposePage(
                    result = (offset until end).map { index -> gameSubject(index + 1L) },
                    limit = limit,
                    offset = offset,
                    total = total,
                ),
            )
        }

        var result: List<ComposeSubject> = emptyList()
        val elapsed = measureTime {
            result = repository.fetchMyDoingGameCollections().getOrThrow()
        }

        assertEquals(total, result.size)
        assertEquals((1L..total.toLong()).toList(), result.map { it.id })
        // 5 页串行至少需要 250ms；Semaphore(3) 仅需 3 轮（约 150ms）
        assertTrue(
            elapsed < 220.milliseconds,
            "Expected parallel 5-page doing-game fetch to complete significantly faster than 250ms serial execution, but took $elapsed",
        )
    }

    private fun createRepository(
        pageFetcher: suspend (offset: Int, limit: Int) -> Result<ComposePage<ComposeSubject>>,
    ): CollectionRepositoryImpl {
        val databaseRepository = InMemoryDatabaseRepository()
        val preferenceStore = PreferenceStore(InMemoryCacheRepository(), databaseRepository)
        val apiClient = ApiClient(
            cookieStorage = ApiCookiesStorage(),
            preferenceStore = preferenceStore,
        )
        return CollectionRepositoryImpl(
            client = apiClient,
            subjectRepository = StubSubjectRepository(),
            preferenceStore = preferenceStore,
            doingGameCollectionPageFetcher = pageFetcher,
        )
    }

    private fun gameSubject(id: Long): ComposeSubject = ComposeSubject(
        id = id,
        type = SubjectType.GAME,
        name = "Game $id",
    )

    private fun recordPeak(peakActive: AtomicInt, current: Int) {
        while (true) {
            val prevPeak = peakActive.value
            if (current <= prevPeak || peakActive.compareAndSet(prevPeak, current)) {
                break
            }
        }
    }
}
