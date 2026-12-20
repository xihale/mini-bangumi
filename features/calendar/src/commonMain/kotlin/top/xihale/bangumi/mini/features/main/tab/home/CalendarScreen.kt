package top.xihale.bangumi.mini.features.main.tab.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.calendar_today_title
import top.xihale.bangumi.mini.core_resource.resources.calendar_tomorrow_title
import top.xihale.bangumi.mini.core_resource.resources.ic_action_grid_view
import top.xihale.bangumi.mini.core_resource.resources.ic_action_line_style
import top.xihale.bangumi.mini.features.main.tab.home.business.CalendarEvent
import top.xihale.bangumi.mini.features.main.tab.home.business.CalendarState
import top.xihale.bangumi.mini.features.main.tab.home.business.CalendarViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.utils.currentWeekDay
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeHomeSection
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.divider.BgmHorizontalDivider
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonChipRow
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonSubjectGrid
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionKeys
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionOrigins
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedContainerBounds
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedCoverElement
import top.xihale.bangumi.mini.shared.data.manager.shared.currentSettings
import top.xihale.bangumi.mini.shared.ui.component.pager.BgmTabHorizontalPager
import top.xihale.bangumi.mini.shared.ui.component.scroll.LocalZenChromeState
import top.xihale.bangumi.mini.shared.ui.component.scroll.ZenCollapsibleHeader
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberEffectiveZenChromeState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenScrollSource
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyGridState
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyListState
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens.calendarWeekDays
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.kts.isExtraSmallScreen
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginGrid
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.view.subject.SubjectCardItem
import top.xihale.bangumi.mini.shared.ui.view.subject.SubjectLineItem
import top.xihale.bangumi.mini.shared.ui.view.subject.SubjectLineSkeletonItem
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.orbitmvi.orbit.compose.collectAsState

private const val CONTENT_TYPE_SUBJECT_CARD = "SubjectCard"
private const val CONTENT_TYPE_SUBJECT_LINE = "SubjectLine"

@Composable
fun CalendarRoute(
    viewModel: CalendarViewModel,
    onNavUp: () -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    val baseState by viewModel.collectAsState()

    viewModel.collectBaseSideEffect {

    }

    CalendarScreen(
        uiState = baseState,
        onActionEvent = viewModel::onEvent,
        onUiEvent = {
            when (it) {
                is CalendarEvent.UI.OnNavUp -> onNavUp()
                is CalendarEvent.UI.OnNavScreen -> onNavScreen(it.screen)
            }
        },
    )
}

@Composable
private fun CalendarScreen(
    uiState: UiState<CalendarState>,
    onUiEvent: (CalendarEvent.UI) -> Unit,
    onActionEvent: (CalendarEvent.Action) -> Unit,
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
                title = uiState.data.run { if (isToday) stringResource(Res.string.calendar_today_title) else stringResource(Res.string.calendar_tomorrow_title) },
                actions = {
                    IconButton(onClick = { onActionEvent(CalendarEvent.Action.OnChangeLayoutMode) }) {
                        uiState.data.run {
                            Icon(
                                imageVector = if (isGrid) vectorResource(Res.drawable.ic_action_line_style) else vectorResource(Res.drawable.ic_action_grid_view),
                                contentDescription = null
                            )
                        }
                    }
                },
                onNavigationClick = { onUiEvent(CalendarEvent.UI.OnNavUp) }
            )
            }
        }
    ) {
        StateLayout(
            modifier = Modifier
                .fillMaxSize()
                .padding(it),
            onRefresh = { onActionEvent(CalendarEvent.Action.OnRefresh(it)) },
            uiState = uiState,
            loadingContent = {
                CalendarScreenSkeleton(isGrid = uiState.data.isGrid)
            },
        ) { state ->
            CalendarScreenContent(state, onUiEvent, onActionEvent)
        }
    }
    }
}


@Composable
private fun CalendarScreenContent(
    state: CalendarState,
    onUiEvent: (CalendarEvent.UI) -> Unit,
    onActionEvent: (CalendarEvent.Action) -> Unit,
) {
    BgmTabHorizontalPager(
        modifier = Modifier.fillMaxSize(),
        tabs = calendarWeekDays,
        initialPage = currentWeekDay().let { if (state.isToday) it - 1 else if (it == 7) 0 else it },
        collapseTabBar = true,
    ) {
        val type = calendarWeekDays[it].type.toString()
        val sections = state.calendarMap[type].orEmpty()
        CalendarScreenPage(state, sections, onUiEvent, onActionEvent)
    }
}


@Composable
private fun CalendarScreenPage(
    state: CalendarState,
    sections: List<ComposeHomeSection>,
    onUiEvent: (CalendarEvent.UI) -> Unit,
    onActionEvent: (CalendarEvent.Action) -> Unit,
) {
    val distinctSections = remember(sections) { sections.distinctBy { it.subject.id } }
    if (state.isGrid) {
        val gridCells = if (isExtraSmallScreen) GridCells.Fixed(3) else GridCells.Adaptive(100.dp)
        val lazyGridState = rememberScrollUpLazyGridState()

        LazyVerticalGrid(
            modifier = Modifier.fillMaxSize(),
            columns = gridCells,
            state = lazyGridState,
            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            contentPadding = PaddingValues(ContentMarginGrid)
        ) {
            items(
                items = distinctSections,
                key = { it.subject.id },
                contentType = { CONTENT_TYPE_SUBJECT_CARD },
            ) { item ->
                SubjectCardItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .sharedContainerBounds(
                            key = SharedTransitionKeys.subjectCard(item.subject.id),
                            shape = MaterialTheme.shapes.small,
                            enabled = item.subject.id > 0L,
                        ),
                    coverModifier = Modifier.sharedCoverElement(
                        key = SharedTransitionKeys.subjectCover(item.subject.id),
                        enabled = item.subject.id > 0L,
                    ),
                    display = remember(item.subject) { ComposeSubjectRelation(item.subject) },
                    style = MaterialTheme.typography.bodyMedium,
                    onClick = remember(item.subject.id, onUiEvent) {
                        {
                            SharedTransitionOrigins.selectSubject(item.subject.id)
                            onUiEvent(CalendarEvent.UI.OnNavScreen(Screen.SubjectDetail(item.subject.id)))
                        }
                    }
                )
            }
        }
    } else {
        val lazyListState = rememberScrollUpLazyListState()

        LazyColumn(
            state = lazyListState,
            modifier = Modifier.fillMaxSize()
        ) {
            items(
                items = distinctSections,
                key = { it.subject.id },
                contentType = { CONTENT_TYPE_SUBJECT_LINE },
            ) { item ->
                SubjectLineItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .sharedContainerBounds(
                            key = SharedTransitionKeys.subjectCard(item.subject.id),
                            shape = MaterialTheme.shapes.small,
                            enabled = item.subject.id > 0L,
                        ),
                    coverModifier = Modifier.sharedCoverElement(
                        key = SharedTransitionKeys.subjectCover(item.subject.id),
                        enabled = item.subject.id > 0L,
                    ),
                    contentPadding = PaddingValues(horizontal = ContentMargin, vertical = 12.dp),
                    display = remember(item.subject) { ComposeSubjectRelation(item.subject) },
                    onClick = remember(item.subject.id, onUiEvent) {
                        {
                            SharedTransitionOrigins.selectSubject(item.subject.id)
                            onUiEvent(CalendarEvent.UI.OnNavScreen(Screen.SubjectDetail(item.subject.id)))
                        }
                    }
                )
            }
        }
    }
}

/**
 * 每日放送页面的静态骨架占位，匹配星期标签栏以及当前的网格/列表布局模式。
 *
 * @param isGrid 当前是否处于网格视图模式
 */
@Composable
private fun CalendarScreenSkeleton(
    isGrid: Boolean,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SkeletonChipRow(
                count = calendarWeekDays.size,
                chipWidth = 44.dp,
                chipHeight = 20.dp,
                contentPadding = PaddingValues(horizontal = ContentMargin, vertical = ContentMarginHalf),
                spacing = ContentMargin,
            )
        }
        BgmHorizontalDivider()
        if (isGrid) {
            SkeletonSubjectGrid(
                columns = if (isExtraSmallScreen) 3 else 4,
                rows = 4,
                contentPadding = PaddingValues(ContentMarginGrid),
                horizontalSpacing = ContentMarginHalf,
                verticalSpacing = ContentMarginHalf,
            )
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                repeat(8) {
                    SubjectLineSkeletonItem(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = ContentMargin, vertical = 12.dp),
                    )
                }
            }
        }
    }
}
