package top.xihale.bangumi.mini.shared.libnative.database

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import top.xihale.bangumi.mini.shared.libnative.application
import top.xihale.bangumi.mini.shared.native.AppDatabase

actual object DatabaseDriverFactory {
    internal const val DATABASE_NAME: String = "bgm.db"
    internal const val SQLITE_BUSY_TIMEOUT_MS: Int = 5_000
    internal const val PRAGMA_SYNCHRONOUS_NORMAL: String = "PRAGMA synchronous = NORMAL"
    internal const val PRAGMA_BUSY_TIMEOUT: String = "PRAGMA busy_timeout = $SQLITE_BUSY_TIMEOUT_MS"

    /**
     * 可选的 [SupportSQLiteOpenHelper.Factory] 覆盖项；为 `null` 时使用 [AndroidSqliteDriver] 默认框架工厂，
     * 仅用于宿主机单元测试捕获驱动配置。
     */
    @Volatile
    internal var openHelperFactory: SupportSQLiteOpenHelper.Factory? = null

    /**
     * 可替换的 [Context] 提供器，默认返回进程级 [application]，便于宿主机单元测试验证 [createDriver] 链路。
     */
    @Volatile
    internal var contextProvider: () -> Context = { application }

    actual fun createDriver(): SqlDriver {
        return createDriver(
            context = contextProvider(),
            name = DATABASE_NAME,
            factory = openHelperFactory,
        )
    }

    /**
     * 创建启用 WAL 与 `NORMAL` 同步模式的 [AndroidSqliteDriver]。
     *
     * @param context 用于打开数据库文件的 Android [Context]。
     * @param name 数据库文件名，默认使用 [DATABASE_NAME]。
     * @param factory 可选的 [SupportSQLiteOpenHelper.Factory] 覆盖项。
     */
    internal fun createDriver(
        context: Context,
        name: String? = DATABASE_NAME,
        factory: SupportSQLiteOpenHelper.Factory? = openHelperFactory,
    ): SqlDriver {
        val callback = createCallback()
        return if (factory != null) {
            AndroidSqliteDriver(
                schema = AppDatabase.Schema,
                context = context,
                name = name,
                factory = factory,
                callback = callback,
            )
        } else {
            AndroidSqliteDriver(
                schema = AppDatabase.Schema,
                context = context,
                name = name,
                callback = callback,
            )
        }
    }

    /**
     * 创建在 `onConfigure` 中启用多连接 WAL、`PRAGMA synchronous = NORMAL` 与 `PRAGMA busy_timeout = 5000`
     * 的 SQLDelight 数据库回调。
     */
    internal fun createCallback(): AndroidSqliteDriver.Callback {
        return object : AndroidSqliteDriver.Callback(AppDatabase.Schema) {
            override fun onConfigure(db: SupportSQLiteDatabase) {
                super.onConfigure(db)
                db.enableWriteAheadLogging()
                db.execSQL(PRAGMA_SYNCHRONOUS_NORMAL)
                db.query(PRAGMA_BUSY_TIMEOUT).use { cursor ->
                    cursor.moveToFirst()
                }
            }
        }
    }
}