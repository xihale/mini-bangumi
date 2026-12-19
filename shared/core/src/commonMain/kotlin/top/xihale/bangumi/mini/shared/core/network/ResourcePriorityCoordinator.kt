package top.xihale.bangumi.mini.shared.core.network

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withTimeoutOrNull

/**
 * 进程级资源优先级协调器。
 *
 * 通过维护当前活跃的关键请求计数，让低优先级任务（如媒体图片加载、后台预取）
 * 在关键路径请求（如条目详情与收藏状态）进行中时短暂退让，避免争抢带宽与连接池。
 */
object ResourcePriorityCoordinator {

    /**
     * 低优先级任务等待关键路径空闲的默认超时时间（毫秒）。
     */
    const val DEFAULT_CRITICAL_WAIT_TIMEOUT_MS = 600L

    private val _activeCriticalCount = MutableStateFlow(0)

    /**
     * 当前活跃的关键路径任务计数流。
     */
    val activeCriticalCount: StateFlow<Int> = _activeCriticalCount.asStateFlow()

    /**
     * 当前是否存在尚未完成的关键路径任务。
     */
    val hasActiveCritical: Boolean
        get() = _activeCriticalCount.value > 0

    /**
     * 在关键路径作用域内执行挂起任务。
     *
     * 进入时原子递增活跃计数，退出时（含异常与取消）在 `finally` 中递减，确保计数不会泄漏。
     *
     * @param block 需要以关键优先级执行的挂起代码块。
     */
    suspend fun <T> withCriticalTask(block: suspend () -> T): T {
        _activeCriticalCount.update { it + 1 }
        return try {
            block()
        } finally {
            _activeCriticalCount.update { (it - 1).coerceAtLeast(0) }
        }
    }

    /**
     * 等待当前活跃的关键路径任务全部完成，或在超时后继续执行。
     *
     * 若当前没有活跃的关键路径任务，会立即返回 `true`。
     *
     * @param timeoutMs 最大等待超时时间（毫秒），默认使用 [DEFAULT_CRITICAL_WAIT_TIMEOUT_MS]。
     * @return 在超时前进入空闲状态返回 `true`，超时返回 `false`。
     */
    suspend fun awaitCriticalIdle(
        timeoutMs: Long = DEFAULT_CRITICAL_WAIT_TIMEOUT_MS,
    ): Boolean {
        if (_activeCriticalCount.value == 0) {
            return true
        }
        return withTimeoutOrNull(timeoutMs) {
            _activeCriticalCount.first { it == 0 }
        } != null
    }
}
