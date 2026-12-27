package top.xihale.bangumi.mini.shared.data.repository.datasource.store

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import top.xihale.bangumi.mini.shared.core.types.cache.CacheLayer
import top.xihale.bangumi.mini.shared.data.cache.CacheResult
import top.xihale.bangumi.mini.shared.data.cache.ListRefreshDebouncer
import top.xihale.bangumi.mini.shared.data.cache.PagingCacheSnapshot
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

/**
 * [MemoryPagingStore] 锁拆分后的并发、竞态与低延迟回归测试。
 */
class MemoryPagingStoreConcurrencyTest {

    private lateinit var scope: CoroutineScope

    @BeforeTest
    fun setUp() {
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }

    @AfterTest
    fun tearDown() {
        scope.cancel()
    }

    private data class TestItem(val id: Long, val title: String)

    @Test
    fun mutationsAndLoadRefreshCompleteWhileNetworkAppendIsBlocked() = runBlocking {
        val appendStarted = CompletableDeferred<Unit>()
        val releaseAppend = CompletableDeferred<Unit>()

        val store = MemoryPagingStore<TestItem, Long>(
            idSelector = { it.id },
            onLoadData = { cursor ->
                if (cursor == null) {
                    PageResult(
                        data = listOf(TestItem(1, "Item 1"), TestItem(2, "Item 2")),
                        nextCursor = 2,
                    )
                } else {
                    appendStarted.complete(Unit)
                    releaseAppend.await()
                    PageResult(
                        data = listOf(TestItem(3, "Item 3"), TestItem(4, "Item 4")),
                        nextCursor = null,
                    )
                }
            },
        )

        val initial = store.loadRefresh(loadSize = 2)
        assertEquals(listOf(TestItem(1, "Item 1"), TestItem(2, "Item 2")), initial.data)

        val appendJob = async(Dispatchers.Default) {
            store.load(offset = 2, loadSize = 2)
        }
        appendStarted.await()

        val replaced = withTimeout(500L) {
            store.replaceById(1L, TestItem(1, "Item 1 Replaced"))
        }
        assertTrue(replaced)

        val removed = withTimeout(500L) {
            store.removeById(2L)
        }
        assertTrue(removed)

        val refreshSnapshot = withTimeout(500L) {
            store.loadRefresh(loadSize = 2)
        }
        assertEquals(listOf(TestItem(1, "Item 1 Replaced")), refreshSnapshot.data)
        assertFalse(releaseAppend.isCompleted)
        assertFalse(appendJob.isCompleted)

        releaseAppend.complete(Unit)
        appendJob.await()

        val afterAppend = store.loadRefresh(loadSize = 2)
        assertEquals(
            listOf(
                TestItem(1, "Item 1 Replaced"),
                TestItem(3, "Item 3"),
                TestItem(4, "Item 4"),
            ),
            afterAppend.data,
        )
    }

    @Test
    fun mutationsCompleteWhileDiskCacheReadIsBlocked() = runBlocking {
        val readStarted = CompletableDeferred<Unit>()
        val releaseRead = CompletableDeferred<Unit>()

        val adapter = object : PagingCacheAdapter<TestItem> {
            override val cacheKey: String = "concurrency:disk_read"
            override val backgroundScope: CoroutineScope = scope
            override val debounceMs: Long = 60_000L

            override suspend fun read(): CacheResult<PagingCacheSnapshot<TestItem>> {
                readStarted.complete(Unit)
                releaseRead.await()
                return CacheResult(
                    data = PagingCacheSnapshot(
                        items = listOf(TestItem(1, "Cached 1"), TestItem(2, "Cached 2")),
                        nextCursor = null,
                        endReached = true,
                    ),
                    layer = CacheLayer.DISK,
                    createdAt = 100_000L,
                )
            }

            override suspend fun write(snapshot: PagingCacheSnapshot<TestItem>) = Unit
            override suspend fun remove() = Unit
        }

        val store = MemoryPagingStore(
            idSelector = { it.id },
            cacheAdapter = adapter,
            debouncer = ListRefreshDebouncer(),
            nowMillis = { 100_000L },
            onLoadData = { PageResult(data = emptyList(), nextCursor = null) },
        )

        val loadJob = async(Dispatchers.Default) {
            store.loadRefresh(loadSize = 20)
        }
        readStarted.await()

        val updated = withTimeout(500L) {
            store.updateById(1L) { it.copy(title = "Updated") }
        }
        assertFalse(updated)

        val removed = withTimeout(500L) {
            store.removeById(1L)
        }
        assertTrue(removed)
        assertFalse(loadJob.isCompleted)

        releaseRead.complete(Unit)
        val loaded = loadJob.await()
        assertEquals(listOf(TestItem(2, "Cached 2")), loaded.data)
    }

    @Test
    fun refreshDuringInFlightLoadDiscardsStalePage() = runBlocking {
        val appendStarted = CompletableDeferred<Unit>()
        val releaseStaleAppend = CompletableDeferred<Unit>()
        var firstPageCalls = 0

        val store = MemoryPagingStore<TestItem, Long>(
            idSelector = { it.id },
            onLoadData = { cursor ->
                if (cursor == null) {
                    firstPageCalls += 1
                    if (firstPageCalls == 1) {
                        PageResult(
                            data = listOf(TestItem(1, "Old 1"), TestItem(2, "Old 2")),
                            nextCursor = 2,
                        )
                    } else {
                        PageResult(
                            data = listOf(TestItem(10, "Fresh 10"), TestItem(11, "Fresh 11")),
                            nextCursor = null,
                        )
                    }
                } else {
                    appendStarted.complete(Unit)
                    releaseStaleAppend.await()
                    PageResult(
                        data = listOf(TestItem(3, "Stale 3"), TestItem(4, "Stale 4")),
                        nextCursor = 4,
                    )
                }
            },
        )

        val initial = store.loadRefresh(loadSize = 2)
        assertEquals(listOf(TestItem(1, "Old 1"), TestItem(2, "Old 2")), initial.data)

        val staleAppendJob = async(Dispatchers.Default) {
            store.load(offset = 2, loadSize = 2)
        }
        appendStarted.await()

        // 触发手动刷新后启动新首屏加载，再放行旧分页响应
        store.refresh()
        val refreshJob = async(Dispatchers.Default) {
            store.loadRefresh(loadSize = 2)
        }

        releaseStaleAppend.complete(Unit)
        staleAppendJob.await()
        val refreshed = refreshJob.await()

        assertEquals(listOf(TestItem(10, "Fresh 10"), TestItem(11, "Fresh 11")), refreshed.data)
        val finalSnapshot = store.loadRefresh(loadSize = 2)
        assertEquals(listOf(TestItem(10, "Fresh 10"), TestItem(11, "Fresh 11")), finalSnapshot.data)
    }

    @Test
    fun updateByIdDuringInFlightAppendSurvivesOverlappingAndAppendedCommit() = runBlocking {
        val appendStarted = CompletableDeferred<Unit>()
        val releaseAppend = CompletableDeferred<Unit>()

        val store = MemoryPagingStore<TestItem, Long>(
            idSelector = { it.id },
            onLoadData = { cursor ->
                if (cursor == null) {
                    PageResult(
                        data = listOf(TestItem(1, "Item 1"), TestItem(2, "Item 2")),
                        nextCursor = 2,
                    )
                } else {
                    appendStarted.complete(Unit)
                    releaseAppend.await()
                    // 返回包含重叠 ID=2 的旧服务端数据以及新条目 ID=3
                    PageResult(
                        data = listOf(TestItem(2, "Item 2 Stale Server"), TestItem(3, "Item 3")),
                        nextCursor = null,
                    )
                }
            },
        )

        store.loadRefresh(loadSize = 2)

        val appendJob = async(Dispatchers.Default) {
            store.load(offset = 2, loadSize = 2)
        }
        appendStarted.await()

        val updated = store.updateById(2L) { it.copy(title = "Item 2 Local Edit") }
        assertTrue(updated)

        releaseAppend.complete(Unit)
        appendJob.await()

        val afterCommit = store.loadRefresh(loadSize = 2)
        assertEquals(
            listOf(
                TestItem(1, "Item 1"),
                TestItem(2, "Item 2 Local Edit"),
                TestItem(3, "Item 3"),
            ),
            afterCommit.data,
        )
    }

    @Test
    fun mutationLatencyDuring300MsPageFetchRemainsUnder5Ms() = runBlocking {
        val appendStarted = CompletableDeferred<Unit>()

        val store = MemoryPagingStore<TestItem, Long>(
            idSelector = { it.id },
            onLoadData = { cursor ->
                if (cursor == null) {
                    PageResult(
                        data = listOf(TestItem(1, "Item 1"), TestItem(2, "Item 2")),
                        nextCursor = 2,
                    )
                } else {
                    appendStarted.complete(Unit)
                    delay(300L)
                    PageResult(
                        data = listOf(TestItem(3, "Item 3"), TestItem(4, "Item 4")),
                        nextCursor = null,
                    )
                }
            },
        )

        store.loadRefresh(loadSize = 2)
        // 预热一次本地变更路径，避免 JVM 首次解释执行干扰延迟统计
        assertTrue(store.updateById(1L) { it.copy(title = "Warmup") })

        val appendJob = launch(Dispatchers.Default) {
            store.load(offset = 2, loadSize = 2)
        }
        appendStarted.await()

        val mark = TimeSource.Monotonic.markNow()
        val mutated = store.replaceById(1L, TestItem(1, "Fast Local Edit"))
        val elapsed = mark.elapsedNow()

        assertTrue(mutated)
        assertTrue(
            elapsed < 5.milliseconds,
            "Expected mutation latency < 5ms during 300ms page fetch, but was $elapsed",
        )
        assertFalse(appendJob.isCompleted)

        appendJob.join()
    }

    @Test
    fun backgroundRefreshDoesNotWaitOnBlockedForegroundAppend() = runBlocking {
        val appendStarted = CompletableDeferred<Unit>()
        val releaseAppend = CompletableDeferred<Unit>()
        val backgroundCommitted = CompletableDeferred<Unit>()
        val debouncer = ListRefreshDebouncer()
        val adapter = object : PagingCacheAdapter<TestItem> {
            override val cacheKey: String = "concurrency:bg_refresh"
            override val backgroundScope: CoroutineScope = scope
            override val debounceMs: Long = 60_000L

            override suspend fun read(): CacheResult<PagingCacheSnapshot<TestItem>> = CacheResult(
                data = PagingCacheSnapshot(
                    items = listOf(TestItem(1, "Cached 1"), TestItem(2, "Cached 2")),
                    nextCursor = 2,
                    endReached = false,
                ),
                layer = CacheLayer.DISK,
                createdAt = 10_000L,
            )

            override suspend fun write(snapshot: PagingCacheSnapshot<TestItem>) {
                backgroundCommitted.complete(Unit)
            }

            override suspend fun remove() = Unit
        }

        val store = MemoryPagingStore(
            idSelector = { it.id },
            cacheAdapter = adapter,
            debouncer = debouncer,
            nowMillis = { 200_000L },
            onLoadData = { cursor ->
                if (cursor == null) {
                    // 等待前台分页进入阻塞后再完成后台刷新，确保后台刷新不需要等待 loadMutex
                    appendStarted.await()
                    PageResult(
                        data = listOf(TestItem(1, "Fresh 1"), TestItem(2, "Fresh 2")),
                        nextCursor = 2,
                    )
                } else {
                    appendStarted.complete(Unit)
                    releaseAppend.await()
                    PageResult(
                        data = listOf(TestItem(3, "Page 2 Item 3")),
                        nextCursor = null,
                    )
                }
            },
        )

        val initial = store.loadRefresh(loadSize = 2)
        assertEquals(listOf(TestItem(1, "Cached 1"), TestItem(2, "Cached 2")), initial.data)

        val appendJob = async(Dispatchers.Default) {
            store.load(offset = 2, loadSize = 2)
        }
        appendStarted.await()

        withTimeout(1_000L) {
            backgroundCommitted.await()
        }
        assertFalse(appendJob.isCompleted)

        val midSnapshot = withTimeout(500L) {
            store.loadRefresh(loadSize = 2)
        }
        assertEquals(listOf(TestItem(1, "Fresh 1"), TestItem(2, "Fresh 2")), midSnapshot.data)

        releaseAppend.complete(Unit)
        appendJob.await()

        val finalSnapshot = store.loadRefresh(loadSize = 2)
        assertEquals(
            listOf(
                TestItem(1, "Fresh 1"),
                TestItem(2, "Fresh 2"),
                TestItem(3, "Page 2 Item 3"),
            ),
            finalSnapshot.data,
        )
    }
}
