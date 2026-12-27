package top.xihale.bangumi.mini.shared.data.cache

import top.xihale.bangumi.mini.shared.core.network.ResourcePriorityCoordinator
import top.xihale.bangumi.mini.shared.core.types.cache.CacheDefaults
import top.xihale.bangumi.mini.shared.core.types.cache.CacheNamespace
import top.xihale.bangumi.mini.shared.core.types.cache.CacheScope
import top.xihale.bangumi.mini.shared.core.utils.debugLog
import top.xihale.bangumi.mini.shared.data.manager.app.AppEvent
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.repository.DatabaseRepository
import top.xihale.bangumi.mini.shared.libnative.System
import kotlinx.atomicfu.atomic
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 缓存失效与维护协调器。
 *
 * 订阅 [PersonalStateStore] 的全局业务事件并按标签/命名空间联动失效多级缓存，
 * 同时提供启动期过期清理、孤儿文件回收及用户作用域清理能力。
 *
 * @param multiLevelCache 多级缓存门面。
 * @param diskCacheStore L2 磁盘缓存存储，用于启动期孤儿文件回收。
 * @param personalStateStore 全局个人状态事件源。
 * @param databaseRepository 本地数据库仓库，用于清理过期的可序列化条目。
 * @param ioDispatcher 后台维护与事件监听调度器，默认取 [Dispatchers.IO]。
 * @param scope 监听事件流的协程作用域，默认使用独立 [SupervisorJob] + [ioDispatcher]。
 * @param nowMillis 当前时间戳提供函数，默认取 [System.currentTimeMillis]。
 * @param onMyCollectionMutated 本地收藏发生变更时的回调，用于立即重置已登录用户收藏快照新鲜度。
 * @param onUserScopeCleared 清理用户作用域时的回调，用于同步清理内存中的用户收藏快照缓存。
 */
class CacheInvalidationCoordinator(
    private val multiLevelCache: MultiLevelCache,
    private val diskCacheStore: DiskCacheStore,
    private val personalStateStore: PersonalStateStore,
    private val databaseRepository: DatabaseRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + ioDispatcher),
    private val nowMillis: () -> Long = { System.currentTimeMillis() },
    private val onMyCollectionMutated: suspend () -> Unit = {},
    private val onUserScopeCleared: suspend () -> Unit = {},
) {
    private val started = atomic(false)

    /**
     * 启动对 [PersonalStateStore.events] 的幂等监听，多次调用仅订阅一次。
     */
    fun start() {
        if (!started.compareAndSet(expect = false, update = true)) return
        scope.launch {
            personalStateStore.events
                .catch { debugLog { it } }
                .collect { event ->
                    runCatching { handleEvent(event) }
                        .onFailure { debugLog { it } }
                }
        }
    }

    /**
     * 执行启动期轻量缓存维护任务：清理过期条目、回收无索引孤儿文件及清理旧序列化记录。
     */
    suspend fun performStartupMaintenance() = withContext(ioDispatcher) {
        // 避开关键请求（P0）窗口，避免磁盘清理与详情首屏争抢 IO
        ResourcePriorityCoordinator.awaitCriticalIdle(MAINTENANCE_CRITICAL_WAIT_TIMEOUT_MS)
        runCatching { multiLevelCache.pruneExpired() }
            .onFailure { debugLog { it } }
        ResourcePriorityCoordinator.awaitCriticalIdle(MAINTENANCE_CRITICAL_WAIT_TIMEOUT_MS)
        runCatching { diskCacheStore.cleanupOrphanFiles() }
            .onFailure { debugLog { it } }
        ResourcePriorityCoordinator.awaitCriticalIdle(MAINTENANCE_CRITICAL_WAIT_TIMEOUT_MS)
        runCatching {
            val expireBefore = nowMillis() - CacheDefaults.DEFAULT_TTL_MS
            databaseRepository.deleteExpiredSerializable(expireBefore)
        }.onFailure { debugLog { it } }
        Unit
    }

    /**
     * 清理当前用户作用域下的内存个人状态与多级缓存。
     */
    suspend fun clearUserScope() = withContext(ioDispatcher) {
        personalStateStore.clear()
        ListRefreshDebouncer.shared.clear()
        runCatching { onUserScopeCleared() }
            .onFailure { debugLog { it } }
        runCatching { multiLevelCache.invalidateScope(CacheScope.USER) }
            .onFailure { debugLog { it } }
        Unit
    }

    private suspend fun handleEvent(event: AppEvent) {
        when (event) {
            is AppEvent.SubjectUpdated -> {
                if (event.isMutation) {
                    runCatching { onMyCollectionMutated() }
                        .onFailure { debugLog { it } }
                }
            }

            is AppEvent.UpdateTrackingSuccess -> {
                runCatching { onMyCollectionMutated() }
                    .onFailure { debugLog { it } }
            }

            else -> Unit
        }
        ResourcePriorityCoordinator.awaitCriticalIdle(MAINTENANCE_CRITICAL_WAIT_TIMEOUT_MS)
        when (event) {
            is AppEvent.SubjectUpdated -> {
                multiLevelCache.invalidateTag("subject:${event.id}")
                if (event.isMutation) {
                    multiLevelCache.invalidateTag("my_collection")
                }
                multiLevelCache.invalidateNamespace(CacheNamespace.HOME)
            }

            is AppEvent.UpdateTrackingSuccess -> {
                multiLevelCache.invalidateTag("subject:${event.id}")
                multiLevelCache.invalidateTag("my_collection")
                multiLevelCache.invalidateNamespace(CacheNamespace.HOME)
            }

            is AppEvent.MonoUpdated -> {
                multiLevelCache.invalidateTag("mono:${event.id}")
            }

            is AppEvent.MonoBookmarkChanged -> {
                multiLevelCache.invalidateTag("mono:${event.id}")
                multiLevelCache.invalidateTag("my_mono_collection")
            }

            is AppEvent.TimelineUpdated -> {
                multiLevelCache.invalidateTag("timeline:${event.id}")
            }

            is AppEvent.TimelineDeleted -> {
                multiLevelCache.invalidateTag("timeline:${event.id}")
            }

            is AppEvent.IndexUpdated -> {
                multiLevelCache.invalidateTag("index:${event.id}")
                multiLevelCache.invalidateTag("my_index")
            }

            is AppEvent.IndexDeleted -> {
                multiLevelCache.invalidateTag("index:${event.id}")
                multiLevelCache.invalidateTag("my_index")
            }

            is AppEvent.PublishSuccess -> {
                multiLevelCache.invalidateNamespace(CacheNamespace.HOME)
                if (event.publishAttachId.isNotBlank()) {
                    multiLevelCache.invalidateTag("subject:${event.publishAttachId}")
                    multiLevelCache.invalidateTag("mono:${event.publishAttachId}")
                }
            }
        }
    }

    private companion object {
        const val MAINTENANCE_CRITICAL_WAIT_TIMEOUT_MS = 2_000L
    }
}
