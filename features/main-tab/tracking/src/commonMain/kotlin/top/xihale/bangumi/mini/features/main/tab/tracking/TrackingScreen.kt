package top.xihale.bangumi.mini.features.main.tab.tracking

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.orbitmvi.orbit.compose.collectAsState
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.episode_action_remove
import top.xihale.bangumi.mini.core_resource.resources.global_search
import top.xihale.bangumi.mini.core_resource.resources.ic_action_close
import top.xihale.bangumi.mini.core_resource.resources.ic_action_search
import top.xihale.bangumi.mini.core_resource.resources.ic_action_undo
import top.xihale.bangumi.mini.core_resource.resources.ic_arrow_down
import top.xihale.bangumi.mini.core_resource.resources.title_process
import top.xihale.bangumi.mini.core_resource.resources.tracking_filter_airing_today
import top.xihale.bangumi.mini.core_resource.resources.tracking_filter_clear_cd
import top.xihale.bangumi.mini.core_resource.resources.tracking_filter_placeholder
import top.xihale.bangumi.mini.core_resource.resources.tracking_filter_reset
import top.xihale.bangumi.mini.core_resource.resources.tracking_filter_unwatched_aired
import top.xihale.bangumi.mini.core_resource.resources.tracking_marked_ep_to
import top.xihale.bangumi.mini.core_resource.resources.tracking_marked_vol_to
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_sort_asc
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_sort_desc
import top.xihale.bangumi.mini.features.main.tab.tracking.business.ComposePendingProgressUndo
import top.xihale.bangumi.mini.features.main.tab.tracking.business.TrackingEvent
import top.xihale.bangumi.mini.features.main.tab.tracking.business.TrackingState
import top.xihale.bangumi.mini.features.main.tab.tracking.business.TrackingViewModel
import top.xihale.bangumi.mini.features.main.tab.tracking.business.filterTrackingItems
import top.xihale.bangumi.mini.features.main.tab.tracking.page.TrackingPageScreen
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.settings.SettingTrackingSortMode
import top.xihale.bangumi.mini.shared.data.manager.shared.currentSettings
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.chip.DropMenuChip
import top.xihale.bangumi.mini.shared.ui.component.layout.BgmRequireLogin
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonBox
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonLine
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.pager.BgmTabHorizontalPager
import top.xihale.bangumi.mini.shared.ui.component.scroll.LocalZenChromeState
import top.xihale.bangumi.mini.shared.ui.component.scroll.ZenCollapsibleHeader
import top.xihale.bangumi.mini.shared.ui.component.scroll.ZenStatusBarScrim
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberEffectiveZenChromeState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenScrollSource
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import top.xihale.bangumi.mini.shared.ui.view.subject.LocalSubjectQuickCollect
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenControlDefaults
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSelectablePill

/**
 * 追番进度页面路由入口，绑定 [TrackingViewModel] 并处理导航回调。
 *
 * @param viewModel 追番进度状态控制器。
 * @param onNavUp 返回上一级回调。
 * @param onNavScreen 跳转目标页面回调。
 */
@Composable
fun TrackingRoute(
    viewModel: TrackingViewModel,
    onNavUp: () -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    val uiState by viewModel.collectAsState()

    viewModel.collectBaseSideEffect {

    }

    TrackingScreen(
        uiState = uiState,
        onActionEvent = viewModel::onEvent,
        onUiEvent = {
            when (it) {
                is TrackingEvent.UI.OnNavUp -> onNavUp()
                is TrackingEvent.UI.OnNavScreen -> onNavScreen(it.screen)
            }
        },
    )
}

@Composable
private fun TrackingScreen(
    uiState: UiState<TrackingState>,
    onUiEvent: (TrackingEvent.UI) -> Unit,
    onActionEvent: (TrackingEvent.Action) -> Unit,
) {
    val quickCollect = LocalSubjectQuickCollect.current
    val zenScope = rememberEffectiveZenChromeState(enabled = currentSettings().ui.zenMode)

    CompositionLocalProvider(LocalZenChromeState provides zenScope.state) {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .zenScrollSource(zenScope),
                topBar = {
                    ZenCollapsibleHeader(state = zenScope.state) {
                        BgmTopAppBar(
                            title = stringResource(Res.string.title_process),
                            actions = {
                                IconButton(onClick = { onUiEvent(TrackingEvent.UI.OnNavScreen(Screen.SearchInput())) }) {
                                    Icon(
                                        imageVector = vectorResource(Res.drawable.ic_action_search),
                                        contentDescription = stringResource(Res.string.global_search)
                                    )
                                }
                            },
                            onNavigationClick = { onUiEvent(TrackingEvent.UI.OnNavUp) }
                        )
                    }
                }
            ) { innerPadding ->
                BgmRequireLogin(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(bottom = zenContentBottomPadding()),
                ) {
                    StateLayout(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        enablePullRefresh = true,
                        pullRefreshIndicatorPaddingTop = 48.dp,
                        onRefresh = { loading -> onActionEvent(TrackingEvent.Action.OnRefresh(loading)) },
                        uiState = uiState,
                        loadingContent = {
                            TrackingScreenSkeleton(tabCount = uiState.data.tabs.size.coerceAtLeast(3))
                        },
                    ) { state ->
                        TrackingScreenContent(
                            state = state,
                            onUiEvent = onUiEvent,
                            onActionEvent = onActionEvent,
                            onLongClickSubject = { subject ->
                                quickCollect(subject)
                            },
                        )
                    }
                }
            }

            ZenStatusBarScrim(
                chromeState = zenScope.state,
                modifier = Modifier.align(Alignment.TopStart),
            )

            // 进度更新延迟提交时的撤销提示条，悬浮于底部导航栏上方
            TrackingPendingUndoBar(
                undo = uiState.data.pendingUndo,
                onUndo = { undoId ->
                    onActionEvent(TrackingEvent.Action.OnUndoPendingProgress(undoId))
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        start = ContentMargin,
                        end = ContentMargin,
                        bottom = zenContentBottomPadding(extra = 8.dp),
                    ),
            )
        }
    }
}

/**
 * 追番进度延迟提交时的底部轻量撤销条，包含操作反馈文案、撤销按钮与线性倒计时进度条。
 *
 * @param undo 当前待提交操作的撤销信息；为 `null` 时平滑收起。
 * @param onUndo 点击撤销按钮时的回调，参数为对应操作 ID。
 * @param modifier 外部修饰符。
 */
@Composable
private fun TrackingPendingUndoBar(
    undo: ComposePendingProgressUndo?,
    onUndo: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var displayedUndo by remember { mutableStateOf<ComposePendingProgressUndo?>(null) }
    if (undo != null) {
        displayedUndo = undo
    }

    AnimatedVisibility(
        visible = undo != null,
        modifier = modifier,
        enter = fadeIn(animationSpec = tween(durationMillis = 180)) +
            slideInVertically(animationSpec = tween(durationMillis = 220)) { it / 2 },
        exit = fadeOut(animationSpec = tween(durationMillis = 160)) +
            slideOutVertically(animationSpec = tween(durationMillis = 180)) { it / 2 },
    ) {
        val currentUndo = displayedUndo ?: return@AnimatedVisibility
        val progress = remember(currentUndo.id) { Animatable(1f) }
        LaunchedEffect(currentUndo.id) {
            progress.snapTo(1f)
            progress.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = currentUndo.durationMillis.toInt(),
                    easing = LinearEasing,
                ),
            )
        }

        val message = if (currentUndo.isVolume) {
            stringResource(Res.string.tracking_marked_vol_to, currentUndo.targetLabel)
        } else {
            stringResource(Res.string.tracking_marked_ep_to, currentUndo.targetLabel)
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 8.dp,
            tonalElevation = 0.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ContentMargin, vertical = ContentMarginHalf + 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ContentMargin),
                ) {
                    Text(
                        modifier = Modifier.weight(1f),
                        text = message,
                        style = MaterialTheme.typography.bodyMedium.tabularNums(),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.small)
                            .clickable { onUndo(currentUndo.id) }
                            .padding(horizontal = ContentMarginHalf, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = vectorResource(Res.drawable.ic_action_undo),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(Res.string.episode_action_remove),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.value.coerceIn(0f, 1f))
                            .height(2.dp)
                            .background(MaterialTheme.colorScheme.primary),
                    )
                }
            }
        }
    }
}


@Composable
private fun TrackingScreenContent(
    state: TrackingState,
    onUiEvent: (TrackingEvent.UI) -> Unit,
    onActionEvent: (TrackingEvent.Action) -> Unit,
    onLongClickSubject: (ComposeSubject) -> Unit = {},
) {
    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { state.tabs.size },
    )
    val activeSubjectType = state.tabs.getOrNull(pagerState.currentPage)?.type ?: SubjectType.ANIME
    val showAirFilters = activeSubjectType == SubjectType.ANIME || activeSubjectType == SubjectType.REAL
    val pinnedSubjectIdSet = remember(state.pinnedSubjectIds) {
        state.pinnedSubjectIds.toHashSet()
    }

    BgmTabHorizontalPager(
        modifier = Modifier.fillMaxSize(),
        tabs = state.tabs,
        pagerState = pagerState,
        collapseTabBar = true,
        divider = {
            TrackingInlineFilterBar(
                query = state.filterQuery,
                sortMode = state.sortMode,
                sortDesc = state.sortDesc,
                filterAiringToday = state.filterAiringToday,
                filterHasUnwatchedAired = state.filterHasUnwatchedAired,
                showAirFilters = showAirFilters,
                hasActiveFilters = state.filterQuery.isNotBlank() ||
                    (showAirFilters && (state.filterAiringToday || state.filterHasUnwatchedAired)),
                onQueryChange = { onActionEvent(TrackingEvent.Action.OnFilterQueryChange(it)) },
                onSelectSortMode = { onActionEvent(TrackingEvent.Action.OnSelectSortMode(it)) },
                onToggleSortDirection = { onActionEvent(TrackingEvent.Action.OnToggleSortDirection) },
                onToggleAiringToday = { onActionEvent(TrackingEvent.Action.OnToggleFilterAiringToday) },
                onToggleHasUnwatchedAired = { onActionEvent(TrackingEvent.Action.OnToggleFilterHasUnwatchedAired) },
                onClearFilters = { onActionEvent(TrackingEvent.Action.OnClearFilters) },
            )
        },
    ) { pageIndex ->
        val pageSubjectType = state.tabs[pageIndex].type
        val rawItems = when (pageSubjectType) {
            SubjectType.ANIME -> state.progressAnime
            SubjectType.REAL -> state.progressReal
            SubjectType.BOOK -> state.progressBook
            else -> persistentListOf()
        }
        val filteredItems = remember(
            rawItems,
            pageSubjectType,
            state.filterQuery,
            state.filterAiringToday,
            state.filterHasUnwatchedAired,
        ) {
            filterTrackingItems(
                items = rawItems,
                subjectType = pageSubjectType,
                query = state.filterQuery,
                airingTodayOnly = state.filterAiringToday,
                hasUnwatchedAiredOnly = state.filterHasUnwatchedAired,
            )
        }
        val hasActiveFiltersForTab = state.filterQuery.isNotBlank() ||
            ((pageSubjectType == SubjectType.ANIME || pageSubjectType == SubjectType.REAL) &&
                (state.filterAiringToday || state.filterHasUnwatchedAired))

        TrackingPageScreen(
            subjectType = pageSubjectType,
            items = filteredItems,
            pinnedSubjectIds = pinnedSubjectIdSet,
            showSlideHint = !state.trackingSlideHintDismissed,
            onDismissSlideHint = { onActionEvent(TrackingEvent.Action.OnDismissTrackingSlideHint) },
            hasActiveFilters = hasActiveFiltersForTab,
            onClearFilters = { onActionEvent(TrackingEvent.Action.OnClearFilters) },
            onUiEvent = onUiEvent,
            onActionEvent = onActionEvent,
            onLongClickSubject = onLongClickSubject,
        )
    }
}

/**
 * 位于分页标签栏下方、随 [ZenCollapsibleHeader] 联动收起的内联筛选与排序栏。
 *
 * 包含实时中/原名标题输入框、全分页通用的排序模式下拉菜单与方向切换按钮，
 * 以及动画/三次元分页下的“今日放送”、“有未看已播”快捷筛选胶囊。
 *
 * @param query 当前标题筛选关键词。
 * @param sortMode 当前排序模式，取值见 [SettingTrackingSortMode]。
 * @param sortDesc 当前是否启用倒序排列。
 * @param filterAiringToday 是否启用“今日放送”快捷筛选。
 * @param filterHasUnwatchedAired 是否启用“有未看已播”快捷筛选。
 * @param showAirFilters 当前分页是否展示放送状态快捷筛选胶囊。
 * @param hasActiveFilters 当前分页是否存在任意生效筛选条件。
 * @param onQueryChange 关键词变更回调。
 * @param onSelectSortMode 选择排序模式回调。
 * @param onToggleSortDirection 翻转排序方向回调。
 * @param onToggleAiringToday 切换“今日放送”筛选回调。
 * @param onToggleHasUnwatchedAired 切换“有未看已播”筛选回调。
 * @param onClearFilters 清空全部筛选条件回调。
 * @param modifier 外部修饰符。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TrackingInlineFilterBar(
    query: String,
    @SettingTrackingSortMode sortMode: Int,
    sortDesc: Boolean,
    filterAiringToday: Boolean,
    filterHasUnwatchedAired: Boolean,
    showAirFilters: Boolean,
    hasActiveFilters: Boolean,
    onQueryChange: (String) -> Unit,
    onSelectSortMode: (Int) -> Unit,
    onToggleSortDirection: () -> Unit,
    onToggleAiringToday: () -> Unit,
    onToggleHasUnwatchedAired: () -> Unit,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    var isFocused by remember { mutableStateOf(false) }
    val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Color>()
    val borderColor by animateColorAsState(
        targetValue = if (isFocused || query.isNotBlank()) {
            ZenControlDefaults.activeBorderColor()
        } else {
            ZenControlDefaults.borderColor()
        },
        animationSpec = effectsSpec,
        label = "TrackingFilterBorder",
    )
    val controlShape = ZenControlDefaults.shape()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = ContentMargin,
                end = ContentMargin,
                top = ContentMarginHalf / 2,
                bottom = ContentMarginHalf,
            ),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(ZenControlDefaults.Height)
                .background(MaterialTheme.colorScheme.surfaceContainerLow, controlShape)
                .border(
                    width = ZenControlDefaults.BorderWidth,
                    color = borderColor,
                    shape = controlShape,
                )
                .padding(
                    start = ContentMarginHalf + 2.dp,
                    end = if (query.isNotEmpty()) 0.dp else ContentMarginHalf,
                ),
            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                modifier = Modifier.size(16.dp),
                imageVector = vectorResource(Res.drawable.ic_action_search),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(Res.string.tracking_filter_placeholder),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isFocused = it.isFocused },
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = { keyboardController?.hide() },
                    ),
                )
            }
            if (query.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .width(48.dp)
                        .requiredHeight(48.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = { onQueryChange("") }),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        modifier = Modifier.size(14.dp),
                        imageVector = vectorResource(Res.drawable.ic_action_close),
                        contentDescription = stringResource(Res.string.tracking_filter_clear_cd),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DropMenuChip(
                options = TabTokens.settingTrackingSortModeItems,
                current = sortMode,
                isActive = sortMode != SettingTrackingSortMode.ON_AIR,
                onOptionClick = { onSelectSortMode(it.type) },
            )
            TrackingSortDirectionPill(
                sortDesc = sortDesc,
                onClick = onToggleSortDirection,
            )
            if (showAirFilters) {
                ZenSelectablePill(
                    label = stringResource(Res.string.tracking_filter_airing_today),
                    selected = filterAiringToday,
                    onClick = onToggleAiringToday,
                    height = 30.dp,
                )
                ZenSelectablePill(
                    label = stringResource(Res.string.tracking_filter_unwatched_aired),
                    selected = filterHasUnwatchedAired,
                    onClick = onToggleHasUnwatchedAired,
                    height = 30.dp,
                )
            }
            if (hasActiveFilters) {
                Text(
                    text = stringResource(Res.string.tracking_filter_reset),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.extraSmall)
                        .clickable(onClick = onClearFilters)
                        .padding(horizontal = ContentMarginHalf, vertical = 4.dp),
                )
            }
        }
    }
}

/**
 * 追番进度内联排序方向切换胶囊，与 [DropMenuChip] 保持一致的 Zen 控件高度与描边。
 *
 * @param sortDesc 当前是否处于倒序状态。
 * @param onClick 点击翻转排序方向回调。
 * @param modifier 外部修饰符。
 */
@Composable
private fun TrackingSortDirectionPill(
    sortDesc: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val arrowRotation by animateFloatAsState(
        targetValue = if (sortDesc) 0f else 180f,
        label = "TrackingSortDirectionArrow",
    )
    Surface(
        modifier = modifier,
        onClick = onClick,
        shape = ZenControlDefaults.shape(),
        color = if (sortDesc) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        contentColor = if (sortDesc) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        border = BorderStroke(
            width = ZenControlDefaults.BorderWidth,
            color = if (sortDesc) {
                ZenControlDefaults.activeBorderColor()
            } else {
                ZenControlDefaults.borderColor()
            },
        ),
    ) {
        Box(
            modifier = Modifier
                .height(ZenControlDefaults.Height)
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                modifier = Modifier
                    .size(16.dp)
                    .rotate(arrowRotation),
                imageVector = vectorResource(Res.drawable.ic_arrow_down),
                contentDescription = stringResource(
                    if (sortDesc) Res.string.zen_filter_sort_desc else Res.string.zen_filter_sort_asc
                ),
            )
        }
    }
}

/**
 * 追番进度页面的静态骨架占位，匹配顶部下划线标签栏及开放画布风格的 [TrackingPageScreen] 排布。
 *
 * @param tabCount 顶部标签占位数量。
 */
@Composable
private fun TrackingScreenSkeleton(
    tabCount: Int,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = ContentMargin,
                    end = ContentMargin,
                    top = 12.dp,
                    bottom = 10.dp,
                ),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            repeat(tabCount) { index ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SkeletonBox(
                        modifier = Modifier
                            .width(if (index == 0) 40.dp else 36.dp)
                            .height(18.dp),
                        shape = MaterialTheme.shapes.extraSmall,
                    )
                    SkeletonBox(
                        modifier = Modifier
                            .width(26.dp)
                            .height(3.dp),
                        shape = MaterialTheme.shapes.extraSmall,
                        color = if (index == 0) {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        } else {
                            Color.Transparent
                        },
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = ContentMargin,
                    end = ContentMargin,
                    top = ContentMargin,
                    bottom = ContentMarginHalf,
                ),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            repeat(4) {
                TrackingItemSkeleton()
            }
        }
    }
}

/**
 * 单条追番进度的无框静态骨架占位，匹配封面、标题、内联元数据、进度条、`+` 按钮及双行剧集格子。
 */
@Composable
private fun TrackingItemSkeleton() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ContentMargin),
            verticalAlignment = Alignment.Top,
        ) {
            SkeletonBox(
                modifier = Modifier
                    .width(72.dp)
                    .aspectRatio(3 / 4f),
                shape = MaterialTheme.shapes.medium,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            ) {
                SkeletonLine(height = 16.dp, fraction = 0.78f)
                SkeletonLine(
                    height = 12.dp,
                    fraction = 0.48f,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf + 4.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SkeletonLine(
                            height = 10.dp,
                            fraction = 0.28f,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        )
                        SkeletonLine(height = 4.dp, fraction = 1f)
                    }
                    SkeletonBox(
                        modifier = Modifier.size(40.dp),
                        shape = MaterialTheme.shapes.small,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(ContentMargin)) {
                    repeat(3) {
                        SkeletonBox(
                            modifier = Modifier
                                .width(44.dp)
                                .height(12.dp),
                            shape = MaterialTheme.shapes.extraSmall,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        )
                    }
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    repeat(7) {
                        SkeletonBox(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp),
                            shape = MaterialTheme.shapes.extraSmall,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        )
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun PreviewTrackingScreen() {
    PreviewColumn(modifier = Modifier.fillMaxSize()) {
        TrackingScreen(
            uiState = UiState(
                TrackingState()
            ),
            onActionEvent = {},
            onUiEvent = {}
        )
    }
}
