package top.xihale.bangumi.mini

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import top.xihale.bangumi.mini.shared.libnative.database.DatabaseDriverFactory
import top.xihale.bangumi.mini.shared.native.AppDatabase

/**
 * Android 真机/模拟器 SQLite WAL、`NORMAL` 同步模式与历史迁移集成测试。
 */
@RunWith(AndroidJUnit4::class)
class DatabaseWalConfigurationInstrumentedTest {

    @Test
    fun createDriver_opensBgmDbWithWalNormalSynchronousAndBusyTimeout() {
        val driver = DatabaseDriverFactory.createDriver()
        try {
            val database = AppDatabase(driver)
            // 触发真实 SQLite 打开并验证表查询可用
            database.cacheEntryQueries.countEntries().executeAsOne()

            assertEquals("wal", queryPragmaString(driver, "PRAGMA journal_mode").lowercase())
            assertEquals(1L, queryPragmaLong(driver, "PRAGMA synchronous"))
            assertEquals(5_000L, queryPragmaLong(driver, "PRAGMA busy_timeout"))
        } finally {
            driver.close()
        }
    }

    @Test
    fun createDriverCallback_migratesV1DatabaseToCurrentSchemaWithWalAndNormalSynchronous() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val migrationDbName = "bgm_migration_wal_test.db"
        deleteDatabaseFiles(context, migrationDbName)

        try {
            val dbFile = context.getDatabasePath(migrationDbName)
            dbFile.parentFile?.mkdirs()

            // 构造 v1 数据库并写入存量数据
            SQLiteDatabase.openOrCreateDatabase(dbFile, null).use { v1Db ->
                v1Db.execSQL(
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
                    """.trimIndent()
                )
                v1Db.execSQL(
                    """
                    CREATE TABLE SqlCookie (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        name TEXT NOT NULL,
                        domain TEXT NOT NULL,
                        path TEXT,
                        expires INTEGER,
                        cookie TEXT
                    );
                    """.trimIndent()
                )
                v1Db.execSQL(
                    """
                    CREATE TABLE SqlHistory (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        keyword TEXT NOT NULL UNIQUE,
                        timestamp INTEGER NOT NULL
                    );
                    """.trimIndent()
                )
                v1Db.execSQL(
                    """
                    CREATE TABLE SqlSerializable (
                        key TEXT NOT NULL PRIMARY KEY,
                        value TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    );
                    """.trimIndent()
                )
                v1Db.execSQL(
                    "INSERT INTO SqlSerializable(key, value, createdAt) VALUES ('migrated_key', 'migrated_value', 1000);"
                )
                v1Db.execSQL(
                    "INSERT INTO SqlHistory(keyword, timestamp) VALUES ('steins;gate', 1000);"
                )
                v1Db.version = 1
            }

            // 复用生产 DatabaseDriverFactory.createDriver() 所配置的同一 Callback 打开并升级该库
            val productionDriver = DatabaseDriverFactory.createDriver() as AndroidSqliteDriver
            val productionCallback = extractCallback(productionDriver)
            productionDriver.close()

            val migratedDriver = AndroidSqliteDriver(
                schema = AppDatabase.Schema,
                context = context,
                name = migrationDbName,
                callback = productionCallback,
            )
            try {
                val database = AppDatabase(migratedDriver)
                assertEquals(
                    "migrated_value",
                    database.appSerializableQueries.selectByKey("migrated_key").executeAsOneOrNull()?.value_,
                )
                assertEquals(
                    listOf("steins;gate"),
                    database.appSearchHistoryQueries.queryAllHistory().executeAsList().map { it.keyword },
                )

                // 验证迁移后的 PRAGMA 配置生效
                assertEquals("wal", queryPragmaString(migratedDriver, "PRAGMA journal_mode").lowercase())
                assertEquals(1L, queryPragmaLong(migratedDriver, "PRAGMA synchronous"))
                assertEquals(5_000L, queryPragmaLong(migratedDriver, "PRAGMA busy_timeout"))

                // 验证 2.sqm / 3.sqm 新增表可正常读写
                database.cacheEntryQueries.upsert(
                    cacheKey = "subject:42",
                    namespace = "subject",
                    scope = 0L,
                    tags = "|anime|",
                    schemaVersion = 1L,
                    createdAt = 1_000L,
                    staleAt = 2_000L,
                    expiresAt = 3_000L,
                    lastAccessAt = 1_500L,
                    sizeBytes = 256L,
                    fileName = "subject_42.bin",
                )
                database.cacheEntryQueries.insertTag(tag = "anime", cacheKey = "subject:42")
                assertNotNull(database.cacheEntryQueries.selectByKey("subject:42").executeAsOneOrNull())
                assertEquals(1, database.cacheEntryQueries.selectByTag("anime").executeAsList().size)
            } finally {
                migratedDriver.close()
            }
        } finally {
            deleteDatabaseFiles(context, migrationDbName)
        }
    }

    /**
     * 查询返回单行文本的 SQLite `PRAGMA`。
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
     * 查询返回单行整数的 SQLite `PRAGMA`。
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
     * 清理测试数据库及其 `-wal`、`-shm`、`-journal` 伴生文件。
     *
     * @param context 应用 [Context]。
     * @param name 数据库文件名。
     */
    private fun deleteDatabaseFiles(context: Context, name: String) {
        context.deleteDatabase(name)
        val base = context.getDatabasePath(name)
        listOf("", "-wal", "-shm", "-journal").forEach { suffix ->
            java.io.File("${base.absolutePath}$suffix").delete()
        }
    }
}
