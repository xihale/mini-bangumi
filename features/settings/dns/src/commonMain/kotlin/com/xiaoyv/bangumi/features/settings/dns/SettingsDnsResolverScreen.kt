package com.xiaoyv.bangumi.features.settings.dns

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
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
import com.xiaoyv.bangumi.core_resource.resources.splash_status_resolving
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
import com.xiaoyv.bangumi.shared.ui.component.settings.SettingItem
import com.xiaoyv.bangumi.shared.ui.component.settings.SettingItemTrailing
import com.xiaoyv.bangumi.shared.ui.kts.collectBaseSideEffect
import com.xiaoyv.bangumi.shared.ui.theme.ContentMargin
import com.xiaoyv.bangumi.shared.ui.theme.ContentMarginHalf
import org.jetbrains.compose.resources.stringResource
import org.orbitmvi.orbit.compose.collectAsState
import com.xiaoyv.bangumi.shared.ui.component.scroll.rememberScrollUpScrollState as rememberScrollState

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
        onOptimizeCf = { viewModel.onEvent(SettingsDnsResolverEvent.Action.OnOptimizeCf) },
    )
}

/**
 * 域名解析设置页（完全复用项目原生 SettingContainer / SegmentedListItem 风格）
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
    val refreshDesc = when {
        state.isResolving && !state.isOptimizingCf && state.activeHostname.isNotBlank() ->
            stringResource(Res.string.splash_status_resolving, state.activeHostname)
        state.lastUpdatedAt > 0L -> state.lastUpdatedAt.formatAgo()
        else -> stringResource(Res.string.splash_node_safe_cache)
    }
    val cfDesc = when {
        state.isOptimizingCf -> stringResource(Res.string.splash_cf_optimizing)
        state.cfBestSummary.isNotBlank() -> stringResource(Res.string.splash_cf_best_node, state.cfBestSummary)
        else -> null
    }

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
                    .verticalScroll(rememberScrollState()),
            ) {
                if (state.isResolving) {
                    LinearProgressIndicator(
                        progress = {
                            if (state.isOptimizingCf) 0.5f else state.progress.coerceIn(0f, 1f)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                SettingContainer(modifier = Modifier.padding(top = ContentMarginHalf)) {
                    SettingItem(
                        title = stringResource(Res.string.global_refresh),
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
                            if (state.isResolving && !state.isOptimizingCf) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                SettingItemTrailing()
                            }
                        },
                        onClick = onRefresh,
                    )
                    SettingItem(
                        title = stringResource(Res.string.splash_cf_optimize_btn),
                        shape = ListItemDefaults.segmentedShapes(1, 2),
                        enabled = !state.isResolving,
                        supportingContent = cfDesc?.let { desc ->
                            {
                                Text(
                                    text = desc,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        },
                        trailingContent = {
                            if (state.isOptimizingCf) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                SettingItemTrailing()
                            }
                        },
                        onClick = onOptimizeCf,
                    )
                }

                SettingContainer(
                    label = {
                        Text(text = stringResource(Res.string.settings_domain_resolver))
                    },
                ) {
                    state.nodes.forEachIndexed { index, node ->
                        DnsNodeRow(
                            node = node,
                            index = index,
                            count = state.nodes.size,
                        )
                    }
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
        trailingContent = {
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelMedium,
                color = statusColor,
            )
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
