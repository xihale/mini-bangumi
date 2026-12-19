package top.xihale.bangumi.mini.shared.data.cache

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * 协程安全的并发请求去重器（Single-Flight）。
 *
 * 当多个协程同时请求相同的 [key] 时，实际业务函数 [block] 仅会执行一次，其余等待者
 * 共享同一结果或异常。单个等待者被取消不会影响其他活跃等待者；只有当所有等待者
 * 均取消时才会取消底层任务并立即清理状态，保证后续重试可以重新发起请求。
 *
 * @param scope 用于托管底层飞行任务生命周期的协程作用域。
 */
class SingleFlight(
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    private val mutex = Mutex()
    private val flights = mutableMapOf<String, Flight<*>>()

    /**
     * 当前正在执行的飞行请求数量。
     */
    suspend fun activeCount(): Int = mutex.withLock { flights.size }

    /**
     * 在去重保护下执行指定键的挂起任务。
     *
     * @param T 返回结果类型。
     * @param key 请求唯一标识键。
     * @param block 实际执行的挂起加载逻辑。
     * @return 任务执行结果。
     */
    @Suppress("UNCHECKED_CAST")
    suspend fun <T> execute(
        key: String,
        block: suspend () -> T,
    ): T {
        var isOwner = false
        val flight: Flight<T> = mutex.withLock {
            val existing = flights[key]
            if (existing != null) {
                existing.waiters += 1
                existing as Flight<T>
            } else {
                isOwner = true
                val created = Flight<T>(waiters = 1)
                flights[key] = created
                created
            }
        }

        if (isOwner) {
            flight.job = scope.launch {
                try {
                    val value = block()
                    // 先移除飞行表再唤醒等待者，确保 execute() 返回后 activeCount() 为 0 且重试不会复用已完成任务
                    removeFlight(key, flight)
                    flight.deferred.complete(value)
                } catch (throwable: Throwable) {
                    removeFlight(key, flight)
                    flight.deferred.completeExceptionally(throwable)
                    if (throwable is CancellationException) {
                        throw throwable
                    }
                } finally {
                    removeFlight(key, flight)
                }
            }
        }

        return try {
            flight.deferred.await()
        } finally {
            withContext(NonCancellable) {
                val jobToCancel: Job? = mutex.withLock {
                    flight.waiters -= 1
                    if (flight.waiters <= 0 && !flight.deferred.isCompleted) {
                        if (flights[key] === flight) {
                            flights.remove(key)
                        }
                        flight.job
                    } else {
                        null
                    }
                }
                jobToCancel?.cancel()
            }
        }
    }

    private suspend fun removeFlight(key: String, flight: Flight<*>) {
        withContext(NonCancellable) {
            mutex.withLock {
                if (flights[key] === flight) {
                    flights.remove(key)
                }
            }
        }
    }

    private class Flight<T>(
        var waiters: Int,
    ) {
        val deferred = CompletableDeferred<T>()
        var job: Job? = null
    }
}
