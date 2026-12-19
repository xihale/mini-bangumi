package top.xihale.bangumi.mini

import top.xihale.bangumi.mini.shared.libnative.AppApplication
import top.xihale.bangumi.mini.shared.libnative.System
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * [MainApplication]
 *
 * @author why
 * @since 2025/1/13
 */
class MainApplication : AppApplication() {
    private val warmupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        ensureKoinStarted()
        warmupScope.launch {
            // 与 MainActivity 首帧并行预热 DataStore 并触发 SQLite 建连，避免首页缓存读取时才冷打开磁盘
            runCatching { System.datastore.data.first() }.getOrNull()
            runCatching { System.database.cacheEntryQueries.countEntries().executeAsOne() }.getOrNull()
        }
    }
}