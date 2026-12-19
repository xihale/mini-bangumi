package com.xiaoyv.bangumi.features.settings.dns

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.xiaoyv.bangumi.core_resource.resources.Res
import com.xiaoyv.bangumi.core_resource.resources.global_refresh
import com.xiaoyv.bangumi.core_resource.resources.settings_domain_resolver
import com.xiaoyv.bangumi.core_resource.resources.settings_proxy_bypass_tip
import com.xiaoyv.bangumi.core_resource.resources.splash_address_pending
import com.xiaoyv.bangumi.core_resource.resources.splash_cf_best_node
import com.xiaoyv.bangumi.core_resource.resources.splash_cf_optimize_btn
import com.xiaoyv.bangumi.core_resource.resources.splash_cf_optimizing
import com.xiaoyv.bangumi.core_resource.resources.splash_enter_home
import com.xiaoyv.bangumi.core_resource.resources.splash_node_queued
import com.xiaoyv.bangumi.core_resource.resources.splash_node_resolved
import com.xiaoyv.bangumi.core_resource.resources.splash_node_resolving
import com.xiaoyv.bangumi.core_resource.resources.splash_node_safe_cache
import com.xiaoyv.bangumi.core_resource.resources.splash_status_connecting
import com.xiaoyv.bangumi.core_resource.resources.splash_status_resolving
import com.xiaoyv.bangumi.core_resource.resources.splash_status_route_updated
import com.xiaoyv.bangumi.core_resource.resources.splash_status_safe_cache
import com.xiaoyv.bangumi.features.settings.dns.business.DnsNodeState
import com.xiaoyv.bangumi.features.settings.dns.business.DnsNodeStatus
import com.xiaoyv.bangumi.features.settings.dns.business.DnsResolverState
import com.xiaoyv.bangumi.features.settings.dns.business.SettingsDnsResolverEvent
import com.xiaoyv.bangumi.features.settings.dns.business.SettingsDnsResolverSideEffect
import com.xiaoyv.bangumi.features.settings.dns.business.SettingsDnsResolverViewModel
import com.xiaoyv.bangumi.shared.core.utils.formatAgo
import com.xiaoyv.bangumi.shared.ui.component.bar.BgmLargeTopAppBar
import com.xiaoyv.bangumi.shared.ui.component.layout.refresh.PullToRefreshBox
import com.xiaoyv.bangumi.shared.ui.component.navigation.Screen
import com.xiaoyv.bangumi.shared.ui.component.settings.SettingContainer
import com.xiaoyv.bangumi.shared.ui.kts.collectBaseSideEffect
import com.xiaoyv.bangumi.shared.ui.theme.ContentMargin
import com.xiaoyv.bangumi.shared.ui.theme.ContentMarginHalf
import org.jetbrains.compose.resources.stringResource
import org.orbitmvi.orbit.compose.collectAsState
import com.xiaoyv.bangumi.shared.ui.component.scroll.rememberScrollUpScrollState as rememberScrollState

/**
 * 域名解析与更新路由入口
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
        onOptimizeCf = { viewModel.onEvent(SettingsDnsResolverEvent.Action.OnOptimizeCf) },
    )
}

/**
 * 域名解析与更新页面（原生 Material 3 设置页风格）
 *
 * @param state 当前解析状态
 * @param onNavUp 返回上一页
 * @param onLaunch 完成进入主页
 * @param onRefresh 重新解析域名
 * @param onOptimizeCf 执行 Cloudflare 节点优选
 */
@Composable
fun SettingsDnsResolverScreen(
    state: DnsResolverState,
    onNavUp: () -> Unit = {},
    onLaunch: () -> Unit,
    onRefresh: () -> Unit,
    onOptimizeCf: () -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            BgmLargeTopAppBar(
                title = stringResource(Res.string.settings_domain_resolver),
                scrollBehavior = scrollBehavior,
                onNavigationClick = onNavUp,
            )
        },
    ) { paddingValues ->
        PullToRefreshBox(
            isRefreshing = state.isResolving,
            onRefresh = onRefresh,
            enabled = !state.isResolving,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = ContentMargin),
                verticalArrangement = Arrangement.spacedBy(ContentMargin),
            ) {
                DnsStatusCard(
                    state = state,
                    onRefresh = onRefresh,
                    onOptimizeCf = onOptimizeCf,
                    onLaunch = onLaunch,
                )

                DnsNodeList(nodes = state.nodes)

                Text(
                    modifier = Modifier.padding(horizontal = ContentMarginHalf),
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
 * 解析状态与操作区
 *
 * @param state 当前解析状态
 * @param onRefresh 重新解析回调
 * @param onOptimizeCf CF 优选回调
 * @param onLaunch 进入主页回调
 */
@Composable
private fun DnsStatusCard(
    state: DnsResolverState,
    onRefresh: () -> Unit,
    onOptimizeCf: () -> Unit,
    onLaunch: () -> Unit,
) {
    val statusText = when {
        state.isOptimizingCf -> stringResource(Res.string.splash_cf_optimizing)
        state.isComplete && state.failureCount > 0 -> stringResource(Res.string.splash_status_safe_cache)
        state.isComplete -> stringResource(Res.string.splash_status_route_updated)
        state.activeHostname.isNotBlank() -> stringResource(Res.string.splash_status_resolving, state.activeHostname)
        else -> stringResource(Res.string.splash_status_connecting)
    }

    SettingContainer {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(ContentMargin),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = when {
                        state.isResolving -> "${(state.progress * 100).toInt()}%"
                        state.lastUpdatedAt > 0L -> state.lastUpdatedAt.formatAgo()
                        else -> stringResource(Res.string.splash_node_safe_cache)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (state.isResolving) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (state.cfBestSummary.isNotBlank()) {
                Text(
                    text = stringResource(Res.string.splash_cf_best_node, state.cfBestSummary),
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (state.isResolving) {
                LinearProgressIndicator(
                    progress = { if (state.isOptimizingCf) 0.5f else state.progress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            ) {
                FilledTonalButton(
                    modifier = Modifier.weight(1f),
                    enabled = !state.isResolving,
                    onClick = onRefresh,
                ) {
                    Text(text = stringResource(Res.string.global_refresh))
                }
                OutlinedButton(
                    modifier = Modifier.weight(1f),
                    enabled = !state.isResolving,
                    onClick = onOptimizeCf,
                ) {
                    Text(
                        text = stringResource(
                            if (state.isOptimizingCf) Res.string.splash_cf_optimizing
                            else Res.string.splash_cf_optimize_btn
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (state.isComplete && !state.isResolving) {
                Button(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onLaunch,
                ) {
                    Text(text = stringResource(Res.string.splash_enter_home))
                }
            }
        }
    }
}

/**
 * 节点解析结果列表
 *
 * @param nodes 域名节点状态列表
 */
@Composable
private fun DnsNodeList(nodes: List<DnsNodeState>) {
    SettingContainer {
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
 * 单个域名节点行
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
        DnsNodeStatus.Resolved -> stringResource(Res.string.splash_node_resolved)
        DnsNodeStatus.Fallback -> stringResource(Res.string.splash_node_safe_cache)
    }
    val statusColor = when (node.status) {
        DnsNodeStatus.Resolved -> MaterialTheme.colorScheme.primary
        DnsNodeStatus.Resolving -> MaterialTheme.colorScheme.tertiary
        DnsNodeStatus.Fallback -> MaterialTheme.colorScheme.error
        DnsNodeStatus.Queued -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val addressText = if (node.addresses.isEmpty()) {
        stringResource(Res.string.splash_address_pending)
    } else {
        node.addresses.joinToString(", ")
    }
    val shapes = ListItemDefaults.segmentedShapes(index = index, count = count)

    ListItem(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shapes.shape),
        headlineContent = {
            Text(
                text = node.hostname,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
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
        trailingContent = {
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelMedium,
                color = statusColor,
            )
        },
        colors = ListItemDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    )
}
