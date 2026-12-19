package top.xihale.bangumi.mini.shared.data.cache

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import top.xihale.bangumi.mini.shared.core.types.cache.CacheLayer
import top.xihale.bangumi.mini.shared.data.repository.datasource.store.MemoryPagingStore
import top.xihale.bangumi.mini.shared.data.repository.datasource.store.PageResult
import top.xihale.bangumi.mini.shared.data.repository.datasource.store.PagingCacheAdapter
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * [ListRefreshDebouncer] 与 [MemoryPagingStore] 首屏缓存及后台静默刷新单元测试。
 */
class PagingCacheTest {

    private lateinit var scope: CoroutineScope
    private var now: Long = 100_000L

    @BeforeTest
    fun setUp() {
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        now = 100_000L
    }

    @AfterTest
    fun tearDown() {
        scope.cancel()
    }

    private data class FakeItem(val id: Long, val title: String)

    private class FakePagingCacheAdapter(
        override val cacheKey: String,
        override val backgroundScope: CoroutineScope,
        override val maxCachedItems: Int = 40,
        override val debounceMs: Long = 60_000L,
        override val failureBackoffMs: Long = 10_000L,
        var stored: CacheResult<PagingCacheSnapshot<FakeItem>>? = null,
    ) : PagingCacheAdapter<FakeItem> {
        var writeCount = 0
        var removeCount = 0

        override suspend fun read(): CacheResult<PagingCacheSnapshot<FakeItem>>? = stored

        override suspend fun write(snapshot: PagingCacheSnapshot<FakeItem>) {
            writeCount += 1
            stored = CacheResult(
                data = snapshot,
                layer = CacheLayer.DISK,
                createdAt = 100_000L,
            )
        }

        override suspend fun remove() {
            removeCount += 1
            stored = null
        }

        override fun resolveNextCursor(
            loadedCount: Int,
            savedCount: Int,
            originalNextCursor: Int?,
        ): Int? = if (savedCount < loadedCount) savedCount else originalNextCursor
    }

    private suspend fun waitUntil(timeoutMs: Long = 2_000L, predicate: () -> Boolean) {
        var elapsed = 0L
        while (!predicate() && elapsed < timeoutMs) {
            delay(10L)
            elapsed += 10L
        }
    }

    @Test
    fun debouncerRespectsCooldownInFlightAndFailureBackoff() {
        val debouncer = ListRefreshDebouncer()
        val key = "subject:my_collection:test"

        // 首次允许
        assertTrue(debouncer.tryAcquire(key, cachedCreatedAt = 0L, now = 10_000L, debounceMs = 60_000L, failureBackoffMs = 10_000L))
        // 执行中不允许重复触发
        assertFalse(debouncer.tryAcquire(key, cachedCreatedAt = 0L, now = 11_000L, debounceMs = 60_000L, failureBackoffMs = 10_000L))

        // 失败退避 10s
        debouncer.markFailure(key, now = 12_000L)
        assertFalse(debouncer.tryAcquire(key, cachedCreatedAt = 0L, now = 20_000L, debounceMs = 60_000L, failureBackoffMs = 10_000L))
        assertTrue(debouncer.tryAcquire(key, cachedCreatedAt = 0L, now = 22_000L, debounceMs = 60_000L, failureBackoffMs = 10_000L))

        // 成功后冷却 60s
        debouncer.markSuccess(key, now = 23_000L)
        assertFalse(debouncer.tryAcquire(key, cachedCreatedAt = 0L, now = 80_000L, debounceMs = 60_000L, failureBackoffMs = 10_000L))
        assertTrue(debouncer.tryAcquire(key, cachedCreatedAt = 0L, now = 83_000L, debounceMs = 60_000L, failureBackoffMs = 10_000L))

        // 跨进程场景：沿用磁盘缓存 createdAt 冷却
        debouncer.clear()
        assertFalse(debouncer.tryAcquire(key, cachedCreatedAt = 50_000L, now = 80_000L, debounceMs = 60_000L, failureBackoffMs = 10_000L))
        assertTrue(debouncer.tryAcquire(key, cachedCreatedAt = 50_000L, now = 110_000L, debounceMs = 60_000L, failureBackoffMs = 10_000L))
    }

    @Test
    fun cacheHitReturnsImmediatelyAndUpdatesOnlyWhenDataChanges() = runBlocking {
        val debouncer = ListRefreshDebouncer()
        val initialCached = listOf(FakeItem(1, "Old 1"), FakeItem(2, "Old 2"))
        val adapter = FakePagingCacheAdapter(
            cacheKey = "list:test",
            backgroundScope = scope,
            debounceMs = 60_000L,
            stored = CacheResult(
                data = PagingCacheSnapshot(items = initialCached, nextCursor = null, endReached = true),
                layer = CacheLayer.DISK,
                createdAt = now - 120_000L,
            ),
        )
        var networkCalls = 0
        val refreshDone = CompletableDeferred<Unit>()
        val freshItems = listOf(FakeItem(1, "New 1"), FakeItem(2, "Old 2"), FakeItem(3, "New 3"))

        val store = MemoryPagingStore(
            idSelector = { it.id },
            cacheAdapter = adapter,
            debouncer = debouncer,
            nowMillis = { now },
            onLoadData = {
                networkCalls += 1
                val result = PageResult(data = freshItems, nextCursor = null)
                refreshDone.complete(Unit)
                result
            },
        )

        val source = store.createPagingSource()
        var invalidated = false
        source.registerInvalidatedCallback { invalidated = true }

        // 首次加载应立即返回缓存
        val firstLoad = store.loadRefresh(loadSize = 20)
        assertEquals(initialCached, firstLoad.data)

        // 等待后台静默刷新完成
        refreshDone.await()
        waitUntil { invalidated && adapter.writeCount == 1 }

        assertEquals(1, networkCalls)
        assertTrue(invalidated)
        assertEquals(1, adapter.writeCount)
        assertEquals(freshItems, adapter.stored?.data?.items)

        // 内部失效后重读应返回新数据且不再触发防抖期内的网络请求
        val secondLoad = store.loadRefresh(loadSize = 20)
        assertEquals(freshItems, secondLoad.data)
        assertEquals(1, networkCalls)
    }

    @Test
    fun identicalBackgroundRefreshSkipsInvalidationAndDiskWrite() = runBlocking {
        val debouncer = ListRefreshDebouncer()
        val cachedItems = listOf(FakeItem(1, "Same 1"), FakeItem(2, "Same 2"))
        val adapter = FakePagingCacheAdapter(
            cacheKey = "list:same",
            backgroundScope = scope,
            debounceMs = 60_000L,
            stored = CacheResult(
                data = PagingCacheSnapshot(items = cachedItems, nextCursor = null, endReached = true),
                layer = CacheLayer.DISK,
                createdAt = now - 120_000L,
            ),
        )
        var networkCalls = 0
        val refreshDone = CompletableDeferred<Unit>()
        val store = MemoryPagingStore(
            idSelector = { it.id },
            cacheAdapter = adapter,
            debouncer = debouncer,
            nowMillis = { now },
            onLoadData = {
                networkCalls += 1
                val result = PageResult(data = cachedItems, nextCursor = null)
                refreshDone.complete(Unit)
                result
            },
        )

        val source = store.createPagingSource()
        var invalidated = false
        source.registerInvalidatedCallback { invalidated = true }

        val firstLoad = store.loadRefresh(loadSize = 20)
        assertEquals(cachedItems, firstLoad.data)

        refreshDone.await()
        delay(50L)

        assertEquals(1, networkCalls)
        assertFalse(invalidated)
        assertEquals(0, adapter.writeCount)
        // 已记录成功时间，短期内不会重复刷新
        assertFalse(debouncer.tryAcquire("list:same", cachedCreatedAt = 0L, now = now + 5_000L))
    }

    @Test
    fun backgroundRefreshRespectsDebounceWindow() = runBlocking {
        val debouncer = ListRefreshDebouncer()
        val cachedItems = listOf(FakeItem(1, "Fresh"))
        val adapter = FakePagingCacheAdapter(
            cacheKey = "list:fresh",
            backgroundScope = scope,
            debounceMs = 60_000L,
            stored = CacheResult(
                data = PagingCacheSnapshot(items = cachedItems, nextCursor = null, endReached = true),
                layer = CacheLayer.DISK,
                createdAt = now - 10_000L,
            ),
        )
        var networkCalls = 0
        val store = MemoryPagingStore(
            idSelector = { it.id },
            cacheAdapter = adapter,
            debouncer = debouncer,
            nowMillis = { now },
            onLoadData = {
                networkCalls += 1
                PageResult(data = cachedItems, nextCursor = null)
            },
        )

        val loaded = store.loadRefresh(loadSize = 20)
        delay(50L)

        assertEquals(cachedItems, loaded.data)
        assertEquals(0, networkCalls)
    }

    @Test
    fun staleBackgroundRefreshIsDiscardedAfterManualRefresh() = runBlocking {
        val debouncer = ListRefreshDebouncer()
        val cachedItems = listOf(FakeItem(1, "Cached"))
        val adapter = FakePagingCacheAdapter(
            cacheKey = "list:race",
            backgroundScope = scope,
            debounceMs = 60_000L,
            stored = CacheResult(
                data = PagingCacheSnapshot(items = cachedItems, nextCursor = null, endReached = true),
                layer = CacheLayer.DISK,
                createdAt = now - 120_000L,
            ),
        )
        val bgStarted = CompletableDeferred<Unit>()
        val releaseBg = CompletableDeferred<Unit>()
        var callCount = 0

        val store = MemoryPagingStore(
            idSelector = { it.id },
            cacheAdapter = adapter,
            debouncer = debouncer,
            nowMillis = { now },
            onLoadData = {
                callCount += 1
                if (callCount == 1) {
                    bgStarted.complete(Unit)
                    releaseBg.await()
                    PageResult(data = listOf(FakeItem(1, "Stale BG")), nextCursor = null)
                } else {
                    PageResult(data = listOf(FakeItem(1, "Manual Fresh")), nextCursor = null)
                }
            },
        )

        val initial = store.loadRefresh(loadSize = 20)
        assertEquals(listOf(FakeItem(1, "Cached")), initial.data)
        bgStarted.await()

        // 用户手动下拉刷新，应绕过缓存直接拉取最新数据
        store.refresh()
        val manual = store.loadRefresh(loadSize = 20)
        assertEquals(listOf(FakeItem(1, "Manual Fresh")), manual.data)

        // 释放旧后台请求，不应覆盖手动刷新的结果
        releaseBg.complete(Unit)
        delay(50L)

        val afterBg = store.loadRefresh(loadSize = 20)
        assertEquals(listOf(FakeItem(1, "Manual Fresh")), afterBg.data)
        waitUntil { adapter.stored?.data?.items == listOf(FakeItem(1, "Manual Fresh")) }
        assertEquals(listOf(FakeItem(1, "Manual Fresh")), adapter.stored?.data?.items)
    }

    @Test
    fun firstPageSnapshotCapsItemsAndEmptyResultRemovesCache() = runBlocking {
        val debouncer = ListRefreshDebouncer()
        val adapter = FakePagingCacheAdapter(
            cacheKey = "list:cap",
            backgroundScope = scope,
            maxCachedItems = 2,
        )
        var returnEmpty = false
        val store = MemoryPagingStore(
            idSelector = { it.id },
            cacheAdapter = adapter,
            debouncer = debouncer,
            nowMillis = { now },
            onLoadData = {
                if (returnEmpty) {
                    PageResult(data = emptyList(), nextCursor = null)
                } else {
                    PageResult(
                        data = listOf(FakeItem(1, "A"), FakeItem(2, "B"), FakeItem(3, "C")),
                        nextCursor = 3,
                    )
                }
            },
        )

        store.loadRefresh(loadSize = 3)
        waitUntil { adapter.writeCount == 1 }
        val saved = adapter.stored?.data
        assertNotNull(saved)
        assertEquals(2, saved.items.size)
        assertEquals(2, saved.nextCursor)
        assertFalse(saved.endReached)

        returnEmpty = true
        store.refresh()
        store.loadRefresh(loadSize = 3)
        waitUntil { adapter.removeCount == 1 }
        assertNull(adapter.stored)
    }
}
