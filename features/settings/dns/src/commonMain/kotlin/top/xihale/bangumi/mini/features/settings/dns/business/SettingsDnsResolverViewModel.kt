package top.xihale.bangumi.mini.features.settings.dns.business

import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.getString
import org.orbitmvi.orbit.syntax.Syntax
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.error_cloudflare_optimize_failed
import top.xihale.bangumi.mini.core_resource.resources.error_network_timeout
import top.xihale.bangumi.mini.core_resource.resources.error_request_cancelled
import top.xihale.bangumi.mini.core_resource.resources.error_server
import top.xihale.bangumi.mini.core_resource.resources.splash_cf_optimize_failed
import top.xihale.bangumi.mini.core_resource.resources.splash_cf_optimize_success
import top.xihale.bangumi.mini.core_resource.resources.splash_resolve_empty_ip_tip
import top.xihale.bangumi.mini.core_resource.resources.splash_resolve_finish_empty_ip_tip
import top.xihale.bangumi.mini.shared.core.exception.DnsTimeoutException
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.mvi.postEffect
import top.xihale.bangumi.mini.shared.core.mvi.postToast
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.utils.UiError
import top.xihale.bangumi.mini.shared.core.utils.toUiError
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeSetting
import top.xihale.bangumi.mini.shared.data.repository.ChoreRepository
import top.xihale.bangumi.mini.shared.data.usecase.CloudflareOptimizeUseCase
import top.xihale.bangumi.mini.shared.libnative.System
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds

/**
 * 域名解析设置页 ViewModel
 *
 * @param choreRepository 域名解析与 CF 优选数据源
 * @param userManager 应用配置管理器
 * @param cloudflareOptimizeUseCase Cloudflare 优选协调器
 */
class SettingsDnsResolverViewModel(
    private val choreRepository: ChoreRepository,
    private val userManager: UserManager,
    private val cloudflareOptimizeUseCase: CloudflareOptimizeUseCase,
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
                    isCloudflare = hostname in ComposeSetting.NetworkConfig.CloudflareDomains,
                    status = resolveDisplayStatus(hasCache = hasCache, addresses = addresses),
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

            SettingsDnsResolverEvent.Action.OnResetToDns -> intent {
                if (!state.data.isResolving) refreshAllWithDns()
            }
        }
    }

    /**
     * 并发执行非 Cloudflare 域名的 DoH 解析与 Cloudflare 域名的 API 实测优选。
     *
     * 优选失败时保留现有 Cloudflare 节点与摘要，避免误覆盖或残留过期摘要。
     */
    override suspend fun Syntax<UiState<DnsResolverState>, UiSideEffect<SettingsDnsResolverSideEffect>>.refreshSync() {
        val initialNetwork = userManager.settings.network
        val hasCache = initialNetwork.sniHostsUpdatedAt > 0L
        val fallbackHosts = ComposeSetting.NetworkConfig.DefaultSniHosts.builder()
            .apply { putAll(initialNetwork.sniHosts) }
            .build()
        val nonCfHostnames = ComposeSetting.NetworkConfig.DefaultSniHosts.keys
            .filterNot { it in ComposeSetting.NetworkConfig.CloudflareDomains }
        val pendingNonCf = nonCfHostnames.toMutableSet()
        val refreshedNonCfHosts = mutableMapOf<String, List<String>>()
        var failedCount = 0
        var cfUpdatedAt = 0L

        reduceData {
            state.copy(
                activeHostname = nonCfHostnames.firstOrNull().orEmpty(),
                completedCount = 0,
                failureCount = 0,
                isComplete = false,
                refreshMode = DnsRefreshMode.RefreshAndOptimize,
                nodes = state.nodes.map { node ->
                    node.copy(
                        status = if (node.isCloudflare) {
                            DnsNodeStatus.Optimizing
                        } else {
                            DnsNodeStatus.Resolving
                        }
                    )
                }.toPersistentList(),
            )
        }

        supervisorScope {
            launch {
                cloudflareOptimizeUseCase.optimizeAndApply(onlyIfAutoDue = false).fold(
                    onSuccess = { optimized ->
                        if (optimized == null) {
                            restoreCloudflareNodes(hasCache = hasCache, fallbackHosts = fallbackHosts)
                            return@fold
                        }
                        cfUpdatedAt = optimized.updatedAt
                        reduceData {
                            state.copy(
                                cfBestSummary = optimized.summary,
                                lastUpdatedAt = maxOf(state.lastUpdatedAt, optimized.updatedAt),
                                nodes = state.nodes.map { node ->
                                    if (node.isCloudflare) {
                                        node.copy(
                                            addresses = optimized.topIps,
                                            status = DnsNodeStatus.Resolved,
                                        )
                                    } else {
                                        node
                                    }
                                }.toPersistentList(),
                            )
                        }
                        postToast {
                            getString(Res.string.splash_cf_optimize_success, optimized.summary)
                        }
                    },
                    onFailure = { error ->
                        failedCount++
                        restoreCloudflareNodes(hasCache = hasCache, fallbackHosts = fallbackHosts)
                        val uiError = mapCloudflareOptimizeError(error)
                        postToast {
                            getString(Res.string.splash_cf_optimize_failed, uiError.resolve())
                        }
                    }
                )
            }

            if (nonCfHostnames.isNotEmpty()) {
                val resultChannel = Channel<DnsResolveResult>(nonCfHostnames.size)
                val querySemaphore = Semaphore(MAX_CONCURRENT_DNS_QUERIES)
                nonCfHostnames.forEach { hostname ->
                    launch {
                        val result = querySemaphore.withPermit {
                            withTimeoutOrNull(DNS_QUERY_TIMEOUT_MILLIS.milliseconds) {
                                choreRepository.fetchDns(hostname)
                            } ?: Result.failure(
                                DnsTimeoutException(hostname)
                            )
                        }
                        resultChannel.send(DnsResolveResult(hostname, result))
                    }
                }

                repeat(nonCfHostnames.size) { index ->
                    val (hostname, result) = resultChannel.receive()
                    pendingNonCf.remove(hostname)
                    result.fold(
                        onSuccess = { (_, addresses) ->
                            refreshedNonCfHosts[hostname] = addresses
                            updateNode(hostname) {
                                copy(addresses = addresses, status = DnsNodeStatus.Resolved)
                            }
                        },
                        onFailure = { error ->
                            error.toUiError()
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
                            activeHostname = pendingNonCf.firstOrNull().orEmpty(),
                            completedCount = index + 1,
                            failureCount = failedCount,
                        )
                    }
                }
                resultChannel.close()
            }
        }

        val finalUpdatedAt = if (refreshedNonCfHosts.isNotEmpty()) {
            val now = maxOf(Clock.System.now().toEpochMilliseconds(), cfUpdatedAt)
            userManager.updateSettings { settings ->
                val mergedHosts = ComposeSetting.NetworkConfig.DefaultSniHosts.builder()
                    .apply {
                        putAll(settings.network.sniHosts)
                        putAll(refreshedNonCfHosts)
                    }.build()
                settings.copy(
                    network = settings.network.copy(
                        sniHosts = mergedHosts,
                        sniHostsUpdatedAt = now,
                    )
                )
            }
            System.updateSniHosts(userManager.settings.network.configHosts)
            now
        } else {
            maxOf(state.data.lastUpdatedAt, cfUpdatedAt)
        }

        reduceData {
            state.copy(
                activeHostname = "",
                failureCount = failedCount,
                isComplete = true,
                refreshMode = DnsRefreshMode.None,
                lastUpdatedAt = finalUpdatedAt,
            )
        }

        notifyIfEmptyAddressExists()
    }

    /**
     * 跳过 Cloudflare 优选，仅通过 DoH 重新解析全部域名。
     *
     * 若有 Cloudflare 域名被 DoH 结果覆盖，则同步清空 CF 优选摘要与优选时间，保持状态一致。
     */
    private suspend fun Syntax<UiState<DnsResolverState>, UiSideEffect<SettingsDnsResolverSideEffect>>.refreshAllWithDns() {
        val fallbackHosts = ComposeSetting.NetworkConfig.DefaultSniHosts.builder()
            .apply { putAll(userManager.settings.network.sniHosts) }
            .build()

        val refreshedHosts = fallbackHosts.builder()
        var failedCount = 0
        var hasOverwrittenCfDomain = false
        val hostnames = ComposeSetting.NetworkConfig.DefaultSniHosts.keys.toList()
        val pendingHostnames = hostnames.toMutableSet()

        reduceData {
            state.copy(
                activeHostname = hostnames.firstOrNull().orEmpty(),
                completedCount = 0,
                failureCount = 0,
                isComplete = false,
                refreshMode = DnsRefreshMode.DnsOnly,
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
                            DnsTimeoutException(hostname)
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
                        if (hostname in ComposeSetting.NetworkConfig.CloudflareDomains) {
                            hasOverwrittenCfDomain = true
                        }
                        updateNode(hostname) {
                            copy(addresses = addresses, status = DnsNodeStatus.Resolved)
                        }
                    },
                    onFailure = { error ->
                        error.toUiError()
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

        val updatedAt = Clock.System.now().toEpochMilliseconds()
        userManager.updateSettings { settings ->
            settings.copy(
                network = settings.network.copy(
                    sniHosts = refreshedHosts.build(),
                    sniHostsUpdatedAt = updatedAt,
                    cfBestSummary = if (hasOverwrittenCfDomain) "" else settings.network.cfBestSummary,
                    cfOptimizedAt = if (hasOverwrittenCfDomain) 0L else settings.network.cfOptimizedAt,
                )
            )
        }
        System.updateSniHosts(userManager.settings.network.configHosts)
        reduceData {
            state.copy(
                activeHostname = "",
                isComplete = true,
                refreshMode = DnsRefreshMode.None,
                cfBestSummary = if (hasOverwrittenCfDomain) "" else state.cfBestSummary,
                lastUpdatedAt = updatedAt,
            )
        }

        notifyIfEmptyAddressExists()
    }

    private suspend fun Syntax<UiState<DnsResolverState>, UiSideEffect<SettingsDnsResolverSideEffect>>.restoreCloudflareNodes(
        hasCache: Boolean,
        fallbackHosts: Map<String, List<String>>,
    ) {
        reduceData {
            state.copy(
                nodes = state.nodes.map { node ->
                    if (node.isCloudflare) {
                        val addresses = fallbackHosts[node.hostname].orEmpty()
                        node.copy(
                            addresses = addresses,
                            status = resolveDisplayStatus(hasCache = hasCache, addresses = addresses),
                        )
                    } else {
                        node
                    }
                }.toPersistentList(),
            )
        }
    }

    private suspend fun Syntax<UiState<DnsResolverState>, UiSideEffect<SettingsDnsResolverSideEffect>>.notifyIfEmptyAddressExists() {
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

    private fun resolveDisplayStatus(
        hasCache: Boolean,
        addresses: List<String>,
    ): DnsNodeStatus = when {
        hasCache && addresses.isNotEmpty() -> DnsNodeStatus.Resolved
        addresses.isNotEmpty() -> DnsNodeStatus.Fallback
        else -> DnsNodeStatus.Queued
    }

    private fun mapCloudflareOptimizeError(error: Throwable): UiError = when (val mapped = error.toUiError()) {
        UiError.Resource(Res.string.error_network_timeout),
        UiError.Resource(Res.string.error_request_cancelled),
        UiError.Resource(Res.string.error_server),
        -> mapped

        else -> UiError.Resource(Res.string.error_cloudflare_optimize_failed)
    }

    private companion object {
        const val MAX_CONCURRENT_DNS_QUERIES = 5
        const val DNS_QUERY_TIMEOUT_MILLIS = 20_000L
    }

    private data class DnsResolveResult(
        val hostname: String,
        val result: Result<Pair<String, List<String>>>,
    )
}
