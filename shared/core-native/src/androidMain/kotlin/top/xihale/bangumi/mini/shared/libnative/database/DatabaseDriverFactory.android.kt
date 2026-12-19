package top.xihale.bangumi.mini.shared.libnative.database

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import top.xihale.bangumi.mini.shared.libnative.application
import top.xihale.bangumi.mini.shared.native.AppDatabase

actual object DatabaseDriverFactory {
    actual fun createDriver(): SqlDriver {
        return AndroidSqliteDriver(AppDatabase.Schema, application, "bgm.db")
    }
}