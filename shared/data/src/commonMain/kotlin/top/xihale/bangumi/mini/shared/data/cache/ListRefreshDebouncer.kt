package top.xihale.bangumi.mini.shared.data.cache

import androidx.compose.runtime.Immutable
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.serialization.Serializable
import top.xihale.bangumi.mini.shared.core.types.cache.CacheDefaults

/**
 * 列表首屏部分缓存快照。
 *
 * 用于持久化分页列表的首屏数据及后续游标，或好友列表的前 N 项快照。
 *
 * @param T 列表项类型。
 * @param items 缓存的列表项集合。
 * @param nextCursor 下一页加载游标，无后续数据时为 `null`。
 * @param endReached 是否已到达列表末尾。
 */
@Immutable
@Serializable
data class PagingCacheSnapshot<T>(
    val items: List<T> = emptyList(),
    val nextCursor: Int? = null,
    val endReached: Boolean = false,
)

/**
 * 列表后台静默刷新防抖与并发去重器。
 *
 * 同一缓存键在冷却窗口内不重复触发网络刷新，同时确保同一时间只有一个后台刷新任务在执行；
 * 刷新失败后应用较短的退避时间，避免弱网环境下频繁重试。
 */
class ListRefreshDebouncer {
    private val lock = SynchronizedObject()
    private val inFlightKeys = mutableSetOf<String>()
    private val lastSuccessAt = mutableMapOf<String, Long>()
    private val lastFailureAt = mutableMapOf<String, Long>()

    /**
     * 尝试为指定缓存键获取后台刷新执行权。
     *
     * @param key 缓存唯一键。
     * @param cachedCreatedAt 本地缓存写入时间戳（毫秒），用于跨进程重启沿用冷却窗口。
     * @param now 当前时间戳（毫秒）。
     * @param debounceMs 成功刷新后的防抖冷却时长（毫秒）。
     * @param failureBackoffMs 刷新失败后的退避时长（毫秒）。
     * @return 获取成功返回 `true`，否则返回 `false`（调用方应跳过本次刷新）。
     */
    fun tryAcquire(
        key: String,
        cachedCreatedAt: Long = 0L,
        now: Long,
        debounceMs: Long = CacheDefaults.DEFAULT_LIST_REFRESH_DEBOUNCE_MS,
        failureBackoffMs: Long = CacheDefaults.DEFAULT_LIST_CACHE_FAILURE_BACKOFF_MS,
    ): Boolean = synchronized(lock) {
        if (key in inFlightKeys) return@synchronized false

        val lastSuccess = maxOf(lastSuccessAt[key] ?: 0L, cachedCreatedAt)
        if (lastSuccess > 0L && debounceMs > 0L && now - lastSuccess < debounceMs) {
            return@synchronized false
        }

        val lastFailure = lastFailureAt[key] ?: 0L
        if (lastFailure > 0L && failureBackoffMs > 0L && now - lastFailure < failureBackoffMs) {
            return@synchronized false
        }

        inFlightKeys.add(key)
        true
    }

    /**
     * 记录指定缓存键刷新成功并释放执行权。
     *
     * @param key 缓存唯一键。
     * @param now 完成时间戳（毫秒）。
     */
    fun markSuccess(key: String, now: Long) = synchronized(lock) {
        inFlightKeys.remove(key)
        lastSuccessAt[key] = now
        lastFailureAt.remove(key)
    }

    /**
     * 记录指定缓存键刷新失败并释放执行权。
     *
     * @param key 缓存唯一键。
     * @param now 失败时间戳（毫秒）。
     */
    fun markFailure(key: String, now: Long) = synchronized(lock) {
        inFlightKeys.remove(key)
        lastFailureAt[key] = now
    }

    /**
     * 仅释放执行权（例如协程取消时），不更新成功或失败时间。
     *
     * @param key 缓存唯一键。
     */
    fun release(key: String) = synchronized(lock) {
        inFlightKeys.remove(key)
    }

    /**
     * 清除指定缓存键的防抖冷却记录。
     *
     * @param key 缓存唯一键。
     */
    fun resetKey(key: String) = synchronized(lock) {
        lastSuccessAt.remove(key)
        lastFailureAt.remove(key)
    }

    /**
     * 清空全部防抖状态（用于登出或切换账号）。
     */
    fun clear() = synchronized(lock) {
        inFlightKeys.clear()
        lastSuccessAt.clear()
        lastFailureAt.clear()
    }

    companion object {
        /**
         * 进程级共享防抖实例。
         */
        val shared: ListRefreshDebouncer = ListRefreshDebouncer()
    }
}
