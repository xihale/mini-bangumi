package top.xihale.bangumi.mini.shared.libnative.database

import android.content.Context
import android.database.Cursor
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import app.cash.sqldelight.Query
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import app.cash.sqldelight.driver.jdbc.JdbcDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import top.xihale.bangumi.mini.shared.libnative.AppApplication
import top.xihale.bangumi.mini.shared.native.AppDatabase
import java.io.File
import java.lang.reflect.Proxy
import java.nio.file.Files
import java.sql.Connection
import java.sql.DriverManager
import java.util.Properties
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock
import kotlin.math.ceil
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * [DatabaseDriverFactory] Android SQLite WAL、同步模式与迁移/并发基准宿主机测试。
 */
class DatabaseDriverFactoryTest {

    @Test
    fun createDriver_configuresWalNormalSynchronousAndBusyTimeoutCallback() {
        val originalFactory = DatabaseDriverFactory.openHelperFactory
        val originalContextProvider = DatabaseDriverFactory.contextProvider
        var capturedConfig: SupportSQLiteOpenHelper.Configuration? = null

        val fakeHelper = createNoOpOpenHelper()
        DatabaseDriverFactory.openHelperFactory = SupportSQLiteOpenHelper.Factory { configuration ->
            capturedConfig = configuration
            fakeHelper
        }
        DatabaseDriverFactory.contextProvider = { allocateStubContext() }

        try {
            val driver = DatabaseDriverFactory.createDriver()
            assertIs<AndroidSqliteDriver>(driver)

            val config = assertNotNull(
                capturedConfig,
                "Expected DatabaseDriverFactory.createDriver() to pass SupportSQLiteOpenHelper.Configuration to factory",
            )
            assertEquals(DatabaseDriverFactory.DATABASE_NAME, config.name)
            assertIs<AndroidSqliteDriver.Callback>(config.callback)
            assertEquals(AppDatabase.Schema.version.toInt(), config.callback.version)

            val recordedEvents = mutableListOf<String>()
            val cursorClosedCount = AtomicInteger(0)
            val recordingDb = createRecordingDatabase(recordedEvents, cursorClosedCount)

            config.callback.onConfigure(recordingDb)

            val walIndex = recordedEvents.indexOf("enableWriteAheadLogging")
            val syncIndex = recordedEvents.indexOf("execSQL:${DatabaseDriverFactory.PRAGMA_SYNCHRONOUS_NORMAL}")
            val busyIndex = recordedEvents.indexOfFirst {
                it == "query:${DatabaseDriverFactory.PRAGMA_BUSY_TIMEOUT}" ||
                    it == "execSQL:${DatabaseDriverFactory.PRAGMA_BUSY_TIMEOUT}"
            }

            assertTrue(
                walIndex >= 0,
                "Expected onConfigure to call db.enableWriteAheadLogging(), recorded=$recordedEvents",
            )
            assertTrue(
                syncIndex > walIndex,
                "Expected PRAGMA synchronous = NORMAL after enableWriteAheadLogging(), recorded=$recordedEvents",
            )
            assertTrue(
                busyIndex > walIndex,
                "Expected PRAGMA busy_timeout = 5000 after enableWriteAheadLogging(), recorded=$recordedEvents",
            )
            assertFalse(
                recordedEvents.any { it.contains("journal_mode", ignoreCase = true) },
                "Expected onConfigure to use db.enableWriteAheadLogging() instead of raw PRAGMA journal_mode = WAL, recorded=$recordedEvents",
            )
            if (recordedEvents.getOrNull(busyIndex)?.startsWith("query:") == true) {
                assertTrue(
                    cursorClosedCount.get() >= 1,
                    "Expected Cursor returned by PRAGMA busy_timeout query to be closed",
                )
            }
        } finally {
            DatabaseDriverFactory.openHelperFactory = originalFactory
            DatabaseDriverFactory.contextProvider = originalContextProvider
        }
    }

    @Test
    fun realSqliteFile_verifiesWalNormalSynchronousBusyTimeoutAndMigrations() {
        val tempDir = Files.createTempDirectory("bgm_wal_migration_test").toFile()
        val dbFile = File(tempDir, DatabaseDriverFactory.DATABASE_NAME)
        val url = "jdbc:sqlite:${dbFile.absolutePath}"

        try {
            // 第一步：构造 v1 历史库表并写入存量数据
            JdbcSqliteDriver(url).use { v1Driver ->
                v1Driver.execute(
                    null,
                    """
                    CREATE TABLE SqlUser (
                        id INTEGER NOT NULL PRIMARY KEY,
                        avatar TEXT NOT NULL,
                        username TEXT NOT NULL,
                        nickname TEXT NOT NULL,
                        sign TEXT NOT NULL,
                        roomPic TEXT NOT NULL,
                        summary TEXT NOT NULL,
                        formHash TEXT NOT NULL,
                        updateAt INTEGER NOT NULL,
                        online TEXT NOT NULL,
                        userGroup INTEGER NOT NULL
                    );
                    """.trimIndent(),
                    0,
                )
                v1Driver.execute(
                    null,
                    """
                    CREATE TABLE SqlCookie (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        name TEXT NOT NULL,
                        domain TEXT NOT NULL,
                        path TEXT,
                        expires INTEGER,
                        cookie TEXT
                    );
                    """.trimIndent(),
                    0,
                )
                v1Driver.execute(
                    null,
                    """
                    CREATE TABLE SqlHistory (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        keyword TEXT NOT NULL UNIQUE,
                        timestamp INTEGER NOT NULL
                    );
                    """.trimIndent(),
                    0,
                )
                v1Driver.execute(
                    null,
                    """
                    CREATE TABLE SqlSerializable (
                        key TEXT NOT NULL PRIMARY KEY,
                        value TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    );
                    """.trimIndent(),
                    0,
                )
                v1Driver.execute(
                    null,
                    "INSERT INTO SqlSerializable(key, value, createdAt) VALUES ('legacy_key', 'legacy_value', 1000);",
                    0,
                )
                v1Driver.execute(
                    null,
                    "INSERT INTO SqlHistory(keyword, timestamp) VALUES ('clannad', 1000);",
                    0,
                )
            }

            // 第二步：以 WAL + NORMAL + busy_timeout 打开并执行 1.sqm -> 3.sqm 迁移
            val walProperties = Properties().apply {
                setProperty("journal_mode", "WAL")
                setProperty("synchronous", "NORMAL")
                setProperty("busy_timeout", DatabaseDriverFactory.SQLITE_BUSY_TIMEOUT_MS.toString())
            }
            JdbcSqliteDriver(url, walProperties).use { migratedDriver ->
                AppDatabase.Schema.migrate(migratedDriver, 1L, AppDatabase.Schema.version)

                assertEquals("wal", queryPragmaString(migratedDriver, "PRAGMA journal_mode").lowercase())
                assertEquals(1L, queryPragmaLong(migratedDriver, "PRAGMA synchronous"))
                assertEquals(
                    DatabaseDriverFactory.SQLITE_BUSY_TIMEOUT_MS.toLong(),
                    queryPragmaLong(migratedDriver, "PRAGMA busy_timeout"),
                )

                val database = AppDatabase(migratedDriver)
                assertEquals(
                    "legacy_value",
                    database.appSerializableQueries.selectByKey("legacy_key").executeAsOneOrNull()?.value_,
                )
                assertEquals(
                    listOf("clannad"),
                    database.appSearchHistoryQueries.queryAllHistory().executeAsList().map { it.keyword },
                )

                // 验证迁移后的 CacheEntry 与 CacheEntryTag 表可正常写入与查询
                database.cacheEntryQueries.upsert(
                    cacheKey = "subject:1",
                    namespace = "subject",
                    scope = 0L,
                    tags = "|anime|2026|",
                    schemaVersion = 1L,
                    createdAt = 1_000L,
                    staleAt = 2_000L,
                    expiresAt = 3_000L,
                    lastAccessAt = 1_500L,
                    sizeBytes = 512L,
                    fileName = "subject_1.bin",
                )
                database.cacheEntryQueries.insertTag(tag = "anime", cacheKey = "subject:1")
                assertEquals(
                    "subject_1.bin",
                    database.cacheEntryQueries.selectByKey("subject:1").executeAsOneOrNull()?.fileName,
                )
                assertEquals(
                    1,
                    database.cacheEntryQueries.selectByTag("anime").executeAsList().size,
                )
            }
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun benchmark_walWithNormalSyncReducesConcurrentSelectByKeyLatencyDuringWrites() = runBlocking {
        val tempDir = Files.createTempDirectory("bgm_wal_benchmark").toFile()
        try {
            val beforeDbFile = File(tempDir, "bgm_before.db")
            val afterDbFile = File(tempDir, "bgm_after.db")

            val beforeLatenciesUs = runBeforeRollbackBenchmark(beforeDbFile)
            val afterLatenciesUs = runAfterWalBenchmark(afterDbFile)

            val beforeP50Ms = percentile(beforeLatenciesUs, 50) / 1_000.0
            val beforeP95Ms = percentile(beforeLatenciesUs, 95) / 1_000.0
            val afterP50Ms = percentile(afterLatenciesUs, 50) / 1_000.0
            val afterP95Ms = percentile(afterLatenciesUs, 95) / 1_000.0

            println(
                "BENCHMARK sqlite concurrent cacheEntryQueries.selectByKey during upsert/touchAccessBatch writes: " +
                    "before(DELETE+FULL+singleConn) p50=${"%.2f".format(beforeP50Ms)}ms p95=${"%.2f".format(beforeP95Ms)}ms | " +
                    "after(WAL+NORMAL+multiConn) p50=${"%.2f".format(afterP50Ms)}ms p95=${"%.2f".format(afterP95Ms)}ms"
            )

            assertTrue(
                afterP95Ms < beforeP95Ms,
                "Expected WAL + NORMAL mode to reduce concurrent selectByKey p95 latency " +
                    "(beforeP95=${"%.2f".format(beforeP95Ms)}ms, afterP95=${"%.2f".format(afterP95Ms)}ms)",
            )
        } finally {
            tempDir.deleteRecursively()
        }
    }

    /**
     * 运行改造前基线基准：回滚日志（`DELETE` + `FULL`）且读写共享单连接互斥，模拟 API 24-27 回滚日志及 API 28+ 单连接兼容 WAL。
     *
     * @param dbFile 基准测试使用的临时 SQLite 文件。
     */
    private suspend fun runBeforeRollbackBenchmark(dbFile: File): List<Long> = coroutineScope {
        val url = "jdbc:sqlite:${dbFile.absolutePath}"
        val singleConnectionLock = ReentrantLock(true)
        val beforeProperties = Properties().apply {
            setProperty("journal_mode", "DELETE")
            setProperty("synchronous", "FULL")
        }
        PersistentConnectionSqliteDriver(url, beforeProperties).use { driver ->
            AppDatabase.Schema.create(driver)

            val db = AppDatabase(driver)
            seedCacheEntries(db, BENCHMARK_SEED_COUNT)

            val writerActive = AtomicBoolean(true)
            val writerStarted = CountDownLatch(1)
            val errors = CopyOnWriteArrayList<Throwable>()

            val writerJob = async(Dispatchers.IO) {
                var iteration = 0L
                while (writerActive.get()) {
                    try {
                        singleConnectionLock.withLock {
                            executeMixedWriteTransaction(db, iteration)
                            writerStarted.countDown()
                        }
                        iteration++
                    } catch (t: Throwable) {
                        errors.add(t)
                        break
                    }
                }
            }

            assertTrue(writerStarted.await(5, TimeUnit.SECONDS), "Before-benchmark writer failed to start")

            val readLatenciesUs = measureConcurrentReads(
                readerCount = BENCHMARK_READER_COUNT,
                readsPerReader = BENCHMARK_READS_PER_READER,
            ) { key ->
                singleConnectionLock.withLock {
                    db.cacheEntryQueries.selectByKey(key).executeAsOneOrNull()
                }
            }

            writerActive.set(false)
            writerJob.await()
            assertTrue(errors.isEmpty(), "Unexpected writer errors in before-benchmark: $errors")
            readLatenciesUs
        }
    }

    /**
     * 运行改造后 WAL 基准：启用 `WAL` + `NORMAL` + `busy_timeout = 5000`，读连接与写事务并发执行。
     *
     * @param dbFile 基准测试使用的临时 SQLite 文件。
     */
    private suspend fun runAfterWalBenchmark(dbFile: File): List<Long> = coroutineScope {
        val url = "jdbc:sqlite:${dbFile.absolutePath}"
        val walProperties = Properties().apply {
            setProperty("journal_mode", "WAL")
            setProperty("synchronous", "NORMAL")
            setProperty("busy_timeout", DatabaseDriverFactory.SQLITE_BUSY_TIMEOUT_MS.toString())
        }
        PersistentConnectionSqliteDriver(url, walProperties).use { writerDriver ->
            assertEquals("wal", queryPragmaString(writerDriver, "PRAGMA journal_mode").lowercase())
            assertEquals(1L, queryPragmaLong(writerDriver, "PRAGMA synchronous"))
            AppDatabase.Schema.create(writerDriver)

            val writerDb = AppDatabase(writerDriver)
            seedCacheEntries(writerDb, BENCHMARK_SEED_COUNT)

            val readerDrivers = List(BENCHMARK_READER_COUNT) {
                PersistentConnectionSqliteDriver(url, walProperties)
            }
            val readerDbs = readerDrivers.map { AppDatabase(it) }

            try {
                val writerActive = AtomicBoolean(true)
                val writerStarted = CountDownLatch(1)
                val errors = CopyOnWriteArrayList<Throwable>()

                val writerJob = async(Dispatchers.IO) {
                    var iteration = 0L
                    while (writerActive.get()) {
                        try {
                            executeMixedWriteTransaction(writerDb, iteration)
                            writerStarted.countDown()
                            iteration++
                        } catch (t: Throwable) {
                            errors.add(t)
                            break
                        }
                    }
                }

                assertTrue(writerStarted.await(5, TimeUnit.SECONDS), "After-benchmark writer failed to start")

                val readLatenciesUs = List(BENCHMARK_READER_COUNT) { readerIndex ->
                    async(Dispatchers.IO) {
                        val readerDb = readerDbs[readerIndex]
                        val samples = ArrayList<Long>(BENCHMARK_READS_PER_READER)
                        for (i in 0 until BENCHMARK_READS_PER_READER) {
                            val key = "bench:key:${(readerIndex * 31 + i) % BENCHMARK_SEED_COUNT}"
                            val startNanos = System.nanoTime()
                            val entry = readerDb.cacheEntryQueries.selectByKey(key).executeAsOneOrNull()
                            val elapsedUs = TimeUnit.NANOSECONDS.toMicros(System.nanoTime() - startNanos)
                            assertNotNull(entry, "Expected seeded cache entry for $key")
                            samples.add(elapsedUs)
                        }
                        samples
                    }
                }.awaitAll().flatten()

                writerActive.set(false)
                writerJob.await()
                assertTrue(errors.isEmpty(), "Unexpected writer errors in after-benchmark: $errors")
                readLatenciesUs
            } finally {
                readerDrivers.forEach { it.close() }
            }
        }
    }

    /**
     * 并发执行多个 `selectByKey` 读采样并返回每次读取的微秒耗时列表。
     *
     * @param readerCount 并发读协程数。
     * @param readsPerReader 每个读协程执行的查询次数。
     * @param readAction 执行单次按 key 查询的回调。
     */
    private suspend fun measureConcurrentReads(
        readerCount: Int,
        readsPerReader: Int,
        readAction: (String) -> Any?,
    ): List<Long> = coroutineScope {
        List(readerCount) { readerIndex ->
            async(Dispatchers.IO) {
                val samples = ArrayList<Long>(readsPerReader)
                for (i in 0 until readsPerReader) {
                    val key = "bench:key:${(readerIndex * 31 + i) % BENCHMARK_SEED_COUNT}"
                    val startNanos = System.nanoTime()
                    val entry = readAction(key)
                    val elapsedUs = TimeUnit.NANOSECONDS.toMicros(System.nanoTime() - startNanos)
                    assertNotNull(entry, "Expected seeded cache entry for $key")
                    samples.add(elapsedUs)
                }
                samples
            }
        }.awaitAll().flatten()
    }

    /**
     * 预写入一批 `CacheEntry` 记录用于并发读写基准。
     *
     * @param db 目标 [AppDatabase] 实例。
     * @param count 预写入条目数量。
     */
    private fun seedCacheEntries(db: AppDatabase, count: Int) {
        val now = 1_700_000_000_000L
        db.cacheEntryQueries.transaction {
            for (i in 0 until count) {
                val key = "bench:key:$i"
                db.cacheEntryQueries.upsert(
                    cacheKey = key,
                    namespace = "subject",
                    scope = 0L,
                    tags = "|anime|seed|",
                    schemaVersion = 1L,
                    createdAt = now,
                    staleAt = now + 60_000L,
                    expiresAt = now + 600_000L,
                    lastAccessAt = now,
                    sizeBytes = 2048L,
                    fileName = "seed_$i.bin",
                )
            }
        }
    }

    /**
     * 执行一次模拟线上负载的 `upsert` 与 `touchAccessBatch` 混合写事务。
     *
     * @param db 目标 [AppDatabase] 实例。
     * @param iteration 当前写循环序号。
     */
    private fun executeMixedWriteTransaction(db: AppDatabase, iteration: Long) {
        val now = 1_700_000_000_000L + iteration
        db.cacheEntryQueries.transaction {
            val writeKey = "bench:write:${iteration % 32}"
            db.cacheEntryQueries.upsert(
                cacheKey = writeKey,
                namespace = "timeline",
                scope = 0L,
                tags = "|timeline|hot|",
                schemaVersion = 1L,
                createdAt = now,
                staleAt = now + 60_000L,
                expiresAt = now + 600_000L,
                lastAccessAt = now,
                sizeBytes = 4096L,
                fileName = "write_${iteration % 32}.bin",
            )
            db.cacheEntryQueries.deleteTagsByKey(writeKey)
            db.cacheEntryQueries.insertTag(tag = "timeline", cacheKey = writeKey)
            db.cacheEntryQueries.insertTag(tag = "hot", cacheKey = writeKey)

            for (offset in 0 until BENCHMARK_TOUCH_BATCH_SIZE) {
                val touchKey = "bench:key:${((iteration * 7 + offset) % BENCHMARK_SEED_COUNT).toInt()}"
                db.cacheEntryQueries.touchAccess(lastAccessAt = now, cacheKey = touchKey)
            }
        }
    }

    /**
     * 查询返回单行文本结果的 SQLite `PRAGMA`。
     *
     * @param driver 目标 [SqlDriver]。
     * @param pragmaSql 要执行的 `PRAGMA` 语句。
     */
    private fun queryPragmaString(driver: SqlDriver, pragmaSql: String): String {
        return driver.executeQuery(
            identifier = null,
            sql = pragmaSql,
            mapper = { cursor ->
                val value = if (cursor.next().value) cursor.getString(0).orEmpty() else ""
                QueryResult.Value(value)
            },
            parameters = 0,
        ).value
    }

    /**
     * 查询返回单行整数结果的 SQLite `PRAGMA`。
     *
     * @param driver 目标 [SqlDriver]。
     * @param pragmaSql 要执行的 `PRAGMA` 语句。
     */
    private fun queryPragmaLong(driver: SqlDriver, pragmaSql: String): Long {
        return driver.executeQuery(
            identifier = null,
            sql = pragmaSql,
            mapper = { cursor ->
                val value = if (cursor.next().value) cursor.getLong(0) ?: -1L else -1L
                QueryResult.Value(value)
            },
            parameters = 0,
        ).value
    }

    /**
     * 计算耗时样本的指定分位数。
     *
     * @param samples 耗时样本列表（微秒）。
     * @param p 目标分位点（例如 50 或 95）。
     */
    private fun percentile(samples: List<Long>, p: Int): Long {
        val sorted = samples.sorted()
        val index = (ceil(p / 100.0 * sorted.size).toInt() - 1).coerceIn(0, sorted.lastIndex)
        return sorted[index]
    }

    /**
     * 通过 `Unsafe` 分配无需调用 Android 桩构造函数的 [Context] 实例，仅用于构造 `SupportSQLiteOpenHelper.Configuration`。
     */
    private fun allocateStubContext(): Context {
        val unsafeClass = Class.forName("sun.misc.Unsafe")
        val unsafeField = unsafeClass.getDeclaredField("theUnsafe").apply { isAccessible = true }
        val unsafe = unsafeField.get(null)
        val allocateMethod = unsafeClass.getMethod("allocateInstance", Class::class.java)
        return allocateMethod.invoke(unsafe, AppApplication::class.java) as Context
    }

    /**
     * 创建空操作的 [SupportSQLiteOpenHelper] 动态代理，避免宿主机测试触发真实 Android SQLite 原生库加载。
     */
    private fun createNoOpOpenHelper(): SupportSQLiteOpenHelper {
        return Proxy.newProxyInstance(
            SupportSQLiteOpenHelper::class.java.classLoader,
            arrayOf(SupportSQLiteOpenHelper::class.java),
        ) { _, method, _ ->
            when (method.returnType) {
                Boolean::class.javaPrimitiveType -> false
                Int::class.javaPrimitiveType -> 0
                Long::class.javaPrimitiveType -> 0L
                else -> null
            }
        } as SupportSQLiteOpenHelper
    }

    /**
     * 创建用于记录 `onConfigure` 调用顺序的 [SupportSQLiteDatabase] 动态代理。
     *
     * @param recordedEvents 按顺序记录调用事件的列表。
     * @param cursorClosedCount 记录 `query(...)` 返回的 [Cursor] 被关闭次数的计数器。
     */
    private fun createRecordingDatabase(
        recordedEvents: MutableList<String>,
        cursorClosedCount: AtomicInteger,
    ): SupportSQLiteDatabase {
        val fakeCursor = Proxy.newProxyInstance(
            Cursor::class.java.classLoader,
            arrayOf(Cursor::class.java),
        ) { _, method, _ ->
            when (method.name) {
                "moveToFirst" -> true
                "close" -> {
                    cursorClosedCount.incrementAndGet()
                    Unit
                }
                "isClosed" -> cursorClosedCount.get() > 0
                else -> when (method.returnType) {
                    Boolean::class.javaPrimitiveType -> false
                    Int::class.javaPrimitiveType -> 0
                    Long::class.javaPrimitiveType -> 0L
                    else -> null
                }
            }
        } as Cursor

        return Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java),
        ) { _, method, args ->
            when (method.name) {
                "enableWriteAheadLogging" -> {
                    recordedEvents.add("enableWriteAheadLogging")
                    true
                }
                "execSQL" -> {
                    val sql = args?.firstOrNull()?.toString().orEmpty()
                    recordedEvents.add("execSQL:$sql")
                    Unit
                }
                "query" -> {
                    val sql = args?.firstOrNull()?.toString().orEmpty()
                    recordedEvents.add("query:$sql")
                    fakeCursor
                }
                else -> when (method.returnType) {
                    Boolean::class.javaPrimitiveType -> false
                    Int::class.javaPrimitiveType -> 0
                    Long::class.javaPrimitiveType -> 0L
                    else -> null
                }
            }
        } as SupportSQLiteDatabase
    }

    /**
     * 持有单条持久 SQLite [Connection] 的 [JdbcDriver]，避免文件库每次查询重复建连，贴近 Android `SQLiteConnectionPool` 连接复用行为。
     *
     * @param url SQLite JDBC 连接串。
     * @param properties 建连时应用的 PRAGMA 属性。
     */
    private class PersistentConnectionSqliteDriver(
        url: String,
        properties: Properties,
    ) : JdbcDriver() {
        private val connection: Connection = DriverManager.getConnection(url, properties)

        override fun getConnection(): Connection = connection

        override fun closeConnection(connection: Connection) = Unit

        override fun addListener(vararg queryKeys: String, listener: Query.Listener) = Unit

        override fun removeListener(vararg queryKeys: String, listener: Query.Listener) = Unit

        override fun notifyListeners(vararg queryKeys: String) = Unit

        override fun close() {
            connection.close()
        }
    }

    private companion object {
        const val BENCHMARK_SEED_COUNT = 128
        const val BENCHMARK_READER_COUNT = 4
        const val BENCHMARK_READS_PER_READER = 40
        const val BENCHMARK_TOUCH_BATCH_SIZE = 32
    }
}
