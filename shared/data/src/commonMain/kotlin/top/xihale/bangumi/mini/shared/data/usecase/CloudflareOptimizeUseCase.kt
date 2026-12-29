package top.xihale.bangumi.mini.shared.data.usecase

import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeSetting
import top.xihale.bangumi.mini.shared.data.repository.ChoreRepository
import top.xihale.bangumi.mini.shared.libnative.System
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock

/**
 * Cloudflare 优选并写入配置后的结果摘要。
 *
 * @param topIps 写入 Cloudflare 白名单域名的最优 IP 列表。
 * @param summary 最优节点展示摘要（例如 `ip · rttms (colo)`）。
 * @param updatedAt 更新时间戳（毫秒）。
 */
data class CloudflareOptimizeResult(
    val topIps: List<String>,
    val summary: String,
    val updatedAt: Long,
)

/**
 * Cloudflare 优选探测与热更新协调器。
 *
 * 通过单例 [Mutex] 串行化后台静默优选与手动优选，避免重复发起高并发探测；
 * 仅在探测成功后更新持久化配置并热更新运行期 DNS 映射。
 *
 * @param choreRepository 节点探测数据源。
 * @param userManager 应用配置管理器。
 */
class CloudflareOptimizeUseCase(
    private val choreRepository: ChoreRepository,
    private val userManager: UserManager,
) {
    private val optimizeMutex = Mutex()

    /**
     * 执行 Cloudflare 优选，并将 Top 节点热更新写入 Cloudflare 白名单域名。
     *
     * @param onlyIfAutoDue 为 `true` 时用于后台静默触发：仅在开启自定义解析、未处于失败退避期内，
     * 且从未优选或距上次优选已超过周期时执行；否则（或已有其他优选在跑）直接返回 `Result.success(null)`。
     */
    suspend fun optimizeAndApply(
        onlyIfAutoDue: Boolean = false,
    ): Result<CloudflareOptimizeResult?> {
        if (onlyIfAutoDue) {
            if (!optimizeMutex.tryLock()) return Result.success(null)
            try {
                return runOptimizeAndApply(onlyIfAutoDue = true)
            } finally {
                optimizeMutex.unlock()
            }
        }
        return optimizeMutex.withLock {
            runOptimizeAndApply(onlyIfAutoDue = false)
        }
    }

    /**
     * 判断当前网络配置是否满足自动静默 Cloudflare 优选条件。
     *
     * @param network 当前网络配置。
     * @param nowMillis 当前时间戳（毫秒）。
     */
    internal fun shouldAutoOptimize(
        network: ComposeSetting.NetworkConfig,
        nowMillis: Long = Clock.System.now().toEpochMilliseconds(),
    ): Boolean {
        if (!network.customResolve) return false
        val isAttemptCoolingDown = network.cfLastAttemptAt > 0L &&
            (nowMillis - network.cfLastAttemptAt) in 0 until AUTO_RETRY_BACKOFF_MILLIS
        if (isAttemptCoolingDown) return false
        if (network.cfBestSummary.isBlank() || network.cfOptimizedAt <= 0L) return true
        return nowMillis < network.cfOptimizedAt ||
            nowMillis - network.cfOptimizedAt >= AUTO_OPTIMIZE_INTERVAL_MILLIS
    }

    private suspend fun runOptimizeAndApply(
        onlyIfAutoDue: Boolean,
    ): Result<CloudflareOptimizeResult?> {
        val startedAt = Clock.System.now().toEpochMilliseconds()
        val initialNetwork = userManager.settings.network
        if (onlyIfAutoDue && !shouldAutoOptimize(initialNetwork, startedAt)) {
            return Result.success(null)
        }

        if (onlyIfAutoDue) {
            userManager.updateSettings { settings ->
                settings.copy(
                    network = settings.network.copy(cfLastAttemptAt = startedAt)
                )
            }
        }

        val currentHosts = ComposeSetting.NetworkConfig.DefaultSniHosts.builder()
            .apply { putAll(initialNetwork.sniHosts) }
            .build()
        val extraCandidates = ComposeSetting.NetworkConfig.CloudflareDomains
            .flatMap {
                currentHosts[it].orEmpty() + ComposeSetting.NetworkConfig.DefaultSniHosts[it].orEmpty()
            }
            .distinct()

        return choreRepository.optimizeCloudflareIps(extraCandidates = extraCandidates)
            .map { results ->
                val latestNetwork = userManager.settings.network
                // 静默探测期间若用户关闭了解析或已手动完成优选，则放弃覆盖
                if (onlyIfAutoDue && (
                        !latestNetwork.customResolve ||
                            latestNetwork.cfOptimizedAt != initialNetwork.cfOptimizedAt
                        )
                ) {
                    return@map null
                }

                val topIps = results.take(MAX_CF_TOP_IPS).map { it.ip }
                val best = results.first()
                val updatedHosts = ComposeSetting.NetworkConfig.DefaultSniHosts.builder()
                    .apply {
                        putAll(latestNetwork.sniHosts)
                        ComposeSetting.NetworkConfig.CloudflareDomains.forEach { domain ->
                            this[domain] = topIps
                        }
                    }.build()

                val summary = "${best.ip} · ${best.rttMillis}ms" +
                    if (best.colo.isNotBlank()) " (${best.colo})" else ""
                val updatedAt = Clock.System.now().toEpochMilliseconds()

                userManager.updateSettings { settings ->
                    settings.copy(
                        network = settings.network.copy(
                            sniHosts = updatedHosts,
                            sniHostsUpdatedAt = updatedAt,
                            cfOptimizedAt = updatedAt,
                            cfLastAttemptAt = updatedAt,
                            cfBestSummary = summary,
                        )
                    )
                }
                System.updateSniHosts(userManager.settings.network.configHosts)

                CloudflareOptimizeResult(
                    topIps = topIps,
                    summary = summary,
                    updatedAt = updatedAt,
                )
            }
    }

    private companion object {
        const val MAX_CF_TOP_IPS = 5
        const val AUTO_OPTIMIZE_INTERVAL_MILLIS = 7L * 24 * 60 * 60 * 1000L
        const val AUTO_RETRY_BACKOFF_MILLIS = 6L * 60 * 60 * 1000L
    }
}
