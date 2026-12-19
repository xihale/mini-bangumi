package top.xihale.bangumi.mini.features.settings.dns.business

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.persistentListOf

@Immutable
data class DnsResolverState(
    val nodes: PersistentList<DnsNodeState> = persistentListOf(),
    val activeHostname: String = "",
    val completedCount: Int = 0,
    val failureCount: Int = 0,
    val isComplete: Boolean = false,
    val refreshMode: DnsRefreshMode = DnsRefreshMode.None,
    val cfBestSummary: String = "",
    val lastUpdatedAt: Long = 0L,
) {
    val progress: Float
        get() = if (nodes.isEmpty()) 0f else completedCount.toFloat() / nodes.size

    val isResolving: Boolean
        get() = refreshMode != DnsRefreshMode.None ||
            (!isComplete && nodes.any {
                it.status == DnsNodeStatus.Resolving || it.status == DnsNodeStatus.Optimizing
            })
}

@Immutable
data class DnsNodeState(
    val hostname: String,
    val addresses: List<String>,
    val isCloudflare: Boolean = false,
    val status: DnsNodeStatus = DnsNodeStatus.Queued,
)

enum class DnsRefreshMode {
    None,
    RefreshAndOptimize,
    DnsOnly,
}

enum class DnsNodeStatus {
    Queued,
    Resolving,
    Optimizing,
    Resolved,
    Fallback,
}
