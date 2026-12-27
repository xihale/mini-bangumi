package top.xihale.bangumi.mini.shared.data.repository.impl

import app.cash.sqldelight.Query
import app.cash.sqldelight.Transacter
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlPreparedStatement
import kotlinx.atomicfu.atomic
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.native.AppDatabase
import kotlin.coroutines.CoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * [DatabaseRepositoryImpl] I/O 调度器分发与搜索历史事务单元测试。
 */
class DatabaseRepositoryImplTest {

    @Serializable
    private data class SamplePayload(val name: String, val count: Int)

    @Test
    fun allMethodsDispatchSqlDelightQueriesOnConfiguredIoDispatcher() = runBlocking {
        val ioDispatcher = TrackingDispatcher()
        val driver = RecordingSqlDriver(ioDispatcher)
        val repository = DatabaseRepositoryImpl(
            json = Json { ignoreUnknownKeys = true },
            ioDispatcher = ioDispatcher,
            databaseProvider = { AppDatabase(driver) },
        )

        assertFalse(ioDispatcher.executingOnIo.value)

        // 用户读写
        assertEquals(ComposeUser.Empty, repository.fetchCurrentUser())
        repository.sendSaveUser(ComposeUser.Empty)
        repository.sendSaveUser(
            ComposeUser(
                id = 42L,
                username = "tester",
                nickname = "Tester",
            )
        )

        // 基础键值读写
        repository.put("k_str", "hello")
        assertEquals("hello", repository.getString("k_str", "fallback"))

        repository.put("k_bool", true)
        assertEquals(true, repository.getBoolean("k_bool", false))

        repository.put("k_long", 123456789L)
        assertEquals(123456789L, repository.getLong("k_long", 0L))

        repository.put("k_short", 12.toShort())
        assertEquals(12.toShort(), repository.getShort("k_short", 0))

        repository.put("k_int", 99)
        assertEquals(99, repository.getInt("k_int", 0))

        repository.put("k_float", 3.5f)
        assertEquals(3.5f, repository.getFloat("k_float", 0f))

        // 序列化读写
        val payload = SamplePayload(name = "eva", count = 26)
        repository.put("k_obj", payload, SamplePayload.serializer())
        assertEquals(
            payload,
            repository.get("k_obj", SamplePayload("", 0), SamplePayload.serializer()),
        )

        // 缓存清理
        repository.clearSubjectPreviewMappings()
        repository.deleteExpiredSerializable(1_000L)

        // 搜索历史读写
        repository.saveSearchHistory("clannad", timestamp = 100L)
        assertEquals(listOf("clannad"), repository.querySearchHistory())
        repository.deleteSearchHistory("clannad")
        assertTrue(repository.querySearchHistory().isEmpty())
        repository.clearSearchHistory()

        assertTrue(ioDispatcher.dispatchCount.value > 0)
        assertTrue(driver.operations.isNotEmpty())
        assertTrue(driver.operations.all { it.ranOnIoDispatcher })
    }

    @Test
    fun getDeletesCorruptedSerializableRowOnIoDispatcherAndReturnsDefault() = runBlocking {
        val ioDispatcher = TrackingDispatcher()
        val driver = RecordingSqlDriver(ioDispatcher)
        val loggedErrors = mutableListOf<String>()
        val repository = DatabaseRepositoryImpl(
            json = Json { ignoreUnknownKeys = true },
            ioDispatcher = ioDispatcher,
            databaseProvider = { AppDatabase(driver) },
            logError = { loggedErrors += it },
        )

        repository.put("corrupted_key", "{invalid-json")
        val fallback = SamplePayload(name = "default", count = -1)

        val result = repository.get("corrupted_key", fallback, SamplePayload.serializer())

        assertEquals(fallback, result)
        assertFalse(driver.serializableRows.containsKey("corrupted_key"))
        assertTrue(loggedErrors.any { it.contains("corrupted_key") })
        assertTrue(
            driver.operations.any { it.sql.contains("DELETE FROM SqlSerializable WHERE key = ?") && it.ranOnIoDispatcher }
        )
    }

    @Test
    fun saveSearchHistoryDeletesAndInsertsAtomicallyInsideSingleTransactionOnIoDispatcher() = runBlocking {
        val ioDispatcher = TrackingDispatcher()
        val driver = RecordingSqlDriver(ioDispatcher)
        val repository = DatabaseRepositoryImpl(
            json = Json { ignoreUnknownKeys = true },
            ioDispatcher = ioDispatcher,
            databaseProvider = { AppDatabase(driver) },
        )

        repository.saveSearchHistory("steins;gate", timestamp = 100L)
        repository.saveSearchHistory("   ", timestamp = 150L)
        repository.saveSearchHistory("steins;gate", timestamp = 200L)

        // 验证每次保存都在单个事务中先删后插，避免触发 keyword UNIQUE 约束冲突
        assertEquals(3, driver.transactionCount)
        val lastSaveOps = driver.operations.takeLast(2)
        assertTrue(lastSaveOps[0].sql.contains("DELETE FROM SqlHistory"))
        assertTrue(lastSaveOps[0].inTransaction)
        assertTrue(lastSaveOps[0].ranOnIoDispatcher)
        assertTrue(lastSaveOps[1].sql.contains("INSERT INTO SqlHistory"))
        assertTrue(lastSaveOps[1].inTransaction)
        assertTrue(lastSaveOps[1].ranOnIoDispatcher)

        // querySearchHistory 过滤空白关键词并保持倒序
        assertEquals(listOf("steins;gate"), repository.querySearchHistory())
    }

    private class TrackingDispatcher : CoroutineDispatcher() {
        private val delegate = Dispatchers.Default.limitedParallelism(1)
        val dispatchCount = atomic(0)
        val executingOnIo = atomic(false)

        override fun dispatch(context: CoroutineContext, block: Runnable) {
            dispatchCount.incrementAndGet()
            delegate.dispatch(context, Runnable {
                executingOnIo.value = true
                try {
                    block.run()
                } finally {
                    executingOnIo.value = false
                }
            })
        }
    }

    private data class RecordedOp(
        val sql: String,
        val ranOnIoDispatcher: Boolean,
        val inTransaction: Boolean,
    )

    private data class HistoryRow(
        val id: Long,
        val keyword: String,
        val timestamp: Long,
    )

    private class RecordingSqlDriver(
        private val ioDispatcher: TrackingDispatcher,
    ) : SqlDriver {
        val operations = mutableListOf<RecordedOp>()
        val serializableRows = linkedMapOf<String, Pair<String, Long>>()
        private val historyRows = mutableListOf<HistoryRow>()
        private var nextHistoryId = 1L
        private var activeTransaction: Transacter.Transaction? = null
        var transactionCount: Int = 0
            private set

        private fun record(sql: String) {
            val onIo = ioDispatcher.executingOnIo.value
            assertTrue(onIo, "SQLDelight query executed outside ioDispatcher: $sql")
            operations += RecordedOp(
                sql = sql,
                ranOnIoDispatcher = onIo,
                inTransaction = activeTransaction != null,
            )
        }

        override fun close() = Unit

        override fun currentTransaction(): Transacter.Transaction? = activeTransaction

        override fun newTransaction(): QueryResult<Transacter.Transaction> {
            assertTrue(ioDispatcher.executingOnIo.value, "SQLDelight transaction started outside ioDispatcher")
            transactionCount++
            val tx = object : Transacter.Transaction() {
                override val enclosingTransaction: Transacter.Transaction? = activeTransaction
                override fun endTransaction(successful: Boolean): QueryResult<Unit> {
                    activeTransaction = enclosingTransaction
                    return QueryResult.Unit
                }
            }
            activeTransaction = tx
            return QueryResult.Value(tx)
        }

        override fun execute(
            identifier: Int?,
            sql: String,
            parameters: Int,
            binders: (SqlPreparedStatement.() -> Unit)?,
        ): QueryResult<Long> {
            record(sql)
            val bound = CapturingPreparedStatement().apply { binders?.invoke(this) }
            when {
                sql.contains("INSERT OR REPLACE INTO SqlSerializable") -> {
                    val key = bound.strings[0] ?: ""
                    val value = bound.strings[1] ?: ""
                    val createdAt = bound.longs[2] ?: 0L
                    serializableRows[key] = value to createdAt
                }

                sql.contains("DELETE FROM SqlSerializable WHERE key = ?") -> {
                    val key = bound.strings[0] ?: ""
                    serializableRows.remove(key)
                }

                sql.contains("DELETE FROM SqlSerializable WHERE key LIKE 'DB6-%'") -> {
                    serializableRows.keys.removeAll { it.startsWith("DB6-") }
                }

                sql.contains("DELETE FROM SqlSerializable WHERE createdAt < ?") -> {
                    val expireBefore = bound.longs[0] ?: 0L
                    serializableRows.entries.removeAll { it.value.second < expireBefore }
                }

                sql.contains("DELETE FROM SqlHistory") && sql.contains("WHERE keyword = ?") -> {
                    val keyword = bound.strings[0] ?: ""
                    historyRows.removeAll { it.keyword == keyword }
                }

                sql.contains("DELETE FROM SqlHistory") -> {
                    historyRows.clear()
                }

                sql.contains("INSERT INTO SqlHistory") -> {
                    val keyword = bound.strings[0] ?: ""
                    val timestamp = bound.longs[1] ?: 0L
                    check(historyRows.none { it.keyword == keyword }) {
                        "UNIQUE constraint failed: SqlHistory.keyword ($keyword)"
                    }
                    historyRows += HistoryRow(nextHistoryId++, keyword, timestamp)
                }
            }
            return QueryResult.Value(1L)
        }

        override fun <R> executeQuery(
            identifier: Int?,
            sql: String,
            mapper: (SqlCursor) -> QueryResult<R>,
            parameters: Int,
            binders: (SqlPreparedStatement.() -> Unit)?,
        ): QueryResult<R> {
            record(sql)
            val bound = CapturingPreparedStatement().apply { binders?.invoke(this) }
            val cursor = when {
                sql.contains("FROM SqlSerializable WHERE key = ?") -> {
                    val key = bound.strings[0] ?: ""
                    val row = serializableRows[key]
                    if (row == null) {
                        ListCursor(emptyList())
                    } else {
                        ListCursor(listOf(listOf(key, row.first, row.second)))
                    }
                }

                sql.contains("FROM SqlHistory") -> {
                    val sorted = historyRows.sortedByDescending { it.timestamp }
                    ListCursor(sorted.map { listOf(it.id, it.keyword, it.timestamp) })
                }

                sql.contains("SELECT EXISTS(SELECT 1 FROM SqlUser") -> {
                    ListCursor(listOf(listOf(0L)))
                }

                else -> ListCursor(emptyList())
            }
            return mapper(cursor)
        }

        override fun addListener(vararg queryKeys: String, listener: Query.Listener) = Unit
        override fun removeListener(vararg queryKeys: String, listener: Query.Listener) = Unit
        override fun notifyListeners(vararg queryKeys: String) = Unit
    }

    private class CapturingPreparedStatement : SqlPreparedStatement {
        val strings = mutableMapOf<Int, String?>()
        val longs = mutableMapOf<Int, Long?>()

        override fun bindBoolean(index: Int, boolean: Boolean?) {
            longs[index] = if (boolean == true) 1L else 0L
        }

        override fun bindBytes(index: Int, bytes: ByteArray?) = Unit
        override fun bindDouble(index: Int, double: Double?) = Unit
        override fun bindLong(index: Int, long: Long?) {
            longs[index] = long
        }

        override fun bindString(index: Int, string: String?) {
            strings[index] = string
        }
    }

    private class ListCursor(
        private val rows: List<List<Any?>>,
    ) : SqlCursor {
        private var index = -1

        override fun next(): QueryResult<Boolean> {
            index++
            return QueryResult.Value(index < rows.size)
        }

        override fun getBoolean(index: Int): Boolean? = when (val value = rows[this.index][index]) {
            is Boolean -> value
            is Long -> value != 0L
            else -> null
        }

        override fun getBytes(index: Int): ByteArray? = rows[this.index][index] as? ByteArray
        override fun getDouble(index: Int): Double? = rows[this.index][index] as? Double
        override fun getLong(index: Int): Long? = rows[this.index][index] as? Long
        override fun getString(index: Int): String? = rows[this.index][index] as? String
    }
}
