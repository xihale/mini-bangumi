package top.xihale.bangumi.mini.features.main.tab.home

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.orbitmvi.orbit.compose.collectAsState
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.calendar_filter_empty_subtitle
import top.xihale.bangumi.mini.core_resource.resources.calendar_filter_empty_title
import top.xihale.bangumi.mini.core_resource.resources.calendar_filter_only_collected
import top.xihale.bangumi.mini.core_resource.resources.calendar_filter_show_all
import top.xihale.bangumi.mini.core_resource.resources.calendar_title
import top.xihale.bangumi.mini.core_resource.resources.ic_action_bookmark_add
import top.xihale.bangumi.mini.core_resource.resources.ic_action_bookmark_added
import top.xihale.bangumi.mini.core_resource.resources.ic_action_grid_view
import top.xihale.bangumi.mini.core_resource.resources.ic_action_line_style
import top.xihale.bangumi.mini.core_resource.resources.subject_rate_count
import top.xihale.bangumi.mini.features.main.tab.home.business.CalendarEvent
import top.xihale.bangumi.mini.features.main.tab.home.business.CalendarState
import top.xihale.bangumi.mini.features.main.tab.home.business.CalendarViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.utils.currentWeekDay
import top.xihale.bangumi.mini.shared.core.utils.toFixed
import top.xihale.bangumi.mini.shared.data.manager.shared.currentSettings
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeHomeSection
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.button.collectionButtonColors
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonBox
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonSubjectGrid
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptyState
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionKeys
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionOrigins
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedContainerBounds
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedCoverElement
import top.xihale.bangumi.mini.shared.ui.component.pager.BgmTabHorizontalPager
import top.xihale.bangumi.mini.shared.ui.component.scroll.LocalZenChromeState
import top.xihale.bangumi.mini.shared.ui.component.scroll.ZenCollapsibleHeader
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberEffectiveZenChromeState
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyGridState
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyListState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenScrollSource
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens.calendarWeekDays
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.kts.isExtraSmallScreen
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginGrid
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import top.xihale.bangumi.mini.shared.ui.view.subject.LocalSubjectQuickCollect
import top.xihale.bangumi.mini.shared.ui.view.subject.SubjectCardItem
import top.xihale.bangumi.mini.shared.ui.view.subject.SubjectLineSkeletonItem
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenEditorialCard
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenPillHeight
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenRankPill
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenScoreBadge
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenStatusPill
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenUnobstructedCover

private const val CONTENT_TYPE_SUBJECT_CARD = "SubjectCard"
private const val CONTENT_TYPE_SUBJECT_LINE = "SubjectLine"

/**
 * 每日放送页面路由入口，绑定 [CalendarViewModel] 并处理导航回调。
 *
 * @param viewModel 每日放送状态控制器。
 * @param onNavUp 返回上一级回调。
 * @param onNavScreen 跳转目标页面回调。
 */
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

    val surfaceColor = MaterialTheme.colorScheme.surface

    CompositionLocalProvider(LocalZenChromeState provides zenScope.state) {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .zenScrollSource(zenScope),
                topBar = {
                    ZenCollapsibleHeader(state = zenScope.state) {
                        BgmTopAppBar(
                            title = stringResource(Res.string.calendar_title),
                            actions = {
                                CalendarCollectedFilterButton(
                                    selected = uiState.data.onlyCollected,
                                    onClick = { onActionEvent(CalendarEvent.Action.OnToggleOnlyCollected) },
                                )
                                IconButton(onClick = { onActionEvent(CalendarEvent.Action.OnChangeLayoutMode) }) {
                                    uiState.data.run {
                                        Icon(
                                            imageVector = if (isGrid) {
                                                vectorResource(Res.drawable.ic_action_line_style)
                                            } else {
                                                vectorResource(Res.drawable.ic_action_grid_view)
                                            },
                                            contentDescription = null
                                        )
                                    }
                                }
                            },
                            onNavigationClick = { onUiEvent(CalendarEvent.UI.OnNavUp) }
                        )
                    }
                }
            ) { innerPadding ->
                StateLayout(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    onRefresh = { onActionEvent(CalendarEvent.Action.OnRefresh(it)) },
                    uiState = uiState,
                    loadingContent = {
                        CalendarScreenSkeleton(isGrid = uiState.data.isGrid)
                    },
                ) { state ->
                    CalendarScreenContent(state, onUiEvent, onActionEvent)
                }
            }

            // 折叠态状态栏保护遮罩与顶部渐变缓冲
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsTopHeight(WindowInsets.statusBars)
                        .drawBehind {
                            val fraction = zenScope.state.collapseFraction.coerceIn(0f, 1f)
                            if (fraction > 0f) {
                                drawRect(color = surfaceColor, alpha = 0.96f * fraction)
                            }
                        },
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(ContentMarginHalf)
                        .drawBehind {
                            val fraction = zenScope.state.collapseFraction.coerceIn(0f, 1f)
                            if (fraction > 0f) {
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            surfaceColor.copy(alpha = 0.85f * fraction),
                                            Color.Transparent,
                                        ),
                                    ),
                                )
                            }
                        },
                )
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
        expandOnPageChange = false,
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
    val visibleSections = remember(sections, state.onlyCollected, state.collectionStatusMap) {
        state.visibleSections(sections)
    }
    if (state.onlyCollected && visibleSections.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = zenContentBottomPadding()),
            contentAlignment = Alignment.Center,
        ) {
            ZenEmptyState(
                title = stringResource(Res.string.calendar_filter_empty_title),
                subtitle = stringResource(Res.string.calendar_filter_empty_subtitle),
                icon = Res.drawable.ic_action_bookmark_add,
                actionText = stringResource(Res.string.calendar_filter_show_all),
                onAction = { onActionEvent(CalendarEvent.Action.OnResetCollectedFilter) },
            )
        }
        return
    }
    if (state.isGrid) {
        val gridCells = if (isExtraSmallScreen) GridCells.Fixed(3) else GridCells.Adaptive(100.dp)
        val lazyGridState = rememberScrollUpLazyGridState()

        LazyVerticalGrid(
            modifier = Modifier.fillMaxSize(),
            columns = gridCells,
            state = lazyGridState,
            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            contentPadding = PaddingValues(
                start = ContentMarginGrid,
                end = ContentMarginGrid,
                top = ContentMarginHalf,
                bottom = zenContentBottomPadding(),
            ),
        ) {
            items(
                items = visibleSections,
                key = { it.subject.id },
                contentType = { CONTENT_TYPE_SUBJECT_CARD },
            ) { item ->
                SubjectCardItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .sharedContainerBounds(
                            key = SharedTransitionKeys.subjectCard(item.subject.id),
                            shape = MaterialTheme.shapes.medium,
                            enabled = item.subject.id > 0L,
                        ),
                    coverModifier = Modifier.sharedCoverElement(
                        key = SharedTransitionKeys.subjectCover(item.subject.id),
                        enabled = item.subject.id > 0L,
                    ),
                    display = remember(item.subject) { ComposeSubjectRelation(item.subject) },
                    style = MaterialTheme.typography.bodyMedium,
                    collectionType = state.collectionTypeOf(item.subject.id),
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
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = ContentMargin,
                end = ContentMargin,
                top = ContentMarginHalf,
                bottom = zenContentBottomPadding(),
            ),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            items(
                items = visibleSections,
                key = { it.subject.id },
                contentType = { CONTENT_TYPE_SUBJECT_LINE },
            ) { item ->
                CalendarSubjectListItem(
                    item = item,
                    collectionType = state.collectionTypeOf(item.subject.id),
                    onClick = remember(item.subject.id, onUiEvent) {
                        {
                            SharedTransitionOrigins.selectSubject(item.subject.id)
                            onUiEvent(CalendarEvent.UI.OnNavScreen(Screen.SubjectDetail(item.subject.id)))
                        }
                    },
                )
            }
        }
    }
}

/**
 * 每日放送顶部栏“仅看收藏”筛选切换胶囊按钮。
 *
 * @param selected 当前是否开启“仅看收藏”筛选。
 * @param onClick 点击切换回调。
 */
@Composable
private fun CalendarCollectedFilterButton(
    selected: Boolean,
    onClick: () -> Unit,
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = ContentMarginHalf, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                modifier = Modifier.size(16.dp),
                imageVector = vectorResource(
                    if (selected) Res.drawable.ic_action_bookmark_added else Res.drawable.ic_action_bookmark_add
                ),
                contentDescription = null,
                tint = contentColor,
            )
            Text(
                text = stringResource(Res.string.calendar_filter_only_collected),
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                maxLines = 1,
            )
        }
    }
}

/**
 * 每日放送列表模式的无边框编辑风卡片项，采用无遮挡 3:4 封面与内联收藏状态/评分/排名胶囊，支持长按快捷收藏。
 *
 * @param item 每日放送条目数据。
 * @param collectionType 当前用户的收藏状态，非 [CollectionType.UNKNOWN] 时展示状态胶囊。
 * @param onLongClick 可选长按回调，默认触发全局快捷收藏。
 * @param onClick 点击条目跳转详情回调。
 */
@Composable
private fun CalendarSubjectListItem(
    item: ComposeHomeSection,
    @CollectionType collectionType: Int = CollectionType.UNKNOWN,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val subject = item.subject
    val subtitle = subject.info.ifBlank { subject.summary }
    val quickCollect = LocalSubjectQuickCollect.current
    val resolvedLongClick = onLongClick ?: remember(quickCollect, subject) {
        if (subject.id > 0L) ({ quickCollect(subject) }) else null
    }
    val hasCollectionBadge = collectionType != CollectionType.UNKNOWN

    ZenEditorialCard(
        modifier = Modifier
            .fillMaxWidth()
            .sharedContainerBounds(
                key = SharedTransitionKeys.subjectCard(subject.id),
                shape = MaterialTheme.shapes.large,
                enabled = subject.id > 0L,
            )
            .clip(MaterialTheme.shapes.large)
            .combinedClickable(
                onClick = onClick,
                onLongClick = resolvedLongClick,
            ),
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(ContentMargin),
            horizontalArrangement = Arrangement.spacedBy(ContentMargin),
            verticalAlignment = Alignment.Top,
        ) {
            ZenUnobstructedCover(
                modifier = Modifier
                    .width(76.dp)
                    .sharedCoverElement(
                        key = SharedTransitionKeys.subjectCover(subject.id),
                        enabled = subject.id > 0L,
                    ),
                model = subject.images.displayMediumImage,
                contentDescription = subject.displayName,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            ) {
                Text(
                    text = subject.displayName,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (hasCollectionBadge || subject.rating.score > 0 || subject.rating.rank > 0 || subject.rating.total > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                    ) {
                        if (hasCollectionBadge) {
                            val buttonColors = collectionButtonColors(collectionType)
                            ZenStatusPill(
                                text = CollectionType.string(subject.type, collectionType),
                                containerColor = buttonColors.containerColor,
                                contentColor = buttonColors.contentColor,
                            )
                        }
                        if (subject.rating.score > 0) {
                            ZenScoreBadge(
                                scoreText = subject.rating.score.toFixed(1).toString(),
                            )
                        }
                        if (subject.rating.rank > 0) {
                            ZenRankPill(rankText = subject.rating.rank.toString())
                        }
                        if (subject.rating.total > 0) {
                            Text(
                                text = stringResource(Res.string.subject_rate_count, subject.rating.total),
                                style = MaterialTheme.typography.labelSmall.tabularNums(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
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
                .padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(calendarWeekDays.size) { index ->
                SkeletonBox(
                    modifier = Modifier
                        .width(if (index == 0) 56.dp else 52.dp)
                        .height(ZenPillHeight),
                    shape = MaterialTheme.shapes.small,
                )
            }
        }
        if (isGrid) {
            SkeletonSubjectGrid(
                columns = if (isExtraSmallScreen) 3 else 4,
                rows = 4,
                contentPadding = PaddingValues(
                    start = ContentMarginGrid,
                    end = ContentMarginGrid,
                    top = ContentMarginHalf,
                    bottom = ContentMarginGrid,
                ),
                horizontalSpacing = ContentMarginHalf,
                verticalSpacing = ContentMarginHalf,
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
                verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            ) {
                repeat(6) {
                    ZenEditorialCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        SubjectLineSkeletonItem(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(ContentMargin),
                        )
                    }
                }
            }
        }
    }
}
