package top.xihale.bangumi.mini.features.mono.browser

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.core_resource.resources.Res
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
import top.xihale.bangumi.mini.shared.data.model.request.list.mono.ListMonoParam
import top.xihale.bangumi.mini.shared.data.model.ui.PageUI
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonChipRow
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonSubjectGrid
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginGrid
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import org.jetbrains.compose.resources.stringResource
import org.orbitmvi.orbit.compose.collectAsState

private const val CONTENT_TYPE_FILTER_HEADER = "FilterHeader"
private const val CONTENT_TYPE_FILTER_CHIP = "FilterChip"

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

@Composable
private fun MonoBrowserScreen(
    uiState: UiState<MonoBrowserState>,
    onUiEvent: (MonoBrowserEvent.UI) -> Unit,
    onActionEvent: (MonoBrowserEvent.Action) -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            BgmTopAppBar(
                title = uiState.data.title?.let { stringResource(it) },
                onNavigationClick = { onUiEvent(MonoBrowserEvent.UI.OnNavUp) }
            )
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
                            contentPadding = PaddingValues(horizontal = ContentMarginGrid, vertical = ContentMarginHalf / 2),
                            spacing = ContentMarginHalf,
                        )
                    }
                    SkeletonSubjectGrid(
                        columns = 3,
                        rows = 3,
                        aspectRatio = 1f,
                        contentPadding = PaddingValues(horizontal = ContentMarginGrid, vertical = ContentMarginHalf),
                        horizontalSpacing = ContentMarginHalf,
                        verticalSpacing = ContentMarginHalf,
                    )
                }
            },
        ) { state ->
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
                header = { MonoBrowserScreenHeader(state, onUiEvent, onActionEvent) },
            )
        }
    }
}

@Composable
private fun MonoBrowserScreenHeader(
    state: MonoBrowserState,
    onUiEvent: (MonoBrowserEvent.UI) -> Unit,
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

@Composable
private fun MonoBrowserChipGroup(
    title: String,
    current: String?,
    items: SerializeList<ComposeTextTab<String>>,
    modifier: Modifier = Modifier,
    onClick: (ComposeTextTab<String>) -> Unit = {},
) {
    val selectedIndex = remember(items, current) {
        items.indexOfFirst { it.type == current }.coerceAtLeast(0)
    }
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = selectedIndex
    )

    LaunchedEffect(current, selectedIndex) {
        if (!current.isNullOrBlank()) {
            listState.animateScrollToItem(selectedIndex)
        }
    }

    LazyRow(
        modifier = modifier,
        state = listState,
        verticalAlignment = Alignment.CenterVertically
    ) {
        stickyHeader(
            key = CONTENT_TYPE_FILTER_HEADER,
            contentType = CONTENT_TYPE_FILTER_HEADER,
        ) {
            Text(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(vertical = 4.dp)
                    .padding(end = 12.dp),
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            )
        }
        items(
            items = items,
            key = { it.type },
            contentType = { CONTENT_TYPE_FILTER_CHIP },
        ) {
            FilterChip(
                modifier = Modifier.padding(start = ContentMarginHalf / 2, end = ContentMarginHalf),
                selected = current == it.type,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                    containerColor = MaterialTheme.colorScheme.surface,
                    labelColor = MaterialTheme.colorScheme.onSurface,
                ),
                label = {
                    Text(
                        text = it.displayText(),
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                onClick = { onClick(it) }
            )
        }
    }
}
