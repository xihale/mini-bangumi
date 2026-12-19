package top.xihale.bangumi.mini.features.settings.dns

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.orbitmvi.orbit.compose.collectAsState
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.settings_domain_resolver
import top.xihale.bangumi.mini.core_resource.resources.settings_proxy_bypass_tip
import top.xihale.bangumi.mini.core_resource.resources.splash_address_pending
import top.xihale.bangumi.mini.core_resource.resources.splash_cf_nodes_section
import top.xihale.bangumi.mini.core_resource.resources.splash_cf_optimizing
import top.xihale.bangumi.mini.core_resource.resources.splash_dns_actions_section
import top.xihale.bangumi.mini.core_resource.resources.splash_dns_only_btn
import top.xihale.bangumi.mini.core_resource.resources.splash_dns_only_desc
import top.xihale.bangumi.mini.core_resource.resources.splash_enter_home
import top.xihale.bangumi.mini.core_resource.resources.splash_node_optimizing
import top.xihale.bangumi.mini.core_resource.resources.splash_node_queued
import top.xihale.bangumi.mini.core_resource.resources.splash_node_resolving
import top.xihale.bangumi.mini.core_resource.resources.splash_node_safe_cache
import top.xihale.bangumi.mini.core_resource.resources.splash_other_nodes_section
import top.xihale.bangumi.mini.core_resource.resources.splash_refresh_and_optimize
import top.xihale.bangumi.mini.core_resource.resources.splash_refresh_and_optimize_desc
import top.xihale.bangumi.mini.core_resource.resources.splash_refresh_and_optimize_updated
import top.xihale.bangumi.mini.core_resource.resources.splash_status_resolving
import top.xihale.bangumi.mini.features.settings.dns.business.DnsNodeState
import top.xihale.bangumi.mini.features.settings.dns.business.DnsNodeStatus
import top.xihale.bangumi.mini.features.settings.dns.business.DnsRefreshMode
import top.xihale.bangumi.mini.features.settings.dns.business.DnsResolverState
import top.xihale.bangumi.mini.features.settings.dns.business.SettingsDnsResolverEvent
import top.xihale.bangumi.mini.features.settings.dns.business.SettingsDnsResolverSideEffect
import top.xihale.bangumi.mini.features.settings.dns.business.SettingsDnsResolverViewModel
import top.xihale.bangumi.mini.shared.core.utils.formatAgo
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmLargeTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.layout.refresh.PullToRefreshBox
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.settings.SettingContainer
import top.xihale.bangumi.mini.shared.ui.component.settings.SettingItem
import top.xihale.bangumi.mini.shared.ui.component.settings.SettingItemTrailing
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpScrollState as rememberScrollState

/**
 * 域名解析路由入口
 *
 * @param viewModel 域名解析 ViewModel
 * @param onNavUp 返回上一页回调
 * @param onNavScreen 页面跳转回调
 */
@Composable
fun SettingsDnsResolverRoute(
    viewModel: SettingsDnsResolverViewModel,
    onNavUp: () -> Unit = {},
    onNavScreen: (Screen) -> Unit,
) {
    val baseState by viewModel.collectAsState()
    viewModel.collectBaseSideEffect { effect ->
        when (effect) {
            SettingsDnsResolverSideEffect.NavigateMain -> onNavScreen(Screen.Main)
        }
    }

    SettingsDnsResolverScreen(
        state = baseState.data,
        onNavUp = onNavUp,
        onLaunch = { viewModel.onEvent(SettingsDnsResolverEvent.Action.OnLaunch) },
        onRefresh = { viewModel.onEvent(SettingsDnsResolverEvent.Action.OnRefresh) },
        onResetToDns = { viewModel.onEvent(SettingsDnsResolverEvent.Action.OnResetToDns) },
    )
}

/**
 * 域名解析设置页（复用项目原生 SettingContainer / SegmentedListItem 风格）
 *
 * @param state 当前解析状态
 * @param onNavUp 返回上一页
 * @param onLaunch 完成进入主页
 * @param onRefresh 重新解析非 CF 域名并实测优选 Cloudflare 节点
 * @param onResetToDns 跳过优选，仅使用加密 DNS 解析全部域名
 */
@Composable
fun SettingsDnsResolverScreen(
    state: DnsResolverState,
    onNavUp: () -> Unit = {},
    onLaunch: () -> Unit,
    onRefresh: () -> Unit,
    onResetToDns: () -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val cloudflareNodes = state.nodes.filter { it.isCloudflare }
    val otherNodes = state.nodes.filterNot { it.isCloudflare }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            BgmLargeTopAppBar(
                title = stringResource(Res.string.settings_domain_resolver),
                scrollBehavior = scrollBehavior,
                onNavigationClick = onNavUp,
                actions = {
                    if (state.isComplete && !state.isResolving) {
                        TextButton(onClick = onLaunch) {
                            Text(text = stringResource(Res.string.splash_enter_home))
                        }
                    }
                },
            )
        },
    ) { paddingValues ->
        PullToRefreshBox(
            isRefreshing = false,
            onRefresh = onRefresh,
            enabled = !state.isResolving,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
            ) {
                DnsActionsSection(
                    state = state,
                    onRefresh = onRefresh,
                    onResetToDns = onResetToDns,
                )

                if (cloudflareNodes.isNotEmpty()) {
                    DnsNodeGroupSection(
                        title = stringResource(Res.string.splash_cf_nodes_section),
                        summary = state.cfBestSummary.takeIf { it.isNotBlank() },
                        nodes = cloudflareNodes,
                    )
                }

                if (otherNodes.isNotEmpty()) {
                    DnsNodeGroupSection(
                        title = stringResource(Res.string.splash_other_nodes_section),
                        summary = null,
                        nodes = otherNodes,
                    )
                }

                Text(
                    modifier = Modifier.padding(
                        horizontal = ContentMargin,
                        vertical = ContentMargin,
                    ),
                    text = stringResource(Res.string.settings_proxy_bypass_tip),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(Modifier.height(ContentMargin))
            }
        }
    }
}

/**
 * 节点更新操作分组
 *
 * @param state 当前解析状态
 * @param onRefresh 重新解析并优选点击回调
 * @param onResetToDns 仅使用 DNS 解析点击回调
 */
@Composable
private fun DnsActionsSection(
    state: DnsResolverState,
    onRefresh: () -> Unit,
    onResetToDns: () -> Unit,
) {
    val isRefreshingAndOptimizing = state.refreshMode == DnsRefreshMode.RefreshAndOptimize
    val isResettingDns = state.refreshMode == DnsRefreshMode.DnsOnly

    val refreshDesc = when {
        isRefreshingAndOptimizing && state.activeHostname.isNotBlank() ->
            stringResource(Res.string.splash_status_resolving, state.activeHostname)
        isRefreshingAndOptimizing -> stringResource(Res.string.splash_cf_optimizing)
        state.lastUpdatedAt > 0L -> stringResource(
            Res.string.splash_refresh_and_optimize_updated,
            state.lastUpdatedAt.formatAgo(),
        )
        else -> stringResource(Res.string.splash_refresh_and_optimize_desc)
    }
    val dnsOnlyDesc = when {
        isResettingDns && state.activeHostname.isNotBlank() ->
            stringResource(Res.string.splash_status_resolving, state.activeHostname)
        else -> stringResource(Res.string.splash_dns_only_desc)
    }

    SettingContainer(
        label = { Text(text = stringResource(Res.string.splash_dns_actions_section)) },
    ) {
        SettingItem(
            title = stringResource(Res.string.splash_refresh_and_optimize),
            shape = ListItemDefaults.segmentedShapes(0, 2),
            enabled = !state.isResolving,
            supportingContent = {
                Text(
                    text = refreshDesc,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            trailingContent = {
                ActionTrailing(isLoading = isRefreshingAndOptimizing)
            },
            onClick = onRefresh,
        )
        SettingItem(
            title = stringResource(Res.string.splash_dns_only_btn),
            shape = ListItemDefaults.segmentedShapes(1, 2),
            enabled = !state.isResolving,
            supportingContent = {
                Text(
                    text = dnsOnlyDesc,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            trailingContent = {
                ActionTrailing(isLoading = isResettingDns)
            },
            onClick = onResetToDns,
        )
    }
}

/**
 * 操作项尾部状态图标
 *
 * @param isLoading 是否正在执行当前操作
 */
@Composable
private fun ActionTrailing(isLoading: Boolean) {
    if (isLoading) {
        CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
        )
    } else {
        SettingItemTrailing()
    }
}

/**
 * 域名节点分组列表
 *
 * @param title 分组标题
 * @param summary 可选的右侧等宽摘要（例如 CF 最优节点延迟）
 * @param nodes 分组内节点列表
 */
@Composable
private fun DnsNodeGroupSection(
    title: String,
    summary: String?,
    nodes: List<DnsNodeState>,
) {
    SettingContainer(
        label = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = title)
                if (!summary.isNullOrBlank()) {
                    Text(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = ContentMarginHalf),
                        text = summary,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
    ) {
        nodes.forEachIndexed { index, node ->
            DnsNodeRow(
                node = node,
                index = index,
                count = nodes.size,
            )
        }
    }
}

/**
 * 单个域名节点分段行
 *
 * @param node 节点状态
 * @param index 列表索引
 * @param count 列表总数
 */
@Composable
private fun DnsNodeRow(
    node: DnsNodeState,
    index: Int,
    count: Int,
) {
    val statusLabel = when (node.status) {
        DnsNodeStatus.Queued -> stringResource(Res.string.splash_node_queued)
        DnsNodeStatus.Resolving -> stringResource(Res.string.splash_node_resolving)
        DnsNodeStatus.Optimizing -> stringResource(Res.string.splash_node_optimizing)
        DnsNodeStatus.Resolved -> null
        DnsNodeStatus.Fallback -> stringResource(Res.string.splash_node_safe_cache)
    }
    val statusColor = when (node.status) {
        DnsNodeStatus.Resolved -> MaterialTheme.colorScheme.onSurfaceVariant
        DnsNodeStatus.Resolving,
        DnsNodeStatus.Optimizing -> MaterialTheme.colorScheme.tertiary
        DnsNodeStatus.Fallback -> MaterialTheme.colorScheme.error
        DnsNodeStatus.Queued -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val addressText = if (node.addresses.isEmpty()) {
        stringResource(Res.string.splash_address_pending)
    } else {
        node.addresses.joinToString(", ")
    }

    SegmentedListItem(
        modifier = Modifier
            .padding(vertical = 1.dp)
            .fillMaxWidth(),
        onClick = {},
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        supportingContent = {
            Text(
                text = addressText,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = statusLabel?.let { label ->
            {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = statusColor,
                )
            }
        },
        content = {
            Text(
                text = node.hostname,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
    )
}
