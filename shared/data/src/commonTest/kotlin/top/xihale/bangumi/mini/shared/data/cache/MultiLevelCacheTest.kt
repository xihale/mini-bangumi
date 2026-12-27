package top.xihale.bangumi.mini.shared.data.cache

import top.xihale.bangumi.mini.shared.core.types.cache.CacheLayer
import top.xihale.bangumi.mini.shared.core.types.cache.CacheNamespace
import top.xihale.bangumi.mini.shared.core.types.cache.CachePolicy
import top.xihale.bangumi.mini.shared.core.types.cache.CacheScope
import kotlinx.atomicfu.atomic
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import okio.FileSystem
import okio.Path
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * [MultiLevelCacheImpl] 与 [OkioDiskCacheStore] 单元测试。
 */
class MultiLevelCacheTest {

    private lateinit var testDir: Path
    private lateinit var indexStore: FakeCacheIndexStore
    private lateinit var backgroundScope: CoroutineScope
    private var now: Long = 10_000L

    @BeforeTest
    fun setUp() {
        val dirName = "mini_bangumi_cache_test_${dirCounter.incrementAndGet()}"
        testDir = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / dirName
        FileSystem.SYSTEM.deleteRecursively(testDir)
        FileSystem.SYSTEM.createDirectories(testDir)
        indexStore = FakeCacheIndexStore()
        backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        now = 10_000L
    }

    @AfterTest
    fun tearDown() {
        backgroundScope.cancel()
        FileSystem.SYSTEM.deleteRecursively(testDir)
    }

    private fun createCache(
        l1MaxEntries: Int = 32,
        l1MaxBytes: Long = 64L * 1024,
        l2MaxBytes: Long = 128L * 1024,
        l2MaxEntries: Int = 64,
        maxEntryBytes: Long = 16L * 1024,
    ): Pair<MultiLevelCacheImpl, MemoryLruCache> {
        val memory = MemoryLruCache(
            maxEntries = l1MaxEntries,
            maxBytes = l1MaxBytes,
            nowMillis = { now },
        )
        val disk = OkioDiskCacheStore(
            fileSystem = FileSystem.SYSTEM,
            directory = testDir,
            indexStore = indexStore,
            maxBytes = l2MaxBytes,
            maxEntries = l2MaxEntries,
            maxEntryBytes = maxEntryBytes,
            ioDispatcher = Dispatchers.Default,
            nowMillis = { now },
        )
        val cache = MultiLevelCacheImpl(
            memoryCache = memory,
            diskCache = disk,
            backgroundScope = backgroundScope,
            ioDispatcher = Dispatchers.Default,
            nowMillis = { now },
        )
        return cache to memory
    }

    @Test
    fun cacheFirstPromotesDiskHitToMemory() = runBlocking {
        val (cache, memory) = createCache()
        val key = CacheKey.build(CacheNamespace.SUBJECT, 123)
        val options = CacheOptions(
            policy = CachePolicy.CACHE_FIRST,
            namespace = CacheNamespace.SUBJECT,
            ttlMs = 60_000L,
            staleTtlMs = 10_000L,
        )

        var fetchCount = 0
        val first = cache.getOrFetchJson(key, options) {
            fetchCount += 1
            SamplePayload(id = 123, title = "Bangumi")
        }
        assertEquals(CacheLayer.NETWORK, first.layer)
        assertEquals(1, fetchCount)

        // 清空 L1 模拟冷启动读 L2
        memory.clear()
        val second = cache.getOrFetchJson(key, options) {
            fetchCount += 1
            SamplePayload(id = 123, title = "ShouldNotFetch")
        }
        assertEquals(CacheLayer.DISK, second.layer)
        assertEquals("Bangumi", second.data.title)
        assertEquals(1, fetchCount)

        // 再次读取应直接命中已回填的 L1
        val third = cache.getOrFetchJson(key, options) {
            fetchCount += 1
            SamplePayload(id = 123, title = "ShouldNotFetch")
        }
        assertEquals(CacheLayer.MEMORY, third.layer)
        assertEquals(1, fetchCount)
    }

    @Test
    fun cacheOnlyThrowsOnMissAndNetworkOnlyBypassesCache() = runBlocking {
        val (cache, _) = createCache()
        val key = CacheKey.build(CacheNamespace.API, "missing")

        assertFailsWith<CacheMissException> {
            cache.getOrFetchJson<SamplePayload>(
                key = key,
                options = CacheOptions(policy = CachePolicy.CACHE_ONLY),
            ) {
                SamplePayload(1, "never")
            }
        }

        val networkOnlyOptions = CacheOptions(policy = CachePolicy.NETWORK_ONLY)
        val r1 = cache.getOrFetchJson(key, networkOnlyOptions) { SamplePayload(1, "v1") }
        val r2 = cache.getOrFetchJson(key, networkOnlyOptions) { SamplePayload(1, "v2") }
        assertEquals(CacheLayer.NETWORK, r1.layer)
        assertEquals(CacheLayer.NETWORK, r2.layer)
        assertEquals("v2", r2.data.title)
    }

    @Test
    fun networkFirstFallsBackToStaleCacheOnFailure() = runBlocking {
        val (cache, _) = createCache()
        val key = CacheKey.build(CacheNamespace.HOME, "banner")
        val options = CacheOptions(
            policy = CachePolicy.NETWORK_FIRST,
            namespace = CacheNamespace.HOME,
            ttlMs = 5_000L,
            staleTtlMs = 2_000L,
        )

        val initial = cache.getOrFetchJson(key, options) { SamplePayload(1, "cached") }
        assertEquals(CacheLayer.NETWORK, initial.layer)

        // 时间推进至已过期，但网络失败时仍应降级返回旧缓存并标记 isStale = true
        now += 10_000L
        val fallback = cache.getOrFetchJson<SamplePayload>(key, options) {
            throw RuntimeException("offline")
        }
        assertTrue(fallback.isStale)
        assertEquals("cached", fallback.data.title)
    }

    @Test
    fun staleWhileRevalidateReturnsStaleImmediatelyAndRefreshesInBackground() = runBlocking {
        val (cache, _) = createCache()
        val key = CacheKey.build(CacheNamespace.CALENDAR, "today")
        val options = CacheOptions(
            policy = CachePolicy.STALE_WHILE_REVALIDATE,
            namespace = CacheNamespace.CALENDAR,
            ttlMs = 60_000L,
            staleTtlMs = 5_000L,
        )

        cache.getOrFetchJson(key, options) { SamplePayload(1, "old") }
        now += 10_000L

        val refreshDone = CompletableDeferred<Unit>()
        val staleResult = cache.getOrFetchJson(key, options) {
            delay(30L)
            SamplePayload(1, "fresh").also { refreshDone.complete(Unit) }
        }
        assertTrue(staleResult.isStale)
        assertEquals("old", staleResult.data.title)

        refreshDone.await()
        delay(50L)

        val refreshed = cache.getJson<SamplePayload>(key, options)
        assertNotNull(refreshed)
        assertFalse(refreshed.isStale)
        assertEquals("fresh", refreshed.data.title)
        assertTrue(cache.stats().swrRefreshes >= 1L)
    }

    @Test
    fun schemaMismatchAndCorruptDiskPayloadAutoClean() = runBlocking {
        val (cache, memory) = createCache()
        val key = CacheKey.build(CacheNamespace.SUBJECT, 999)
        val v1Options = CacheOptions(namespace = CacheNamespace.SUBJECT, schemaVersion = 1)
        val v2Options = CacheOptions(namespace = CacheNamespace.SUBJECT, schemaVersion = 2)

        cache.putJson(key, SamplePayload(999, "v1"), v1Options)

        // 版本号变化应自动清理并回源
        val migrated = cache.getOrFetchJson(key, v2Options) {
            SamplePayload(999, "v2")
        }
        assertEquals(CacheLayer.NETWORK, migrated.layer)
        assertEquals("v2", migrated.data.title)
        assertTrue(cache.stats().corruptRemovals >= 1L)

        // 模拟磁盘文件损坏
        memory.clear()
        val meta = indexStore.get(key)!!
        FileSystem.SYSTEM.write(testDir / meta.fileName) { writeUtf8("{not-valid-json") }

        val afterCorrupt = cache.getJson<SamplePayload>(key, v2Options)
        assertNull(afterCorrupt)
        assertNull(indexStore.get(key))
        assertTrue(cache.stats().corruptRemovals >= 2L)
    }

    @Test
    fun generationGuardPreventsSlowFetchFromOverwritingNewerRemove() = runBlocking {
        val (cache, _) = createCache()
        val key = CacheKey.build(CacheNamespace.USER, "profile")
        val options = CacheOptions(namespace = CacheNamespace.USER, scope = CacheScope.USER)

        val started = CompletableDeferred<Unit>()
        val allowFinish = CompletableDeferred<Unit>()

        val fetchJob = async {
            cache.getOrFetchJson(key, options) {
                started.complete(Unit)
                allowFinish.await()
                SamplePayload(1, "stale-inflight")
            }
        }
        started.await()

        // 回源进行期间执行删除，使代际号递增
        cache.remove(key)
        allowFinish.complete(Unit)
        fetchJob.await()

        // 慢回源结果不得写回缓存覆盖删除操作
        assertNull(cache.getJson<SamplePayload>(key, options))
    }

    @Test
    fun supportsProtoBufSerializationAndCleanupOrphanFiles() = runBlocking {
        val (cache, _) = createCache()
        val key = CacheKey.build(CacheNamespace.MONO, 42)
        val options = CacheOptions(namespace = CacheNamespace.MONO)

        cache.putProto(key, SamplePayload(42, "proto"), options)
        val loaded = cache.getProto<SamplePayload>(key, options)
        assertNotNull(loaded)
        assertEquals(SamplePayload(42, "proto"), loaded.data)

        val orphanPath = testDir / "orphan.tmp.1"
        FileSystem.SYSTEM.write(orphanPath) { writeUtf8("junk") }

        val disk = OkioDiskCacheStore(
            fileSystem = FileSystem.SYSTEM,
            directory = testDir,
            indexStore = indexStore,
            ioDispatcher = Dispatchers.Default,
            nowMillis = { now },
        )
        assertEquals(1, disk.cleanupOrphanFiles())
        assertFalse(FileSystem.SYSTEM.exists(orphanPath))
        assertTrue(cache.clearAll() > 0L)
        assertEquals(0L, cache.diskSizeBytes())
    }

    @Test
    fun detailsReportsStatsAndNamespaceBreakdownAcrossInvalidations() = runBlocking {
        val (cache, _) = createCache()
        val subjectOptions = CacheOptions(namespace = CacheNamespace.SUBJECT, ttlMs = 60_000L)
        val homeOptions = CacheOptions(namespace = CacheNamespace.HOME, ttlMs = 60_000L)

        cache.putJson(
            key = CacheKey.build(CacheNamespace.SUBJECT, 1),
            value = SamplePayload(1, "A".repeat(120)),
            options = subjectOptions,
        )
        cache.putJson(
            key = CacheKey.build(CacheNamespace.SUBJECT, 2),
            value = SamplePayload(2, "B".repeat(120)),
            options = subjectOptions,
        )
        cache.putJson(
            key = CacheKey.build(CacheNamespace.HOME, "main"),
            value = SamplePayload(3, "short"),
            options = homeOptions,
        )
        // 触发一次 L1 命中统计
        assertNotNull(cache.getJson<SamplePayload>(CacheKey.build(CacheNamespace.HOME, "main"), homeOptions))

        val initialDetails = cache.details()
        assertEquals(3, initialDetails.stats.l1Entries)
        assertEquals(3, initialDetails.stats.l2Entries)
        assertEquals(1L, initialDetails.stats.l1Hits)
        assertEquals(2, initialDetails.namespaces.size)
        // 按占用体积降序排列，SUBJECT 应在首位
        assertEquals(CacheNamespace.SUBJECT, initialDetails.namespaces[0].namespace)
        assertEquals(2, initialDetails.namespaces[0].entries)
        assertTrue(initialDetails.namespaces[0].sizeBytes > initialDetails.namespaces[1].sizeBytes)
        assertEquals(CacheNamespace.HOME, initialDetails.namespaces[1].namespace)
        assertEquals(1, initialDetails.namespaces[1].entries)

        cache.invalidateNamespace(CacheNamespace.SUBJECT)
        val afterInvalidate = cache.details()
        assertEquals(1, afterInvalidate.stats.l1Entries)
        assertEquals(1, afterInvalidate.stats.l2Entries)
        assertEquals(1, afterInvalidate.namespaces.size)
        assertEquals(CacheNamespace.HOME, afterInvalidate.namespaces[0].namespace)

        cache.clearAll()
        val afterClear = cache.details()
        assertEquals(0, afterClear.stats.l1Entries)
        assertEquals(0, afterClear.stats.l2Entries)
        assertEquals(0L, afterClear.stats.l2Bytes)
        assertTrue(afterClear.namespaces.isEmpty())
    }

    @Test
    fun concurrentReadsAndInvalidationsWithAsyncTouchStayConsistent() = runBlocking {
        val (cache, _) = createCache()
        val subjectOptions = CacheOptions(namespace = CacheNamespace.SUBJECT, ttlMs = 60_000L)
        val keys = (1..16).map { CacheKey.build(CacheNamespace.SUBJECT, it) }

        keys.forEachIndexed { idx, key ->
            cache.putJson(key = key, value = SamplePayload(idx, "payload-$idx"), options = subjectOptions)
        }

        // 并发读取（触发异步批量 touch）并穿插写入与局部失效，确认无死锁与状态损坏
        val jobs = (1..24).map { worker ->
            async(Dispatchers.Default) {
                val key = keys[worker % keys.size]
                repeat(10) {
                    cache.getJson<SamplePayload>(key, subjectOptions)
                }
            }
        }
        val writer = async(Dispatchers.Default) {
            repeat(8) { round ->
                val target = keys[round % keys.size]
                cache.putJson(key = target, value = SamplePayload(round, "updated-$round"), options = subjectOptions)
            }
        }
        jobs.awaitAll()
        writer.await()

        cache.invalidateNamespace(CacheNamespace.SUBJECT)
        val afterInvalidate = cache.details()
        assertEquals(0, afterInvalidate.stats.l1Entries)
        assertEquals(0, afterInvalidate.stats.l2Entries)
    }

    @Serializable
    private data class SamplePayload(
        val id: Int,
        val title: String,
    )

    private class FakeCacheIndexStore : CacheIndexStore {
        private val mutex = Mutex()
        private val entries = mutableMapOf<String, CacheEntryMeta>()

        override suspend fun upsert(meta: CacheEntryMeta) = mutex.withLock {
            entries[meta.key] = meta
        }

        override suspend fun get(key: String): CacheEntryMeta? = mutex.withLock {
            entries[key]
        }

        override suspend fun touchAccess(key: String, accessTime: Long) = mutex.withLock {
            entries[key]?.let { entries[key] = it.copy(lastAccessAt = accessTime) }
            Unit
        }

        override suspend fun touchAccessBatch(updates: List<Pair<String, Long>>) = mutex.withLock {
            for ((key, accessTime) in updates) {
                entries[key]?.let { entries[key] = it.copy(lastAccessAt = accessTime) }
            }
            Unit
        }

        override suspend fun remove(key: String): CacheEntryMeta? = mutex.withLock {
            entries.remove(key)
        }

        override suspend fun removeAll(keys: Collection<String>): List<CacheEntryMeta> = mutex.withLock {
            keys.mapNotNull { entries.remove(it) }
        }

        override suspend fun removeByNamespace(@CacheNamespace namespace: String): List<CacheEntryMeta> =
            mutex.withLock {
                val removed = entries.values.filter { it.namespace == namespace }
                removed.forEach { entries.remove(it.key) }
                removed
            }

        override suspend fun removeByScope(@CacheScope scope: Int): List<CacheEntryMeta> =
            mutex.withLock {
                val removed = entries.values.filter { it.scope == scope }
                removed.forEach { entries.remove(it.key) }
                removed
            }

        override suspend fun removeByTag(tag: String): List<CacheEntryMeta> = mutex.withLock {
            val removed = entries.values.filter { CacheKey.hasTag(it.tags, tag) }
            removed.forEach { entries.remove(it.key) }
            removed
        }

        override suspend fun removeByPrefix(prefix: String): List<CacheEntryMeta> = mutex.withLock {
            val removed = entries.values.filter { it.key.startsWith(prefix) }
            removed.forEach { entries.remove(it.key) }
            removed
        }

        override suspend fun removeExpired(now: Long): List<CacheEntryMeta> = mutex.withLock {
            val removed = entries.values.filter { it.isExpired(now) }
            removed.forEach { entries.remove(it.key) }
            removed
        }

        override suspend fun keysByPrefix(prefix: String): List<String> = mutex.withLock {
            entries.keys.filter { it.startsWith(prefix) }
        }

        override suspend fun keysByTag(tag: String): List<String> = mutex.withLock {
            entries.values.filter { CacheKey.hasTag(it.tags, tag) }.map { it.key }
        }

        override suspend fun keysByNamespace(@CacheNamespace namespace: String): List<String> =
            mutex.withLock {
                entries.values.filter { it.namespace == namespace }.map { it.key }
            }

        override suspend fun keysByScope(@CacheScope scope: Int): List<String> = mutex.withLock {
            entries.values.filter { it.scope == scope }.map { it.key }
        }

        override suspend fun expiredKeys(now: Long): List<String> = mutex.withLock {
            entries.values.filter { it.isExpired(now) }.map { it.key }
        }

        override suspend fun leastRecentlyUsed(limit: Int): List<CacheEntryMeta> = mutex.withLock {
            entries.values.sortedBy { it.lastAccessAt }.take(limit)
        }

        override suspend fun allEntries(): List<CacheEntryMeta> = mutex.withLock {
            entries.values.toList()
        }

        override suspend fun allFileNames(): Set<String> = mutex.withLock {
            entries.values.map { it.fileName }.toSet()
        }

        override suspend fun totalBytes(): Long = mutex.withLock {
            entries.values.sumOf { it.sizeBytes }
        }

        override suspend fun entryCount(): Int = mutex.withLock {
            entries.size
        }

        override suspend fun clear(): List<CacheEntryMeta> = mutex.withLock {
            val all = entries.values.toList()
            entries.clear()
            all
        }
    }

    companion object {
        private val dirCounter = atomic(0)
    }
}
