package top.xihale.bangumi.mini.shared.core.mvi

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * 单通道防重入变更守卫。
 *
 * 当变更任务正在执行时，后续并发调用会被立即忽略，避免双击或竞态触发重复写请求；
 * 无论任务正常完成、抛出异常还是协程被取消，锁都会在结束时可靠释放。
 */
class SingleFlightMutationGuard {
    private val mutex = Mutex()

    /**
     * 当前是否存在正在执行的变更任务。
     */
    val isRunning: Boolean
        get() = mutex.isLocked

    /**
     * 尝试以非挂起方式获取单通道执行锁。
     *
     * @return 成功获取锁返回 `true`；若已有任务正在执行则返回 `false`。
     */
    fun tryAcquire(): Boolean = mutex.tryLock()

    /**
     * 释放由 [tryAcquire] 获取的执行锁。
     */
    fun release() {
        if (mutex.isLocked) {
            mutex.unlock()
        }
    }

    /**
     * 仅在当前空闲时执行 [block]，若已有任务在途则直接忽略并返回 `null`。
     *
     * @param R 业务返回值类型。
     * @param block 需要在单通道保护下执行的挂起变更逻辑。
     * @return 若成功执行则返回 [block] 的结果；若被防重入拦截则返回 `null`。
     */
    suspend inline fun <R> runIfIdle(block: suspend () -> R): R? {
        if (!tryAcquire()) return null
        return try {
            block()
        } finally {
            release()
        }
    }
}

/**
 * 按业务键隔离的并发防重入变更守卫。
 *
 * 同一 [key] 在途时会忽略重复触发，而不同 [key] 之间可以并发执行互不阻塞；
 * 无论任务正常完成、失败还是被取消，均在 [NonCancellable] 上下文中释放对应键。
 *
 * @param K 用于区分并发目标的业务键类型。
 */
class KeyedMutationGuard<K : Any> {
    private val mutex = Mutex()
    private val inFlightKeys = mutableSetOf<K>()

    /**
     * 查询指定 [key] 当前是否已有在途任务。
     *
     * @param key 目标业务键。
     * @return 若该键正在执行则返回 `true`，否则返回 `false`。
     */
    suspend fun isRunning(key: K): Boolean = mutex.withLock {
        key in inFlightKeys
    }

    /**
     * 尝试占用指定 [key] 的执行锁。
     *
     * @param key 目标业务键。
     * @return 若占用成功返回 `true`；若该键已在执行则返回 `false`。
     */
    suspend fun tryAcquire(key: K): Boolean = mutex.withLock {
        inFlightKeys.add(key)
    }

    /**
     * 释放指定 [key] 的执行锁，保证在协程取消场景下也能清理状态。
     *
     * @param key 目标业务键。
     */
    suspend fun release(key: K) {
        withContext(NonCancellable) {
            mutex.withLock {
                inFlightKeys.remove(key)
            }
        }
    }

    /**
     * 仅在指定 [key] 空闲时执行 [block]，同一键在途时忽略本次调用并返回 `null`。
     *
     * @param R 业务返回值类型。
     * @param key 目标业务键。
     * @param block 需要在按键互斥保护下执行的挂起变更逻辑。
     * @return 若成功执行则返回 [block] 的结果；若该键已有在途任务则返回 `null`。
     */
    suspend inline fun <R> runIfIdle(
        key: K,
        block: suspend () -> R,
    ): R? {
        if (!tryAcquire(key)) return null
        return try {
            block()
        } finally {
            release(key)
        }
    }
}
