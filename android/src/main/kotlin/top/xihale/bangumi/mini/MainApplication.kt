package top.xihale.bangumi.mini

import android.app.Activity
import android.content.ComponentCallbacks2
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import top.xihale.bangumi.mini.shared.libnative.AppApplication
import top.xihale.bangumi.mini.shared.libnative.AppForegroundState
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
    private val mainHandler = Handler(Looper.getMainLooper())
    private var startedActivityCount = 0
    private val backgroundTrimRunnable = Runnable {
        if (startedActivityCount == 0) {
            trimAppMemory(clearAll = true)
        }
    }

    override fun onCreate() {
        super.onCreate()
        ensureKoinStarted()
        registerForegroundCallbacks()
        warmupScope.launch {
            // 与 MainActivity 首帧并行预热 DataStore 并触发 SQLite 建连，避免首页缓存读取时才冷打开磁盘
            runCatching { System.datastore.data.first() }.getOrNull()
            runCatching { System.database.cacheEntryQueries.countEntries().executeAsOne() }.getOrNull()
        }
        warmupScope.launch {
            // 并行预热抗 SNI TLS 引擎（Conscrypt 与系统信任库），避免首次网络请求在同步锁上阻塞
            runCatching { System.warmupTlsEngine() }.getOrNull()
        }
    }

    /**
     * 注册 Activity 生命周期回调以追踪应用前后台切换，在退后台后延迟主动释放内存缓存与空闲连接。
     */
    private fun registerForegroundCallbacks() {
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit

            override fun onActivityStarted(activity: Activity) {
                val wasBackground = startedActivityCount == 0
                startedActivityCount += 1
                if (wasBackground) {
                    mainHandler.removeCallbacks(backgroundTrimRunnable)
                    AppForegroundState.setForeground(true)
                }
            }

            override fun onActivityResumed(activity: Activity) = Unit

            override fun onActivityPaused(activity: Activity) = Unit

            override fun onActivityStopped(activity: Activity) {
                startedActivityCount = (startedActivityCount - 1).coerceAtLeast(0)
                if (startedActivityCount == 0 && !activity.isChangingConfigurations) {
                    AppForegroundState.setForeground(false)
                    mainHandler.removeCallbacks(backgroundTrimRunnable)
                    mainHandler.postDelayed(backgroundTrimRunnable, BACKGROUND_TRIM_DELAY_MILLIS)
                }
            }

            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

            override fun onActivityDestroyed(activity: Activity) = Unit
        })
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        @Suppress("DEPRECATION")
        when {
            level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN ||
                level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL -> {
                trimAppMemory(clearAll = true)
            }
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> {
                trimAppMemory(clearAll = false)
            }
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        trimAppMemory(clearAll = true)
    }

    private companion object {
        const val BACKGROUND_TRIM_DELAY_MILLIS = 5_000L
    }
}