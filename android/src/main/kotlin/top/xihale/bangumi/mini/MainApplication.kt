package top.xihale.bangumi.mini

import android.content.ComponentCallbacks2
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

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        @Suppress("DEPRECATION")
        when {
            level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND ||
                level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL -> {
                trimAppMemory(clearAll = true)
            }
            level == ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN ||
                level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> {
                trimAppMemory(clearAll = false)
            }
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        trimAppMemory(clearAll = true)
    }
}