package top.xihale.bangumi.mini.shared.data.cache

import app.cash.sqldelight.Transacter
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlPreparedStatement
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.atomicfu.atomic
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import okio.FileSystem
import okio.Path
import top.xihale.bangumi.mini.shared.core.types.cache.CacheDefaults
import top.xihale.bangumi.mini.shared.core.types.cache.CacheNamespace
import top.xihale.bangumi.mini.shared.core.types.cache.CacheScope
import top.xihale.bangumi.mini.shared.native.AppDatabase
import kotlin.coroutines.ContinuationInterceptor
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.measureTime

/**
 * 基于真实 SQLite 文件数据库的 [SqlDelightCacheIndexStore] 与 [OkioDiskCacheStore] 回归测试及基准测试。
 */
class SqlDelightCacheIndexStoreTest {

    private lateinit var testRootDir: Path
    private lateinit var cacheDir: Path
    private lateinit var dbPath: Path
    private lateinit var countingDriver: CountingSqlDriver
    private lateinit var database: AppDatabase
    private lateinit var touchScope: CoroutineScope

    @BeforeTest
    fun setUp() {
        val dirName = "mini_bangumi_sqlite_cache_test_${testCounter.incrementAndGet()}"
        testRootDir = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / dirName
        FileSystem.SYSTEM.deleteRecursively(testRootDir)
        FileSystem.SYSTEM.createDirectories(testRootDir)
        cacheDir = testRootDir / "files"
        FileSystem.SYSTEM.createDirectories(cacheDir)
        dbPath = testRootDir / "cache.db"

        val jdbcDriver = JdbcSqliteDriver(url = "jdbc:sqlite:$dbPath")
        AppDatabase.Schema.create(jdbcDriver)
        countingDriver = CountingSqlDriver(jdbcDriver)
        database = AppDatabase(countingDriver)
        touchScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }

    @AfterTest
    fun tearDown() {
        touchScope.cancel()
        countingDriver.close()
        FileSystem.SYSTEM.deleteRecursively(testRootDir)
    }

    private fun createStore(
        ioDispatcher: CoroutineDispatcher = Dispatchers.Default,
        scope: CoroutineScope = touchScope,
        maxEntries: Int = CacheDefaults.DEFAULT_L2_MAX_ENTRIES,
        maxBytes: Long = CacheDefaults.DEFAULT_L2_MAX_BYTES,
        nowMillis: () -> Long = { 10_000L },
    ): Pair<SqlDelightCacheIndexStore, OkioDiskCacheStore> {
        val indexStore = SqlDelightCacheIndexStore(
            ioDispatcher = ioDispatcher,
            queriesProvider = { database.cacheEntryQueries },
        )
        val diskStore = OkioDiskCacheStore(
            fileSystem = FileSystem.SYSTEM,
            directory = cacheDir,
            indexStore = indexStore,
            maxBytes = maxBytes,
            maxEntries = maxEntries,
            ioDispatcher = ioDispatcher,
            nowMillis = nowMillis,
            touchScope = scope,
        )
        return indexStore to diskStore
    }

    @Test
    fun flushPendingTouchesCommitsFullBatchInSingleTransaction() = runBlocking {
        val singleThreadDispatcher = coroutineContext[ContinuationInterceptor] as CoroutineDispatcher
        val localTouchScope = CoroutineScope(SupervisorJob() + singleThreadDispatcher)
        try {
            val (indexStore, diskStore) = createStore(
                ioDispatcher = singleThreadDispatcher,
                scope = localTouchScope,
            )
            val batchSize = 32
            val payload = "payload".encodeToByteArray()
            val keys = (1..batchSize).map { i -> CacheKey.build(CacheNamespace.SUBJECT, i) }
            for (key in keys) {
                val meta = createMeta(key = key, lastAccessAt = 1_000L, sizeBytes = payload.size.toLong())
                assertTrue(diskStore.write(meta, payload))
            }

            countingDriver.resetCounters()
            val updatedTs = 55_000L
            for (key in keys) {
                diskStore.touch(key, updatedTs)
            }

            // 切回事件循环让批量 touch 协程一次性排空 32 条并提交单事务
            repeat(8) {
                if (countingDriver.transactionCount > 0) return@repeat
                yield()
            }

            assertEquals(1, countingDriver.transactionCount, "32 条 touch 刷新应合并为 1 次 SQLite 事务")
            for (key in keys) {
                val meta = indexStore.get(key)
                assertNotNull(meta)
                assertEquals(updatedTs, meta.lastAccessAt)
            }
        } finally {
            localTouchScope.cancel()
        }
    }

    @Test
    fun invalidateTagRemovesMatchingEntriesInSingleTransactionAndPreservesTagCompatibility() = runBlocking {
        val (indexStore, diskStore) = createStore()
        val payload = "tag-body".encodeToByteArray()

        val matchingKeys = (1..12).map { i -> CacheKey.build(CacheNamespace.SUBJECT, "hit", i) }
        val nonMatchingKeys = (1..6).map { i -> CacheKey.build(CacheNamespace.SUBJECT, "miss", i) }

        for (key in matchingKeys) {
            val meta = createMeta(
                key = key,
                tags = CacheKey.normalizeTags(setOf("my_collection", "subject:$key")),
                sizeBytes = payload.size.toLong(),
            )
            assertTrue(diskStore.write(meta, payload))
        }
        for (key in nonMatchingKeys) {
            val meta = createMeta(
                key = key,
                tags = CacheKey.normalizeTags(setOf("my_collection_extra", "other")),
                sizeBytes = payload.size.toLong(),
            )
            assertTrue(diskStore.write(meta, payload))
        }

        // 预先删除其中一个磁盘文件，验证缺失文件时静默处理且计数不变
        val firstMeta = requireNotNull(indexStore.get(matchingKeys.first()))
        FileSystem.SYSTEM.delete(cacheDir / firstMeta.fileName)

        countingDriver.resetCounters()
        val removedCount = diskStore.invalidateTag("my_collection")

        assertEquals(matchingKeys.size, removedCount)
        assertEquals(1, countingDriver.transactionCount, "invalidateTag 应仅开启 1 次 SQLite 事务")
        for (key in matchingKeys) {
            assertNull(indexStore.get(key))
            assertFalse(FileSystem.SYSTEM.exists(cacheDir / OkioDiskCacheStore.hashKeyToFileName(key)))
        }
        for (key in nonMatchingKeys) {
            val remaining = indexStore.get(key)
            assertNotNull(remaining)
            assertTrue(CacheKey.hasTag(remaining.tags, "my_collection_extra"))
            assertFalse(CacheKey.hasTag(remaining.tags, "my_collection"))
            assertTrue(FileSystem.SYSTEM.exists(cacheDir / remaining.fileName))
        }
    }

    @Test
    fun invalidatePrefixRemovesMatchingEntriesInSingleTransaction() = runBlocking {
        val (indexStore, diskStore) = createStore()
        val payload = "prefix-body".encodeToByteArray()

        val matchingKeys = (1..15).map { i -> "subject:detail:$i" }
        val keptKeys = (1..5).map { i -> "home:feed:$i" }

        for (key in matchingKeys + keptKeys) {
            assertTrue(diskStore.write(createMeta(key = key, sizeBytes = payload.size.toLong()), payload))
        }

        countingDriver.resetCounters()
        val removedCount = diskStore.invalidatePrefix("subject:detail:")

        assertEquals(matchingKeys.size, removedCount)
        assertEquals(1, countingDriver.transactionCount, "invalidatePrefix 应仅开启 1 次 SQLite 事务")
        for (key in matchingKeys) {
            assertNull(indexStore.get(key))
            assertFalse(FileSystem.SYSTEM.exists(cacheDir / OkioDiskCacheStore.hashKeyToFileName(key)))
        }
        for (key in keptKeys) {
            assertNotNull(indexStore.get(key))
            assertTrue(FileSystem.SYSTEM.exists(cacheDir / OkioDiskCacheStore.hashKeyToFileName(key)))
        }
    }

    @Test
    fun pruneExpiredUsesDeleteExpiredInSingleTransaction() = runBlocking {
        val (indexStore, diskStore) = createStore()
        val payload = "expired-body".encodeToByteArray()
        val now = 20_000L

        val expiredKeys = (1..20).map { i -> "expired:$i" }
        val activeKeys = (1..10).map { i -> "active:$i" }

        for (key in expiredKeys) {
            assertTrue(
                diskStore.write(
                    createMeta(key = key, expiresAt = now - 1_000L, sizeBytes = payload.size.toLong()),
                    payload,
                ),
            )
        }
        for (key in activeKeys) {
            assertTrue(
                diskStore.write(
                    createMeta(key = key, expiresAt = now + 60_000L, sizeBytes = payload.size.toLong()),
                    payload,
                ),
            )
        }

        countingDriver.resetCounters()
        val prunedCount = diskStore.pruneExpired(now)

        assertEquals(expiredKeys.size, prunedCount)
        assertEquals(1, countingDriver.transactionCount, "pruneExpired 应仅开启 1 次 SQLite 事务")
        assertTrue(
            countingDriver.executedSqls.any { sql ->
                sql.contains("DELETE FROM CacheEntry WHERE expiresAt <= ?", ignoreCase = true)
            },
            "pruneExpired 应在事务内调用 CacheEntry.sq 中的 deleteExpired 查询",
        )
        for (key in expiredKeys) {
            assertNull(indexStore.get(key))
            assertFalse(FileSystem.SYSTEM.exists(cacheDir / OkioDiskCacheStore.hashKeyToFileName(key)))
        }
        for (key in activeKeys) {
            assertNotNull(indexStore.get(key))
            assertTrue(FileSystem.SYSTEM.exists(cacheDir / OkioDiskCacheStore.hashKeyToFileName(key)))
        }
    }

    @Test
    fun trimToLimitEvictsInLruOrderInSingleTransactionPerBatch() = runBlocking {
        val (indexStore, diskStore) = createStore(maxEntries = 100, maxBytes = 1024L * 1024L)
        val payload = ByteArray(100) { 1 }

        for (i in 1..40) {
            val meta = createMeta(
                key = "lru:$i",
                lastAccessAt = i * 100L,
                sizeBytes = payload.size.toLong(),
            )
            assertTrue(diskStore.write(meta, payload))
        }

        countingDriver.resetCounters()
        val evictedByCount = diskStore.trimToLimit(maxBytes = Long.MAX_VALUE, maxEntries = 10)

        assertEquals(30, evictedByCount)
        assertEquals(1, countingDriver.transactionCount, "单批 LRU 淘汰应仅开启 1 次 SQLite 事务")
        assertEquals(10, diskStore.entryCount())
        assertEquals(1_000L, diskStore.sizeBytes())
        for (i in 1..30) {
            assertNull(indexStore.get("lru:$i"))
            assertFalse(FileSystem.SYSTEM.exists(cacheDir / OkioDiskCacheStore.hashKeyToFileName("lru:$i")))
        }
        for (i in 31..40) {
            assertNotNull(indexStore.get("lru:$i"))
        }

        countingDriver.resetCounters()
        val evictedByBytes = diskStore.trimToLimit(maxBytes = 400L, maxEntries = 100)

        assertEquals(6, evictedByBytes)
        assertEquals(1, countingDriver.transactionCount, "按字节上限淘汰也应仅开启 1 次 SQLite 事务")
        assertEquals(4, diskStore.entryCount())
        assertEquals(400L, diskStore.sizeBytes())
        for (i in 31..36) {
            assertNull(indexStore.get("lru:$i"))
        }
        for (i in 37..40) {
            assertNotNull(indexStore.get("lru:$i"))
        }
    }

    @Test
    fun benchmarkBatchedVsPerKeyOperationsOn1000EntryCache() = runBlocking {
        val totalEntries = CacheDefaults.DEFAULT_L2_MAX_ENTRIES
        val batchTouchKeys = 32
        val targetBatchSize = 200
        val payload = ByteArray(64) { 7 }
        val now = 50_000L

        suspend fun seedDatabase(
            dbFile: Path,
            filesDir: Path,
        ): Triple<CountingSqlDriver, SqlDelightCacheIndexStore, OkioDiskCacheStore> {
            FileSystem.SYSTEM.createDirectories(filesDir)
            val driver = CountingSqlDriver(JdbcSqliteDriver(url = "jdbc:sqlite:$dbFile"))
            AppDatabase.Schema.create(driver)
            val db = AppDatabase(driver)
            val indexStore = SqlDelightCacheIndexStore(
                ioDispatcher = Dispatchers.Default,
                queriesProvider = { db.cacheEntryQueries },
            )
            val diskStore = OkioDiskCacheStore(
                fileSystem = FileSystem.SYSTEM,
                directory = filesDir,
                indexStore = indexStore,
                maxEntries = totalEntries + 100,
                maxBytes = 64L * 1024 * 1024,
                ioDispatcher = Dispatchers.Default,
                nowMillis = { now },
                touchScope = touchScope,
            )
            // 使用单事务快速初始化 1000 条记录与对应文件
            db.cacheEntryQueries.transaction {
                for (i in 0 until totalEntries) {
                    val key = when {
                        i < 200 -> "prefix_hit:$i"
                        i < 400 -> "tag_hit:$i"
                        i < 600 -> "expired_hit:$i"
                        else -> "steady:$i"
                    }
                    val fileName = OkioDiskCacheStore.hashKeyToFileName(key)
                    FileSystem.SYSTEM.write(filesDir / fileName) { write(payload) }
                    val tags = if (i in 200 until 400) {
                        CacheKey.normalizeTags(setOf("bench_tag", "subject:$i"))
                    } else {
                        CacheKey.normalizeTags(setOf("other_tag", "subject:$i"))
                    }
                    val expiresAt = if (i in 400 until 600) now - 1_000L else now + 600_000L
                    db.cacheEntryQueries.upsert(
                        cacheKey = key,
                        namespace = CacheNamespace.SUBJECT,
                        scope = CacheScope.GLOBAL.toLong(),
                        tags = tags,
                        schemaVersion = 1L,
                        createdAt = 1_000L,
                        staleAt = now + 100_000L,
                        expiresAt = expiresAt,
                        lastAccessAt = (i + 1).toLong(),
                        sizeBytes = payload.size.toLong(),
                        fileName = fileName,
                    )
                }
            }
            driver.resetCounters()
            return Triple(driver, indexStore, diskStore)
        }

        val baselineDir = testRootDir / "bench_baseline"
        val batchedDir = testRootDir / "bench_batched"
        val (baseDriver, baseIndex, _) = seedDatabase(baselineDir / "base.db", baselineDir / "files")
        val (batchDriver, batchIndex, batchDisk) = seedDatabase(batchedDir / "batch.db", batchedDir / "files")

        try {
            val touchUpdates = (600 until 600 + batchTouchKeys).map { i -> "steady:$i" to (now + i) }

            // 1. Touch 32 keys
            baseDriver.resetCounters()
            val baseTouchTime = measureTime {
                for ((k, ts) in touchUpdates) {
                    baseIndex.touchAccess(k, ts)
                }
            }
            val baseTouchExecutes = baseDriver.executeCount

            batchDriver.resetCounters()
            val batchTouchTime = measureTime {
                batchIndex.touchAccessBatch(touchUpdates)
            }
            val batchTouchTx = batchDriver.transactionCount

            // 2. Tag invalidation (200 keys)
            baseDriver.resetCounters()
            val baseTagTime = measureTime {
                val keys = baseIndex.keysByTag("bench_tag")
                for (key in keys) {
                    baseIndex.remove(key)?.let { FileSystem.SYSTEM.delete(baselineDir / "files" / it.fileName) }
                }
            }
            val baseTagTx = baseDriver.transactionCount

            batchDriver.resetCounters()
            val batchTagTime = measureTime {
                assertEquals(targetBatchSize, batchDisk.invalidateTag("bench_tag"))
            }
            val batchTagTx = batchDriver.transactionCount

            // 3. Prefix invalidation (200 keys)
            baseDriver.resetCounters()
            val basePrefixTime = measureTime {
                val keys = baseIndex.keysByPrefix("prefix_hit:")
                for (key in keys) {
                    baseIndex.remove(key)?.let { FileSystem.SYSTEM.delete(baselineDir / "files" / it.fileName) }
                }
            }
            val basePrefixTx = baseDriver.transactionCount

            batchDriver.resetCounters()
            val batchPrefixTime = measureTime {
                assertEquals(targetBatchSize, batchDisk.invalidatePrefix("prefix_hit:"))
            }
            val batchPrefixTx = batchDriver.transactionCount

            // 4. Prune expired (200 keys)
            baseDriver.resetCounters()
            val baseExpiredTime = measureTime {
                val keys = baseIndex.expiredKeys(now)
                for (key in keys) {
                    baseIndex.remove(key)?.let { FileSystem.SYSTEM.delete(baselineDir / "files" / it.fileName) }
                }
            }
            val baseExpiredTx = baseDriver.transactionCount

            batchDriver.resetCounters()
            val batchExpiredTime = measureTime {
                assertEquals(targetBatchSize, batchDisk.pruneExpired(now))
            }
            val batchExpiredTx = batchDriver.transactionCount

            // 5. LRU trim (200 keys out of remaining 400)
            baseDriver.resetCounters()
            val baseTrimTime = measureTime {
                val candidates = baseIndex.leastRecentlyUsed(targetBatchSize)
                for (candidate in candidates) {
                    baseIndex.remove(candidate.key)?.let { FileSystem.SYSTEM.delete(baselineDir / "files" / it.fileName) }
                }
            }
            val baseTrimTx = baseDriver.transactionCount

            batchDriver.resetCounters()
            val batchTrimTime = measureTime {
                assertEquals(targetBatchSize, batchDisk.trimToLimit(maxBytes = Long.MAX_VALUE, maxEntries = 200))
            }
            val batchTrimTx = batchDriver.transactionCount

            val baseTotalMs = (baseTouchTime + baseTagTime + basePrefixTime + baseExpiredTime + baseTrimTime)
                .inWholeMilliseconds
            val batchTotalMs = (batchTouchTime + batchTagTime + batchPrefixTime + batchExpiredTime + batchTrimTime)
                .inWholeMilliseconds

            println(
                buildString {
                    appendLine("=== L2 Cache SQLite Batch Benchmark (1000 entries) ===")
                    appendLine("touch(32):           baseline=${baseTouchTime} (autocommit executes=$baseTouchExecutes) vs batched=${batchTouchTime} (tx=$batchTouchTx)")
                    appendLine("invalidateTag(200):  baseline=${baseTagTime} (tx=$baseTagTx) vs batched=${batchTagTime} (tx=$batchTagTx)")
                    appendLine("invalidatePrefix(200): baseline=${basePrefixTime} (tx=$basePrefixTx) vs batched=${batchPrefixTime} (tx=$batchPrefixTx)")
                    appendLine("pruneExpired(200):   baseline=${baseExpiredTime} (tx=$baseExpiredTx) vs batched=${batchExpiredTime} (tx=$batchExpiredTx)")
                    appendLine("trimToLimit(200):    baseline=${baseTrimTime} (tx=$baseTrimTx) vs batched=${batchTrimTime} (tx=$batchTrimTx)")
                    appendLine("TOTAL:               baseline=${baseTotalMs}ms vs batched=${batchTotalMs}ms")
                },
            )

            assertEquals(1, batchTouchTx)
            assertEquals(1, batchTagTx)
            assertEquals(1, batchPrefixTx)
            assertEquals(1, batchExpiredTx)
            assertEquals(1, batchTrimTx)
            assertEquals(targetBatchSize, baseTagTx)
            assertEquals(targetBatchSize, basePrefixTx)
            assertEquals(targetBatchSize, baseExpiredTx)
            assertEquals(targetBatchSize, baseTrimTx)
            assertTrue(
                batchTotalMs < baseTotalMs,
                "批量事务总耗时 (${batchTotalMs}ms) 应低于逐键提交基准耗时 (${baseTotalMs}ms)",
            )
        } finally {
            baseDriver.close()
            batchDriver.close()
        }
    }

    private fun createMeta(
        key: String,
        namespace: String = CacheNamespace.SUBJECT,
        scope: Int = CacheScope.GLOBAL,
        tags: String = "",
        createdAt: Long = 1_000L,
        staleAt: Long = 50_000L,
        expiresAt: Long = 100_000L,
        lastAccessAt: Long = 1_000L,
        sizeBytes: Long = 16L,
    ): CacheEntryMeta = CacheEntryMeta(
        key = key,
        namespace = namespace,
        scope = scope,
        fileName = OkioDiskCacheStore.hashKeyToFileName(key),
        sizeBytes = sizeBytes,
        createdAt = createdAt,
        staleAt = staleAt,
        expiresAt = expiresAt,
        lastAccessAt = lastAccessAt,
        schemaVersion = 1,
        tags = tags,
    )

    /**
     * 统计 SQLDelight 驱动开启事务次数与执行 SQL 语句的测试包装器。
     *
     * @param delegate 底层真实的 [SqlDriver]。
     */
    private class CountingSqlDriver(
        private val delegate: SqlDriver,
    ) : SqlDriver by delegate {
        private val _transactionCount = atomic(0)
        private val _executeCount = atomic(0)
        private val _executedSqls = mutableListOf<String>()

        val transactionCount: Int get() = _transactionCount.value
        val executeCount: Int get() = _executeCount.value
        val executedSqls: List<String>
            get() = synchronized(_executedSqls) { _executedSqls.toList() }

        fun resetCounters() {
            _transactionCount.value = 0
            _executeCount.value = 0
            synchronized(_executedSqls) { _executedSqls.clear() }
        }

        override fun newTransaction(): QueryResult<Transacter.Transaction> {
            _transactionCount.incrementAndGet()
            return delegate.newTransaction()
        }

        override fun execute(
            identifier: Int?,
            sql: String,
            parameters: Int,
            binders: (SqlPreparedStatement.() -> Unit)?,
        ): QueryResult<Long> {
            _executeCount.incrementAndGet()
            synchronized(_executedSqls) { _executedSqls.add(sql) }
            return delegate.execute(identifier, sql, parameters, binders)
        }
    }

    companion object {
        private val testCounter = atomic(0)
    }
}
