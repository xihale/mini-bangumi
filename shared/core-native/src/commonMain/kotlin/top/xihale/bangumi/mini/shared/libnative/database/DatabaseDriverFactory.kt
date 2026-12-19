package top.xihale.bangumi.mini.shared.libnative.database

import app.cash.sqldelight.db.SqlDriver

expect object DatabaseDriverFactory {
    fun createDriver(): SqlDriver
}