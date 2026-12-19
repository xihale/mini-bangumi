package top.xihale.bangumi.mini.features.settings.dns.business

import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.splash_cf_optimize_failed
import top.xihale.bangumi.mini.core_resource.resources.splash_cf_optimize_success
import top.xihale.bangumi.mini.core_resource.resources.splash_resolve_empty_ip_tip
import top.xihale.bangumi.mini.core_resource.resources.splash_resolve_finish_empty_ip_tip
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.mvi.postEffect
import top.xihale.bangumi.mini.shared.core.mvi.postToast
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeSetting
import top.xihale.bangumi.mini.shared.data.repository.ChoreRepository
import top.xihale.bangumi.mini.shared.libnative.System
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.getString
import org.orbitmvi.orbit.syntax.Syntax
import kotlin.time.Duration.Companion.milliseconds

class SettingsDnsResolverViewModel(
    private val choreRepository: ChoreRepository,
    private val userManager: UserManager,
) : BaseViewModel<DnsResolverState, SettingsDnsResolverSideEffect, SettingsDnsResolverEvent.Action>() {

    override fun createInitialState(): DnsResolverState {
        val network = userManager.settings.network
        val configuredHosts = network.sniHosts
        val hasCache = network.sniHostsUpdatedAt > 0L
        val nodes = ComposeSetting.NetworkConfig.DefaultSniHosts.keys
            .map { hostname ->
                val addresses = configuredHosts[hostname]
                    ?: ComposeSetting.NetworkConfig.DefaultSniHosts.getValue(hostname)
                DnsNodeState(
                    hostname = hostname,
                    addresses = addresses,
                    status = when {
                        hasCache && addresses.isNotEmpty() -> DnsNodeStatus.Resolved
                        addresses.isNotEmpty() -> DnsNodeStatus.Fallback
                        else -> DnsNodeStatus.Queued
                    },
                )
            }.toPersistentList()
        return DnsResolverState(
            nodes = nodes,
            completedCount = if (hasCache) nodes.size else 0,
            isComplete = hasCache,
            cfBestSummary = network.cfBestSummary,
            lastUpdatedAt = network.sniHostsUpdatedAt,
        )
    }

    /**
     * 进入页面仅展示本地缓存，不自动触发网络刷新。
     */
    override suspend fun Syntax<UiState<DnsResolverState>, UiSideEffect<SettingsDnsResolverSideEffect>>.onCreate() =
        Unit

    override fun onEvent(event: SettingsDnsResolverEvent.Action) {
        when (event) {
            SettingsDnsResolverEvent.Action.OnLaunch -> intent {
                if (state.data.isComplete) {
                    val hasEmptyAddressNode = state.data.nodes.any { node ->
                        node.addresses.isEmpty() || node.addresses.all { it.isBlank() }
                    }
                    if (hasEmptyAddressNode) {
                        postToast { getString(Res.string.splash_resolve_empty_ip_tip) }
                    } else {
                        postEffect { SettingsDnsResolverSideEffect.NavigateMain }
                    }
                }
            }

            SettingsDnsResolverEvent.Action.OnRefresh -> intent {
                if (!state.data.isResolving) refreshSync()
            }

            SettingsDnsResolverEvent.Action.OnOptimizeCf -> intent {
                if (!state.data.isResolving) optimizeCloudflareIps()
            }
        }
    }

    /**
     * 执行 Cloudflare 优选探测，并仅将 Top 节点热更新写入 CF 白名单域名。
     */
    private suspend fun Syntax<UiState<DnsResolverState>, UiSideEffect<SettingsDnsResolverSideEffect>>.optimizeCloudflareIps() {
        reduceData { state.copy(isOptimizingCf = true) }

        val currentHosts = ComposeSetting.NetworkConfig.DefaultSniHosts.builder()
            .apply { putAll(userManager.settings.network.sniHosts) }
            .build()
        val extraCandidates = ComposeSetting.NetworkConfig.CloudflareDomains
            .flatMap { currentHosts[it].orEmpty() }
            .distinct()

        choreRepository.optimizeCloudflareIps(extraCandidates = extraCandidates).fold(
            onSuccess = { results ->
                val topIps = results.take(MAX_CF_TOP_IPS).map { it.ip }
                val best = results.first()
                val updatedHosts = currentHosts.builder().apply {
                    ComposeSetting.NetworkConfig.CloudflareDomains.forEach { domain ->
                        this[domain] = topIps
                    }
                }.build()

                val summary = "${best.ip} · ${best.rttMillis}ms" +
                    if (best.colo.isNotBlank()) " (${best.colo})" else ""
                val updatedAt = System.currentTimeMillis()

                userManager.updateSettings { settings ->
                    settings.copy(
                        network = settings.network.copy(
                            sniHosts = updatedHosts,
                            sniHostsUpdatedAt = updatedAt,
                            cfBestSummary = summary,
                        )
                    )
                }
                System.updateSniHosts(userManager.settings.network.configHosts)

                reduceData {
                    state.copy(
                        isOptimizingCf = false,
                        isComplete = true,
                        cfBestSummary = summary,
                        lastUpdatedAt = updatedAt,
                        nodes = state.nodes.map { node ->
                            if (node.hostname in ComposeSetting.NetworkConfig.CloudflareDomains) {
                                node.copy(addresses = topIps, status = DnsNodeStatus.Resolved)
                            } else {
                                node
                            }
                        }.toPersistentList(),
                    )
                }
                postToast { getString(Res.string.splash_cf_optimize_success, summary) }
            },
            onFailure = { error ->
                reduceData { state.copy(isOptimizingCf = false) }
                postToast {
                    getString(Res.string.splash_cf_optimize_failed, error.message.orEmpty())
                }
            }
        )
    }

    override suspend fun Syntax<UiState<DnsResolverState>, UiSideEffect<SettingsDnsResolverSideEffect>>.refreshSync() {
        val fallbackHosts = ComposeSetting.NetworkConfig.DefaultSniHosts.builder()
            .apply { putAll(userManager.settings.network.sniHosts) }
            .build()

        val refreshedHosts = fallbackHosts.builder()
        var failedCount = 0
        val hostnames = ComposeSetting.NetworkConfig.DefaultSniHosts.keys.toList()
        val pendingHostnames = hostnames.toMutableSet()

        reduceData {
            state.copy(
                activeHostname = hostnames.firstOrNull().orEmpty(),
                completedCount = 0,
                failureCount = 0,
                isComplete = false,
                nodes = state.nodes.map { it.copy(status = DnsNodeStatus.Resolving) }.toPersistentList(),
            )
        }

        supervisorScope {
            val resultChannel = Channel<DnsResolveResult>(hostnames.size)
            val querySemaphore = Semaphore(MAX_CONCURRENT_DNS_QUERIES)
            hostnames.forEach { hostname ->
                launch {
                    val result = querySemaphore.withPermit {
                        withTimeoutOrNull(DNS_QUERY_TIMEOUT_MILLIS.milliseconds) {
                            choreRepository.fetchDns(hostname)
                        } ?: Result.failure(
                            IllegalStateException("DNS query timed out for $hostname")
                        )
                    }
                    resultChannel.send(DnsResolveResult(hostname, result))
                }
            }

            repeat(hostnames.size) { index ->
                val (hostname, result) = resultChannel.receive()
                pendingHostnames.remove(hostname)
                result.fold(
                    onSuccess = { (_, addresses) ->
                        refreshedHosts[hostname] = addresses
                        updateNode(hostname) {
                            copy(addresses = addresses, status = DnsNodeStatus.Resolved)
                        }
                    },
                    onFailure = {
                        failedCount++
                        updateNode(hostname) {
                            copy(
                                addresses = fallbackHosts[hostname].orEmpty(),
                                status = DnsNodeStatus.Fallback,
                            )
                        }
                    }
                )

                reduceData {
                    state.copy(
                        activeHostname = pendingHostnames.firstOrNull().orEmpty(),
                        completedCount = index + 1,
                        failureCount = failedCount,
                    )
                }
            }
            resultChannel.close()
        }

        val updatedAt = System.currentTimeMillis()
        userManager.updateSettings { settings ->
            settings.copy(
                network = settings.network.copy(
                    sniHosts = refreshedHosts.build(),
                    sniHostsUpdatedAt = updatedAt,
                )
            )
        }
        System.updateSniHosts(userManager.settings.network.configHosts)
        reduceData {
            state.copy(
                activeHostname = "",
                isComplete = true,
                lastUpdatedAt = updatedAt,
            )
        }

        val hasEmptyAddressNode = state.data.nodes.any { node ->
            node.addresses.isEmpty() || node.addresses.all { it.isBlank() }
        }
        if (hasEmptyAddressNode) {
            postToast { getString(Res.string.splash_resolve_finish_empty_ip_tip) }
        }
    }

    private suspend fun Syntax<UiState<DnsResolverState>, UiSideEffect<SettingsDnsResolverSideEffect>>.updateNode(
        hostname: String,
        transform: DnsNodeState.() -> DnsNodeState,
    ) {
        reduceData {
            state.copy(
                nodes = state.nodes.map { node ->
                    if (node.hostname == hostname) node.transform() else node
                }.toPersistentList()
            )
        }
    }

    private companion object {
        const val MAX_CONCURRENT_DNS_QUERIES = 5
        const val DNS_QUERY_TIMEOUT_MILLIS = 20_000L
        const val MAX_CF_TOP_IPS = 5
    }

    private data class DnsResolveResult(
        val hostname: String,
        val result: Result<Pair<String, List<String>>>,
    )
}
