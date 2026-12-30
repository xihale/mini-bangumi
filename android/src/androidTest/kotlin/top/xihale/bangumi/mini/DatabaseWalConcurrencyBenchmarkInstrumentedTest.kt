package top.xihale.bangumi.mini

import android.content.Context
import android.util.Log
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import top.xihale.bangumi.mini.shared.libnative.database.DatabaseDriverFactory
import top.xihale.bangumi.mini.shared.native.AppDatabase
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.ceil

/**
 * 可重复执行的 Android SQLite 并发读写基准测试：对比默认 [AndroidSqliteDriver]（改造前）与
 * 启用 WAL + `NORMAL` 同步模式（改造后）在持续 `upsert` 与 `touchAccessBatch` 写入期间
 * `cacheEntryQueries.selectByKey` 的 p50 / p95 延迟。
 */
@RunWith(AndroidJUnit4::class)
class DatabaseWalConcurrencyBenchmarkInstrumentedTest {

    @Test
    fun benchmark_walWithNormalSyncImprovesConcurrentSelectByKeyLatencyDuringWrites() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val beforeDbName = "bgm_benchmark_before.db"
        val afterDbName = "bgm_benchmark_after.db"
        deleteDatabaseFiles(context, beforeDbName)
        deleteDatabaseFiles(context, afterDbName)

        try {
            // 改造前基线：默认 AndroidSqliteDriver（无 WAL 回调）
            val beforeDriver = AndroidSqliteDriver(AppDatabase.Schema, context, beforeDbName)
            val beforeLatenciesUs = try {
                runConcurrentReadWriteWorkload(AppDatabase(beforeDriver))
            } finally {
                beforeDriver.close()
            }

            // 改造后实现：复用 DatabaseDriverFactory.createDriver() 的 WAL + NORMAL + busy_timeout 回调
            val productionDriver = DatabaseDriverFactory.createDriver() as AndroidSqliteDriver
            val productionCallback = extractCallback(productionDriver)
            productionDriver.close()

            val afterDriver = AndroidSqliteDriver(
                schema = AppDatabase.Schema,
                context = context,
                name = afterDbName,
                callback = productionCallback,
            )
            val afterLatenciesUs = try {
                runConcurrentReadWriteWorkload(AppDatabase(afterDriver))
            } finally {
                afterDriver.close()
            }

            val beforeP50Ms = percentile(beforeLatenciesUs, 50) / 1_000.0
            val beforeP95Ms = percentile(beforeLatenciesUs, 95) / 1_000.0
            val afterP50Ms = percentile(afterLatenciesUs, 50) / 1_000.0
            val afterP95Ms = percentile(afterLatenciesUs, 95) / 1_000.0

            val summary = "BENCHMARK AndroidSqliteDriver concurrent selectByKey during upsert/touchAccessBatch: " +
                "before(default) p50=${"%.2f".format(beforeP50Ms)}ms p95=${"%.2f".format(beforeP95Ms)}ms | " +
                "after(WAL+NORMAL) p50=${"%.2f".format(afterP50Ms)}ms p95=${"%.2f".format(afterP95Ms)}ms"
            Log.i(TAG, summary)
            println(summary)

            assertTrue(
                "Expected WAL + NORMAL synchronous mode to reduce concurrent selectByKey p95 latency ($summary)",
                afterP95Ms < beforeP95Ms,
            )
        } finally {
            deleteDatabaseFiles(context, beforeDbName)
            deleteDatabaseFiles(context, afterDbName)
        }
    }

    /**
     * 在持续执行 `upsert` 与 `touchAccessBatch` 写事务期间，并发测量 `cacheEntryQueries.selectByKey` 读取延迟。
     *
     * @param db 目标 [AppDatabase] 实例。
     */
    private suspend fun runConcurrentReadWriteWorkload(db: AppDatabase): List<Long> = coroutineScope {
        val now = 1_700_000_000_000L
        db.cacheEntryQueries.transaction {
            for (i in 0 until SEED_COUNT) {
                db.cacheEntryQueries.upsert(
                    cacheKey = "bench:key:$i",
                    namespace = "subject",
                    scope = 0L,
                    tags = "|anime|bench|",
                    schemaVersion = 1L,
                    createdAt = now,
                    staleAt = now + 60_000L,
                    expiresAt = now + 600_000L,
                    lastAccessAt = now,
                    sizeBytes = 2048L,
                    fileName = "bench_$i.bin",
                )
            }
        }

        val writerActive = AtomicBoolean(true)
        val writerStarted = CountDownLatch(1)
        val errors = CopyOnWriteArrayList<Throwable>()

        val writerJob = async(Dispatchers.IO) {
            var iteration = 0L
            while (writerActive.get()) {
                try {
                    val ts = now + iteration
                    db.cacheEntryQueries.transaction {
                        val writeKey = "bench:write:${iteration % 32}"
                        db.cacheEntryQueries.upsert(
                            cacheKey = writeKey,
                            namespace = "timeline",
                            scope = 0L,
                            tags = "|timeline|hot|",
                            schemaVersion = 1L,
                            createdAt = ts,
                            staleAt = ts + 60_000L,
                            expiresAt = ts + 600_000L,
                            lastAccessAt = ts,
                            sizeBytes = 4096L,
                            fileName = "write_${iteration % 32}.bin",
                        )
                        db.cacheEntryQueries.deleteTagsByKey(writeKey)
                        db.cacheEntryQueries.insertTag(tag = "timeline", cacheKey = writeKey)
                        db.cacheEntryQueries.insertTag(tag = "hot", cacheKey = writeKey)

                        for (offset in 0 until TOUCH_BATCH_SIZE) {
                            val touchKey = "bench:key:${((iteration * 7 + offset) % SEED_COUNT).toInt()}"
                            db.cacheEntryQueries.touchAccess(lastAccessAt = ts, cacheKey = touchKey)
                        }
                    }
                    writerStarted.countDown()
                    iteration++
                } catch (t: Throwable) {
                    errors.add(t)
                    break
                }
            }
        }

        assertTrue("Benchmark writer failed to start", writerStarted.await(5, TimeUnit.SECONDS))

        val latenciesUs = List(READER_COUNT) { readerIndex ->
            async(Dispatchers.IO) {
                val samples = ArrayList<Long>(READS_PER_READER)
                for (i in 0 until READS_PER_READER) {
                    val key = "bench:key:${(readerIndex * 31 + i) % SEED_COUNT}"
                    val startNanos = System.nanoTime()
                    val row = db.cacheEntryQueries.selectByKey(key).executeAsOneOrNull()
                    val elapsedUs = TimeUnit.NANOSECONDS.toMicros(System.nanoTime() - startNanos)
                    assertNotNull("Expected seeded CacheEntry for $key", row)
                    samples.add(elapsedUs)
                }
                samples
            }
        }.awaitAll().flatten()

        writerActive.set(false)
        writerJob.await()
        assertTrue("Unexpected SQLite errors during benchmark: $errors", errors.isEmpty())
        latenciesUs
    }

    /**
     * 从 [AndroidSqliteDriver] 中提取其配置的 [SupportSQLiteOpenHelper.Callback]。
     *
     * @param driver 生产工厂创建的 [AndroidSqliteDriver]。
     */
    private fun extractCallback(driver: AndroidSqliteDriver): SupportSQLiteOpenHelper.Callback {
        val openHelperField = AndroidSqliteDriver::class.java.getDeclaredField("openHelper").apply {
            isAccessible = true
        }
        val openHelper = openHelperField.get(driver)
        var currentClass: Class<*>? = openHelper.javaClass
        while (currentClass != null) {
            for (field in currentClass.declaredFields) {
                if (SupportSQLiteOpenHelper.Callback::class.java.isAssignableFrom(field.type)) {
                    field.isAccessible = true
                    return field.get(openHelper) as SupportSQLiteOpenHelper.Callback
                }
            }
            currentClass = currentClass.superclass
        }
        error("Unable to extract SupportSQLiteOpenHelper.Callback from ${openHelper.javaClass.name}")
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
     * 清理基准测试数据库及其 `-wal`、`-shm`、`-journal` 伴生文件。
     *
     * @param context 应用 [Context]。
     * @param name 数据库文件名。
     */
    private fun deleteDatabaseFiles(context: Context, name: String) {
        context.deleteDatabase(name)
        val base = context.getDatabasePath(name)
        listOf("", "-wal", "-shm", "-journal").forEach { suffix ->
            File("${base.absolutePath}$suffix").delete()
        }
    }

    private companion object {
        const val TAG = "WalConcurrencyBenchmark"
        const val SEED_COUNT = 128
        const val READER_COUNT = 4
        const val READS_PER_READER = 80
        const val TOUCH_BATCH_SIZE = 32
    }
}
