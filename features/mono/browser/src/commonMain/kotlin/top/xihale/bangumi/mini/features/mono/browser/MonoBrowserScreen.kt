package top.xihale.bangumi.mini.features.mono.browser

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.orbitmvi.orbit.compose.collectAsState
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.empty_filter_title
import top.xihale.bangumi.mini.core_resource.resources.empty_mono_filter_subtitle
import top.xihale.bangumi.mini.core_resource.resources.empty_mono_subtitle
import top.xihale.bangumi.mini.core_resource.resources.empty_mono_title
import top.xihale.bangumi.mini.core_resource.resources.empty_reset_filters
import top.xihale.bangumi.mini.core_resource.resources.ic_filter
import top.xihale.bangumi.mini.core_resource.resources.ic_person
import top.xihale.bangumi.mini.core_resource.resources.mono_birth_month
import top.xihale.bangumi.mini.core_resource.resources.mono_blood_type
import top.xihale.bangumi.mini.core_resource.resources.mono_gender
import top.xihale.bangumi.mini.core_resource.resources.mono_sort
import top.xihale.bangumi.mini.core_resource.resources.mono_type
import top.xihale.bangumi.mini.features.mono.browser.business.MonoBrowserEvent
import top.xihale.bangumi.mini.features.mono.browser.business.MonoBrowserState
import top.xihale.bangumi.mini.features.mono.browser.business.MonoBrowserViewModel
import top.xihale.bangumi.mini.features.mono.page.MonoPageRoute
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.list.ListMonoType
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.manager.shared.currentSettings
import top.xihale.bangumi.mini.shared.data.model.request.list.mono.ListMonoParam
import top.xihale.bangumi.mini.shared.data.model.request.list.mono.MonoBrowserBody
import top.xihale.bangumi.mini.shared.data.model.ui.PageUI
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonChipRow
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonSubjectGrid
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptyAction
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptySpec
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.scroll.LocalZenChromeState
import top.xihale.bangumi.mini.shared.ui.component.scroll.ZenCollapsibleHeader
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberEffectiveZenChromeState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenScrollSource
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenPillHeight
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSegmentedBar
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSegmentedDivider
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSegmentedItem

/**
 * 人物/角色浏览页路由入口。
 *
 * @param viewModel 人物浏览视图模型。
 * @param onNavUp 返回上一页回调。
 * @param onNavScreen 路由跳转回调。
 */
@Composable
fun MonoBrowserRoute(
    viewModel: MonoBrowserViewModel,
    onNavUp: () -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    val baseState by viewModel.collectAsState()

    viewModel.collectBaseSideEffect {

    }

    MonoBrowserScreen(
        uiState = baseState,
        onActionEvent = viewModel::onEvent,
        onUiEvent = {
            when (it) {
                is MonoBrowserEvent.UI.OnNavUp -> onNavUp()
                is MonoBrowserEvent.UI.OnNavScreen -> onNavScreen(it.screen)
            }
        },
    )
}

/**
 * 人物/角色浏览主视图，接入 Zen 沉浸式顶栏收起与无边框筛选胶囊。
 *
 * @param uiState 页面 UI 状态。
 * @param onUiEvent UI 导航事件回调。
 * @param onActionEvent 业务操作事件回调。
 */
@Composable
private fun MonoBrowserScreen(
    uiState: UiState<MonoBrowserState>,
    onUiEvent: (MonoBrowserEvent.UI) -> Unit,
    onActionEvent: (MonoBrowserEvent.Action) -> Unit,
) {
    val zenScope = rememberEffectiveZenChromeState(enabled = currentSettings().ui.zenMode)

    CompositionLocalProvider(LocalZenChromeState provides zenScope.state) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .zenScrollSource(zenScope),
            topBar = {
                ZenCollapsibleHeader(state = zenScope.state) {
                    BgmTopAppBar(
                        title = uiState.data.title?.let { stringResource(it) },
                        onNavigationClick = { onUiEvent(MonoBrowserEvent.UI.OnNavUp) }
                    )
                }
            }
        ) {
            StateLayout(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(it),
                onRefresh = { onActionEvent(MonoBrowserEvent.Action.OnRefresh(it)) },
                uiState = uiState,
                loadingContent = {
                    Column(modifier = Modifier.fillMaxSize()) {
                        repeat(5) {
                            SkeletonChipRow(
                                count = 6,
                                chipWidth = 56.dp,
                                chipHeight = 30.dp,
                                contentPadding = PaddingValues(horizontal = ContentMargin, vertical = ContentMarginHalf / 2),
                                spacing = ContentMarginHalf,
                            )
                        }
                        SkeletonSubjectGrid(
                            columns = 3,
                            rows = 3,
                            aspectRatio = 1f,
                            contentPadding = PaddingValues(horizontal = ContentMargin, vertical = ContentMarginHalf),
                            horizontalSpacing = ContentMarginHalf,
                            verticalSpacing = ContentMarginHalf,
                        )
                    }
                },
            ) { state ->
                val hasActiveFilters = state.param.mutexParam != MonoBrowserBody.BrowserMonoMutexParam.Empty
                val emptySpec = remember(hasActiveFilters, onActionEvent) {
                    if (hasActiveFilters) {
                        ZenEmptySpec(
                            icon = Res.drawable.ic_filter,
                            titleRes = Res.string.empty_filter_title,
                            subtitleRes = Res.string.empty_mono_filter_subtitle,
                            primaryAction = ZenEmptyAction(
                                textRes = Res.string.empty_reset_filters,
                                onClick = { onActionEvent(MonoBrowserEvent.Action.OnResetFilters) },
                            ),
                            secondaryAction = ZenEmptyAction.refresh(),
                        )
                    } else {
                        ZenEmptySpec(
                            icon = Res.drawable.ic_person,
                            titleRes = Res.string.empty_mono_title,
                            subtitleRes = Res.string.empty_mono_subtitle,
                            primaryAction = ZenEmptyAction.refresh(),
                        )
                    }
                }
                MonoPageRoute(
                    param = remember(state.param) {
                        ListMonoParam(
                            ui = PageUI(gridLayout = true),
                            type = ListMonoType.BROWSER,
                            browser = state.param,
                        )
                    },
                    onNavUp = { onUiEvent(MonoBrowserEvent.UI.OnNavUp) },
                    onNavScreen = { screen -> onUiEvent(MonoBrowserEvent.UI.OnNavScreen(screen)) },
                    header = { MonoBrowserScreenHeader(state, onActionEvent) },
                    emptySpec = emptySpec,
                )
            }
        }
    }
}

/**
 * 人物/角色浏览页多维筛选头部。
 *
 * @param state 当前筛选状态。
 * @param onActionEvent 业务操作事件回调。
 */
@Composable
private fun MonoBrowserScreenHeader(
    state: MonoBrowserState,
    onActionEvent: (MonoBrowserEvent.Action) -> Unit,
) {
    Column(
        modifier = Modifier
            .background(MaterialTheme.colorScheme.surface)
            .fillMaxWidth()
            .padding(vertical = ContentMarginHalf, horizontal = ContentMargin),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf)
    ) {
        MonoBrowserChipGroup(
            modifier = Modifier.fillMaxWidth(),
            title = stringResource(Res.string.mono_sort),
            current = state.param.orderBy,
            items = state.sortFilters,
            onClick = { onActionEvent(MonoBrowserEvent.Action.OnChangeFilterOrderBy(it.type)) }
        )
        MonoBrowserChipGroup(
            modifier = Modifier.fillMaxWidth(),
            title = stringResource(Res.string.mono_type),
            current = state.param.mutexParam.type,
            items = state.typeFilters,
            onClick = { onActionEvent(MonoBrowserEvent.Action.OnChangeFilterType(it.type)) }
        )

        MonoBrowserChipGroup(
            modifier = Modifier.fillMaxWidth(),
            title = stringResource(Res.string.mono_gender),
            current = state.param.mutexParam.gender,
            items = state.genderFilters,
            onClick = { onActionEvent(MonoBrowserEvent.Action.OnChangeFilterGender(it.type)) }
        )

        MonoBrowserChipGroup(
            modifier = Modifier.fillMaxWidth(),
            title = stringResource(Res.string.mono_blood_type),
            current = state.param.mutexParam.bloodType,
            items = state.bloodFilters,
            onClick = { onActionEvent(MonoBrowserEvent.Action.OnChangeFilterBloodType(it.type)) }
        )

        MonoBrowserChipGroup(
            modifier = Modifier.fillMaxWidth(),
            title = stringResource(Res.string.mono_birth_month),
            current = state.param.mutexParam.month,
            items = state.monthFilters,
            onClick = { onActionEvent(MonoBrowserEvent.Action.OnChangeFilterMonth(it.type)) }
        )
    }
}

/**
 * 横向可滚动的无边框胶囊筛选行，支持固定组标题。
 *
 * @param title 筛选维度标题。
 * @param current 当前选中值。
 * @param items 可选筛选标签列表。
 * @param modifier 外部修饰符。
 * @param onClick 点击选项回调。
 */
@Composable
private fun MonoBrowserChipGroup(
    title: String,
    current: String?,
    items: SerializeList<ComposeTextTab<String>>,
    modifier: Modifier = Modifier,
    onClick: (ComposeTextTab<String>) -> Unit = {},
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        Text(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.surface)
                .padding(vertical = 4.dp)
                .padding(end = ContentMarginHalf / 2),
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box(modifier = Modifier.weight(1f)) {
            ZenSegmentedBar(
                height = ZenPillHeight,
                scrollable = true,
            ) {
                items.forEachIndexed { index, item ->
                    if (index > 0) {
                        ZenSegmentedDivider()
                    }
                    ZenSegmentedItem(
                        label = item.displayText(),
                        selected = current == item.type,
                        onClick = { onClick(item) },
                        useTabularNums = true,
                    )
                }
            }
        }
    }
}
