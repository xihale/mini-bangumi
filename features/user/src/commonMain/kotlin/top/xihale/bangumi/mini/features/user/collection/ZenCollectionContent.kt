package top.xihale.bangumi.mini.features.user.collection

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.stringResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.collection_move_to_doing_message
import top.xihale.bangumi.mini.core_resource.resources.collection_move_to_doing_title
import top.xihale.bangumi.mini.core_resource.resources.empty_collection_subtitle
import top.xihale.bangumi.mini.core_resource.resources.empty_collection_title
import top.xihale.bangumi.mini.core_resource.resources.global_all
import top.xihale.bangumi.mini.core_resource.resources.global_anime
import top.xihale.bangumi.mini.core_resource.resources.global_book
import top.xihale.bangumi.mini.core_resource.resources.global_cancel
import top.xihale.bangumi.mini.core_resource.resources.global_confirm
import top.xihale.bangumi.mini.core_resource.resources.global_empty_tip
import top.xihale.bangumi.mini.core_resource.resources.global_game
import top.xihale.bangumi.mini.core_resource.resources.global_music
import top.xihale.bangumi.mini.core_resource.resources.global_progress
import top.xihale.bangumi.mini.core_resource.resources.global_real
import top.xihale.bangumi.mini.core_resource.resources.global_refresh
import top.xihale.bangumi.mini.core_resource.resources.global_sort_date
import top.xihale.bangumi.mini.core_resource.resources.global_sort_match
import top.xihale.bangumi.mini.core_resource.resources.global_sort_rank
import top.xihale.bangumi.mini.core_resource.resources.global_sort_rate
import top.xihale.bangumi.mini.core_resource.resources.global_sort_rating
import top.xihale.bangumi.mini.core_resource.resources.global_sort_title
import top.xihale.bangumi.mini.core_resource.resources.global_sort_update
import top.xihale.bangumi.mini.core_resource.resources.ic_nav_browse
import top.xihale.bangumi.mini.core_resource.resources.zen_empty_filtered_desc
import top.xihale.bangumi.mini.core_resource.resources.zen_empty_filtered_title
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_clear_all
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_display
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_global_score
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_range_personal_pair
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_range_personal_single
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_range_score_max
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_range_score_min
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_range_score_pair
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_range_year_pair
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_range_year_single
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_rating_gte
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_show_comment
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_show_rank
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_show_tags
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_visibility
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_visibility_private
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_visibility_public
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_year
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_year_all
import top.xihale.bangumi.mini.core_resource.resources.zen_has_comment
import top.xihale.bangumi.mini.core_resource.resources.zen_result_count
import top.xihale.bangumi.mini.core_resource.resources.zen_unrated
import top.xihale.bangumi.mini.features.subject.page.SubjectPageRoute
import top.xihale.bangumi.mini.shared.core.types.CollectionSortField
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.CollectionViewMode
import top.xihale.bangumi.mini.shared.core.types.SortDirection
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.utils.currentYear
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectFilterRange
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.ui.component.layout.LocalCollapsingPullRefresh
import top.xihale.bangumi.mini.shared.ui.component.layout.refresh.PullToRefreshBox
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptyAction
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptySpec
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptyState
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenErrorState
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionKeys
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionOrigins
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedCoverElement
import top.xihale.bangumi.mini.shared.ui.component.scroll.ZenCollapsibleHeader
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyGridState
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyListState
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberZenChromeState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.theme.LocalReducedMotion
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import top.xihale.bangumi.mini.shared.ui.view.zen.ComposeZenActiveFilter
import top.xihale.bangumi.mini.shared.ui.view.zen.ComposeZenOption
import top.xihale.bangumi.mini.shared.ui.view.zen.ComposeZenTagOption
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenQuickDropdownPill
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenQuickSortDropdownPill
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterScrollChipRow
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterSection
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterSheet
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterTagSection
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterToggleRow
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterToolbar
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterViewModeSection
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenPersonalRatingRangeSection
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenScoreRangeSection
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSubjectDetailedItem
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSubjectDetailedSkeletonItem
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSubjectGridCard
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSubjectGridSkeletonCard
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSubjectMinimalItem
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSubjectMinimalSkeletonItem
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenYearRangeSection

private const val ZenGridColumns = 3
private const val MinimalSkeletonCount = 8
private const val GridSkeletonCount = 12
private const val DetailedSkeletonCount = 5

/**
 * 个人收藏页与他人收藏页共用的 Zen 风格收藏列表主容器。
 *
 * 集成本地快照瞬时加载、增量刷新、单行 [ZenFilterToolbar]、全维 [ZenFilterSheet]、
 * 极简/海报/详细三视图平滑切换、容器展开共享元素转场以及超大图库 Web 分页回退。
 *
 * @param state 当前收藏不可变状态。
 * @param username 目标收藏所属用户名。
 * @param onAction 分发 [ZenCollectionAction] 交互动作回调。
 * @param onNavScreen 跳转目标页面回调。
 * @param modifier 外部修饰符。
 * @param isMyCollection 是否为当前登录用户自身收藏（仅本人收藏展示可见性筛选）。
 */
@Composable
fun ZenCollectionContent(
    state: ComposeZenCollectionState,
    username: String,
    onAction: (ZenCollectionAction) -> Unit,
    onNavScreen: (Screen) -> Unit,
    modifier: Modifier = Modifier,
    isMyCollection: Boolean = false,
) {
    var showFilterSheet by remember { mutableStateOf(false) }
    var pendingMoveToDoingSubject by remember { mutableStateOf<ComposeSubject?>(null) }
    val headerChromeState = rememberZenChromeState(enabled = true)
    val onIncrementProgress: ((ComposeSubject) -> Unit)? = remember(isMyCollection, onAction) {
        if (isMyCollection) {
            { subject ->
                if (subject.interest.type == CollectionType.WISH ||
                    subject.interest.type == CollectionType.ASIDE ||
                    subject.interest.type == CollectionType.DROP
                ) {
                    pendingMoveToDoingSubject = subject
                } else {
                    onAction(ZenCollectionAction.OnIncrementProgress(subject = subject, moveToDoing = false))
                }
            }
        } else {
            null
        }
    }

    LaunchedEffect(username, state.subjectType, state.collectionType) {
        if (username.isNotBlank()) {
            onAction(ZenCollectionAction.EnsureLoaded(username))
        }
    }

    LaunchedEffect(state.isPartial, state.filteredItems.isEmpty()) {
        if (state.isPartial || state.filteredItems.isEmpty()) {
            headerChromeState.expand()
        }
    }

    val activeFilters = rememberActiveFilters(state)
    val sortMenuOptions = listOf(
        ComposeZenOption(CollectionSortField.UPDATED.toString(), stringResource(Res.string.global_sort_update)),
        ComposeZenOption(CollectionSortField.RATE.toString(), stringResource(Res.string.global_sort_rate)),
        ComposeZenOption(CollectionSortField.DATE.toString(), stringResource(Res.string.global_sort_date)),
        ComposeZenOption(CollectionSortField.TITLE.toString(), stringResource(Res.string.global_sort_title)),
        ComposeZenOption(CollectionSortField.RANK.toString(), stringResource(Res.string.global_sort_rank)),
        ComposeZenOption(CollectionSortField.SCORE.toString(), stringResource(Res.string.global_sort_rating)),
        ComposeZenOption(CollectionSortField.PROGRESS.toString(), stringResource(Res.string.global_progress)),
    ).toImmutableList()

    val resolvedResultCount = if (state.isPartial) state.totalCount else state.filteredItems.size
    val showResultCount = !(state.isLoading && state.rawSnapshotItems.isEmpty())
    val isSyncing = state.isRefreshing || (state.isLoading && state.rawSnapshotItems.isNotEmpty())

    Column(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(headerChromeState.nestedScrollConnection),
    ) {
        ZenCollapsibleHeader(
            state = headerChromeState,
            preserveStatusBarInset = false,
        ) {
            ZenFilterToolbar(
                viewMode = state.viewMode,
                onViewModeChange = { onAction(ZenCollectionAction.OnChangeViewMode(it)) },
                searchQuery = state.query.keyword,
                onSearchQueryChange = { onAction(ZenCollectionAction.OnChangeKeyword(it)) },
                activeFilterCount = state.query.activeFilterCount,
                onFilterClick = { showFilterSheet = true },
                sortLabel = "",
                activeFilters = activeFilters,
                onRemoveActiveFilter = { onAction(ZenCollectionAction.OnRemoveActiveFilter(it)) },
                onClearAllFilters = { onAction(ZenCollectionAction.OnClearAllFilters) },
                resultCount = null,
                contentPadding = PaddingValues(
                    start = ContentMargin,
                    end = ContentMargin,
                    top = 0.dp,
                    bottom = ContentMarginHalf,
                ),
            )
        }

        // 下滑时仅收起上方搜索/筛选工具栏，保留“状态 / 类型 / 排序”这一行常驻便于随时切换
        ZenCollectionScopeBar(
            collectionType = state.collectionType,
            subjectType = state.subjectType,
            sortField = state.query.sortField,
            sortDirection = state.query.sortDirection,
            sortOptions = sortMenuOptions,
            resultCount = resolvedResultCount,
            showCount = showResultCount,
            isSyncing = isSyncing,
            onSelectCollectionType = { onAction(ZenCollectionAction.OnChangeCollectionType(it)) },
            onSelectSubjectType = { onAction(ZenCollectionAction.OnChangeSubjectType(it)) },
            onSelectSortField = { onAction(ZenCollectionAction.OnChangeSortField(it)) },
            onToggleSortDirection = { onAction(ZenCollectionAction.OnToggleSortDirection) },
        )

        if (state.isPartial) {
            // 超过本地全量快照阈值时优雅回退至 Web 端分页列表
            val fallbackEmptySpec = remember {
                ZenEmptySpec(
                    icon = Res.drawable.ic_nav_browse,
                    titleRes = Res.string.empty_collection_title,
                    subtitleRes = Res.string.empty_collection_subtitle,
                    primaryAction = ZenEmptyAction.refresh(),
                )
            }
            SubjectPageRoute(
                param = state.toFallbackListParam(username),
                emptySpec = fallbackEmptySpec,
                onNavScreen = onNavScreen,
            )
        } else {
            PullToRefreshBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                isRefreshing = state.isRefreshing,
                enabled = LocalCollapsingPullRefresh.current,
                onRefresh = { onAction(ZenCollectionAction.OnRefresh(username, forceRefresh = true)) },
            ) {
                ZenCollectionBody(
                    state = state,
                    onNavSubject = { subject ->
                        SharedTransitionOrigins.selectSubject(
                            subject = subject,
                            coverUrl = if (state.viewMode == CollectionViewMode.MINIMAL) {
                                subject.images.displaySmallImage
                            } else {
                                subject.images.displayMediumImage
                            },
                        )
                        onNavScreen(Screen.SubjectDetail(subject.id))
                    },
                    onClearFilters = { onAction(ZenCollectionAction.OnClearAllFilters) },
                    onRetry = { onAction(ZenCollectionAction.OnRefresh(username, forceRefresh = true)) },
                    onIncrementProgress = onIncrementProgress,
                )
            }
        }
    }

    val confirmSubject = pendingMoveToDoingSubject
    if (confirmSubject != null) {
        val doingLabel = CollectionType.string(confirmSubject.type, CollectionType.DOING)
        AlertDialog(
            onDismissRequest = { pendingMoveToDoingSubject = null },
            title = {
                Text(text = stringResource(Res.string.collection_move_to_doing_title))
            },
            text = {
                Text(
                    text = stringResource(
                        Res.string.collection_move_to_doing_message,
                        confirmSubject.displayName,
                        doingLabel,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingMoveToDoingSubject = null
                        onAction(
                            ZenCollectionAction.OnIncrementProgress(
                                subject = confirmSubject,
                                moveToDoing = true,
                            )
                        )
                    },
                ) {
                    Text(text = stringResource(Res.string.global_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingMoveToDoingSubject = null }) {
                    Text(text = stringResource(Res.string.global_cancel))
                }
            },
        )
    }

    if (showFilterSheet) {
        ZenCollectionFilterSheet(
            state = state,
            isMyCollection = isMyCollection,
            onAction = onAction,
            onDismiss = { showFilterSheet = false },
        )
    }
}

/**
 * 外置呼吸感描边下拉范围栏，无分割线排布状态、类型与带升降序快捷切换的排序选择器。
 * 状态与类型按钮仅展示当前选中值且不显示向下箭头，排序按钮右侧箭头点击即刻翻转升降序。
 *
 * @param collectionType 当前收藏状态。
 * @param subjectType 当前条目类型。
 * @param sortField 当前排序字段。
 * @param sortDirection 当前排序方向，取值见 [SortDirection]。
 * @param sortOptions 可选排序项列表。
 * @param resultCount 当前展示或总结果数。
 * @param showCount 是否展示结果总数。
 * @param isSyncing 是否正在后台同步。
 * @param onSelectCollectionType 切换收藏状态回调。
 * @param onSelectSubjectType 切换条目类型回调。
 * @param onSelectSortField 切换排序字段回调。
 * @param onToggleSortDirection 快捷切换排序升降序回调。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ZenCollectionScopeBar(
    @CollectionType collectionType: Int,
    @SubjectType subjectType: Int,
    @CollectionSortField sortField: String,
    @SortDirection sortDirection: Int,
    sortOptions: ImmutableList<ComposeZenOption<String>>,
    resultCount: Int,
    showCount: Boolean,
    isSyncing: Boolean,
    onSelectCollectionType: (Int) -> Unit,
    onSelectSubjectType: (Int) -> Unit,
    onSelectSortField: (String) -> Unit,
    onToggleSortDirection: () -> Unit,
) {
    val statusOptions = listOf(
        ComposeZenOption(CollectionType.UNKNOWN, stringResource(Res.string.global_all)),
        ComposeZenOption(CollectionType.WISH, CollectionType.string(subjectType, CollectionType.WISH)),
        ComposeZenOption(CollectionType.DOING, CollectionType.string(subjectType, CollectionType.DOING)),
        ComposeZenOption(CollectionType.DONE, CollectionType.string(subjectType, CollectionType.DONE)),
        ComposeZenOption(CollectionType.ASIDE, CollectionType.string(subjectType, CollectionType.ASIDE)),
        ComposeZenOption(CollectionType.DROP, CollectionType.string(subjectType, CollectionType.DROP)),
    ).toImmutableList()

    val typeOptions = listOf(
        ComposeZenOption(SubjectType.UNKNOWN, stringResource(Res.string.global_all)),
        ComposeZenOption(SubjectType.ANIME, stringResource(Res.string.global_anime)),
        ComposeZenOption(SubjectType.BOOK, stringResource(Res.string.global_book)),
        ComposeZenOption(SubjectType.MUSIC, stringResource(Res.string.global_music)),
        ComposeZenOption(SubjectType.GAME, stringResource(Res.string.global_game)),
        ComposeZenOption(SubjectType.REAL, stringResource(Res.string.global_real)),
    ).toImmutableList()

    val scrollState = rememberScrollState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = ContentMargin,
                end = ContentMargin,
                top = 0.dp,
                bottom = ContentMarginHalf + 4.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clipToBounds()
                .horizontalScroll(scrollState),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            ZenQuickDropdownPill(
                options = statusOptions,
                selected = collectionType,
                onSelect = onSelectCollectionType,
                showChevron = false,
            )

            ZenQuickDropdownPill(
                options = typeOptions,
                selected = subjectType,
                onSelect = onSelectSubjectType,
                showChevron = false,
            )

            ZenQuickSortDropdownPill(
                options = sortOptions,
                selected = sortField,
                ascending = sortDirection == SortDirection.ASC,
                onSelect = onSelectSortField,
                onToggleDirection = onToggleSortDirection,
                alignEnd = true,
            )
        }

        if (showCount || isSyncing) {
            val fastEffectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
            val countAlpha by animateFloatAsState(
                targetValue = if (isSyncing) 0f else 1f,
                animationSpec = fastEffectsSpec,
                label = "zenScopeResultCountAlpha",
            )
            // 将同步指示器叠加在计数槽位上，确保切换 syncing 状态时零水平抖动且计数永不被裁切
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 12.dp)
                    .clipToBounds()
                    .padding(start = ContentMarginHalf / 2),
                contentAlignment = Alignment.CenterEnd,
            ) {
                if (showCount) {
                    Text(
                        modifier = Modifier.graphicsLayer { alpha = countAlpha },
                        text = stringResource(Res.string.zen_result_count, resultCount),
                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = isSyncing,
                    enter = fadeIn(animationSpec = fastEffectsSpec),
                    exit = fadeOut(animationSpec = fastEffectsSpec),
                    label = "zenScopeSyncIndicator",
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(12.dp),
                        strokeWidth = 1.5.dp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

/**
 * 收藏内容主体区的离散状态分桶，用于驱动 `Crossfade` 并在同桶数据更新时保留滚动状态。
 */
internal enum class ZenCollectionBodyState {
    LOADING,
    ERROR,
    EMPTY,
    CONTENT,
}

/**
 * 将收藏状态映射为离散主体状态分桶。
 *
 * @param state 当前收藏状态。
 */
internal fun resolveZenCollectionBodyState(state: ComposeZenCollectionState): ZenCollectionBodyState = when {
    state.isLoading && state.rawSnapshotItems.isEmpty() -> ZenCollectionBodyState.LOADING
    state.uiError != null && state.rawSnapshotItems.isEmpty() -> ZenCollectionBodyState.ERROR
    state.filteredItems.isEmpty() -> ZenCollectionBodyState.EMPTY
    else -> ZenCollectionBodyState.CONTENT
}

/**
 * 解析收藏列表项的重排位移动画规格；减弱动态效果开启时返回 `null` 以关闭位移动画。
 *
 * @param reducedMotion 当前是否启用减弱动态效果。
 * @param defaultSpatialSpec 当前主题提供的默认空间动画规格。
 */
internal fun resolveZenCollectionItemPlacementSpec(
    reducedMotion: Boolean,
    defaultSpatialSpec: FiniteAnimationSpec<IntOffset>,
): FiniteAnimationSpec<IntOffset>? = if (reducedMotion) null else defaultSpatialSpec

/**
 * 收藏内容主体区，根据加载/错误/空态与视图模式切换渲染对应组件。
 *
 * @param state 当前收藏状态。
 * @param onNavSubject 点击条目跳转详情回调。
 * @param onClearFilters 点击清空筛选条件回调。
 * @param onRetry 点击重试刷新回调。
 * @param onIncrementProgress 本人收藏卡片上的行内 `+1` 进度回调；非本人收藏为 `null`。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ZenCollectionBody(
    state: ComposeZenCollectionState,
    onNavSubject: (ComposeSubject) -> Unit,
    onClearFilters: () -> Unit,
    onRetry: () -> Unit,
    onIncrementProgress: ((ComposeSubject) -> Unit)? = null,
) {
    val bodyState = resolveZenCollectionBodyState(state)
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val currentErrorMessage = state.uiError?.asString()
    var lastErrorMessage by remember { mutableStateOf("") }
    if (currentErrorMessage != null) {
        lastErrorMessage = currentErrorMessage
    }

    Crossfade(
        targetState = bodyState,
        animationSpec = effectsSpec,
        label = "zenCollectionBodyState",
    ) { targetBodyState ->
        when (targetBodyState) {
            ZenCollectionBodyState.LOADING -> {
                ZenCollectionSkeleton(viewMode = state.viewMode)
            }

            ZenCollectionBodyState.ERROR -> {
                ZenCollectionErrorState(
                    message = currentErrorMessage ?: lastErrorMessage,
                    onRetry = onRetry,
                )
            }

            ZenCollectionBodyState.EMPTY -> {
                ZenCollectionEmptyState(
                    filtered = state.query.hasActiveFilters,
                    onClearFilters = onClearFilters,
                    onRefresh = onRetry,
                )
            }

            ZenCollectionBodyState.CONTENT -> {
                AnimatedContent(
                    targetState = state.viewMode,
                    transitionSpec = {
                        fadeIn(animationSpec = effectsSpec) togetherWith fadeOut(animationSpec = effectsSpec)
                    },
                    label = "zenCollectionViewMode",
                ) { mode ->
                    when (mode) {
                        CollectionViewMode.GRID -> ZenCollectionGrid(
                            items = state.filteredItems,
                            state = state,
                            onNavSubject = onNavSubject,
                            onIncrementProgress = onIncrementProgress,
                        )

                        CollectionViewMode.DETAILED -> ZenCollectionDetailedList(
                            items = state.filteredItems,
                            state = state,
                            onNavSubject = onNavSubject,
                            onIncrementProgress = onIncrementProgress,
                        )

                        else -> ZenCollectionMinimalList(
                            items = state.filteredItems,
                            state = state,
                            onNavSubject = onNavSubject,
                            onIncrementProgress = onIncrementProgress,
                        )
                    }
                }
            }
        }
    }
}

/**
 * 极简无边框收藏列表，挂载容器展开共享元素键以衔接详情页。
 *
 * @param items 当前待展示条目列表。
 * @param state 当前收藏状态。
 * @param onNavSubject 点击条目回调。
 * @param onIncrementProgress 可选的行内 `+1` 进度回调。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ZenCollectionMinimalList(
    items: List<ComposeSubject>,
    state: ComposeZenCollectionState,
    onNavSubject: (ComposeSubject) -> Unit,
    onIncrementProgress: ((ComposeSubject) -> Unit)? = null,
) {
    val listState = rememberScrollUpLazyListState()
    val displayOptions = state.displayOptions
    val itemFadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val itemPlacementSpec = resolveZenCollectionItemPlacementSpec(
        reducedMotion = LocalReducedMotion.current,
        defaultSpatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(bottom = zenContentBottomPadding()),
    ) {
        itemsIndexed(
            items = items,
            key = { index, item -> if (item.id > 0L) item.id else "empty-$index" },
            contentType = { _, _ -> CollectionViewMode.MINIMAL },
        ) { _, subject ->
            ZenSubjectMinimalItem(
                subject = subject,
                displayOptions = displayOptions,
                modifier = Modifier.animateItem(
                    fadeInSpec = itemFadeSpec,
                    placementSpec = itemPlacementSpec,
                    fadeOutSpec = itemFadeSpec,
                ),
                coverModifier = Modifier.sharedCoverElement(
                    key = SharedTransitionKeys.subjectCover(subject.id),
                    shape = MaterialTheme.shapes.small,
                ),
                onClick = { onNavSubject(subject) },
                onIncrementProgress = onIncrementProgress?.let { callback -> { callback(subject) } },
            )
        }
    }
}

/**
 * 三列海报墙网格视图，挂载容器展开共享元素键以衔接详情页。
 *
 * @param items 当前待展示条目列表。
 * @param state 当前收藏状态。
 * @param onNavSubject 点击条目回调。
 * @param onIncrementProgress 可选的行内 `+1` 进度回调。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ZenCollectionGrid(
    items: List<ComposeSubject>,
    state: ComposeZenCollectionState,
    onNavSubject: (ComposeSubject) -> Unit,
    onIncrementProgress: ((ComposeSubject) -> Unit)? = null,
) {
    val gridState = rememberScrollUpLazyGridState()
    val displayOptions = state.displayOptions
    val cardShape = MaterialTheme.shapes.small
    val itemFadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val itemPlacementSpec = resolveZenCollectionItemPlacementSpec(
        reducedMotion = LocalReducedMotion.current,
        defaultSpatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
    )

    LazyVerticalGrid(
        modifier = Modifier.fillMaxSize(),
        state = gridState,
        columns = GridCells.Fixed(ZenGridColumns),
        contentPadding = PaddingValues(
            start = ContentMargin,
            end = ContentMargin,
            top = ContentMarginHalf,
            bottom = zenContentBottomPadding(),
        ),
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        verticalArrangement = Arrangement.spacedBy(ContentMargin),
    ) {
        itemsIndexed(
            items = items,
            key = { index, item -> if (item.id > 0L) item.id else "empty-$index" },
            contentType = { _, _ -> CollectionViewMode.GRID },
        ) { _, subject ->
            ZenSubjectGridCard(
                subject = subject,
                displayOptions = displayOptions,
                modifier = Modifier.animateItem(
                    fadeInSpec = itemFadeSpec,
                    placementSpec = itemPlacementSpec,
                    fadeOutSpec = itemFadeSpec,
                ),
                coverModifier = Modifier.sharedCoverElement(
                    key = SharedTransitionKeys.subjectCover(subject.id),
                    shape = cardShape,
                ),
                onClick = { onNavSubject(subject) },
                onIncrementProgress = onIncrementProgress?.let { callback -> { callback(subject) } },
            )
        }
    }
}

/**
 * 详细无边框色调卡片列表，挂载容器展开共享元素键以衔接详情页。
 *
 * @param items 当前待展示条目列表。
 * @param state 当前收藏状态。
 * @param onNavSubject 点击条目回调。
 * @param onIncrementProgress 可选的行内 `+1` 进度回调。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ZenCollectionDetailedList(
    items: List<ComposeSubject>,
    state: ComposeZenCollectionState,
    onNavSubject: (ComposeSubject) -> Unit,
    onIncrementProgress: ((ComposeSubject) -> Unit)? = null,
) {
    val listState = rememberScrollUpLazyListState()
    val displayOptions = state.displayOptions
    val cardShape = MaterialTheme.shapes.medium
    val itemFadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val itemPlacementSpec = resolveZenCollectionItemPlacementSpec(
        reducedMotion = LocalReducedMotion.current,
        defaultSpatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(
            start = ContentMargin,
            end = ContentMargin,
            top = ContentMarginHalf,
            bottom = zenContentBottomPadding(),
        ),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        itemsIndexed(
            items = items,
            key = { index, item -> if (item.id > 0L) item.id else "empty-$index" },
            contentType = { _, _ -> CollectionViewMode.DETAILED },
        ) { _, subject ->
            ZenSubjectDetailedItem(
                subject = subject,
                displayOptions = displayOptions,
                modifier = Modifier.animateItem(
                    fadeInSpec = itemFadeSpec,
                    placementSpec = itemPlacementSpec,
                    fadeOutSpec = itemFadeSpec,
                ),
                coverModifier = Modifier.sharedCoverElement(
                    key = SharedTransitionKeys.subjectCover(subject.id),
                    shape = cardShape,
                ),
                onClick = { onNavSubject(subject) },
                onIncrementProgress = onIncrementProgress?.let { callback -> { callback(subject) } },
            )
        }
    }
}

/**
 * 匹配当前视图模式的静态骨架占位区。
 *
 * @param viewMode 当前视图模式，取值见 [CollectionViewMode]。
 */
@Composable
private fun ZenCollectionSkeleton(
    @CollectionViewMode viewMode: Int,
) {
    when (viewMode) {
        CollectionViewMode.GRID -> {
            LazyVerticalGrid(
                modifier = Modifier.fillMaxSize(),
                columns = GridCells.Fixed(ZenGridColumns),
                userScrollEnabled = false,
                contentPadding = PaddingValues(
                    start = ContentMargin,
                    end = ContentMargin,
                    top = ContentMarginHalf,
                    bottom = ContentMargin,
                ),
                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                verticalArrangement = Arrangement.spacedBy(ContentMargin),
            ) {
                items(count = GridSkeletonCount, key = { "grid-skeleton-$it" }) {
                    ZenSubjectGridSkeletonCard()
                }
            }
        }

        CollectionViewMode.DETAILED -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                userScrollEnabled = false,
                contentPadding = PaddingValues(
                    start = ContentMargin,
                    end = ContentMargin,
                    top = ContentMarginHalf,
                    bottom = ContentMargin,
                ),
                verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            ) {
                items(count = DetailedSkeletonCount, key = { "detailed-skeleton-$it" }) {
                    ZenSubjectDetailedSkeletonItem()
                }
            }
        }

        else -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                userScrollEnabled = false,
                contentPadding = PaddingValues(bottom = ContentMargin),
            ) {
                items(count = MinimalSkeletonCount, key = { "minimal-skeleton-$it" }) {
                    ZenSubjectMinimalSkeletonItem()
                }
            }
        }
    }
}

/**
 * Zen 风格空状态（区分筛选无匹配与集合本身为空）。
 *
 * @param filtered 是否因筛选条件导致结果为空。
 * @param onClearFilters 一键清除筛选回调。
 * @param onRefresh 刷新回调。
 */
@Composable
private fun ZenCollectionEmptyState(
    filtered: Boolean,
    onClearFilters: () -> Unit,
    onRefresh: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = zenContentBottomPadding()),
        contentAlignment = Alignment.Center,
    ) {
        ZenEmptyState(
            title = stringResource(
                if (filtered) Res.string.zen_empty_filtered_title else Res.string.global_empty_tip
            ),
            subtitle = if (filtered) stringResource(Res.string.zen_empty_filtered_desc) else null,
            actionText = stringResource(
                if (filtered) Res.string.zen_filter_clear_all else Res.string.global_refresh
            ),
            onAction = if (filtered) onClearFilters else onRefresh,
        )
    }
}

/**
 * 首次加载失败且无本地缓存时的重试提示状态。
 *
 * @param message 错误说明文案。
 * @param onRetry 点击重试回调。
 */
@Composable
private fun ZenCollectionErrorState(
    message: String,
    onRetry: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = zenContentBottomPadding()),
        contentAlignment = Alignment.Center,
    ) {
        ZenErrorState(
            message = message,
            onRetry = onRetry,
        )
    }
}

/**
 * 收藏多维筛选与排序底部面板，所有选项均直接作用于本地快照实时生效。
 *
 * @param state 当前收藏状态。
 * @param isMyCollection 是否为当前登录用户自身收藏（控制是否展示可见性筛选）。
 * @param onAction 分发 [ZenCollectionAction] 回调。
 * @param onDismiss 关闭面板回调。
 */
@Composable
private fun ZenCollectionFilterSheet(
    state: ComposeZenCollectionState,
    isMyCollection: Boolean = false,
    onAction: (ZenCollectionAction) -> Unit,
    onDismiss: () -> Unit,
) {
    // 面板内维护本地草稿，仅在点击“应用”后统一触发过滤与偏好持久化
    var draftQuery by remember(state.loadedKey) { mutableStateOf(state.query) }
    var draftViewMode by remember(state.loadedKey) { mutableStateOf(state.viewMode) }
    var draftShowRank by remember(state.loadedKey) { mutableStateOf(state.showRank) }
    var draftShowComment by remember(state.loadedKey) { mutableStateOf(state.showComment) }
    var draftShowTags by remember(state.loadedKey) { mutableStateOf(state.showTags) }

    val yearAllLabel = stringResource(Res.string.zen_filter_year_all)
    val yearOptions = remember(state.facets.years, yearAllLabel) {
        buildList<ComposeZenOption<Int?>> {
            add(ComposeZenOption(null, yearAllLabel))
            state.facets.years.forEach { year ->
                add(ComposeZenOption(year, year.toString()))
            }
        }.toImmutableList()
    }

    val tagOptions = remember(state.facets.tags) {
        state.facets.tags.map { ComposeZenTagOption(name = it.name, count = it.count) }.toImmutableList()
    }
    val selectedTagSet = remember(draftQuery.selectedTags) { draftQuery.selectedTags.toSet() }

    val visibilityAllLabel = stringResource(Res.string.global_all)
    val visibilityPublicLabel = stringResource(Res.string.zen_filter_visibility_public)
    val visibilityPrivateLabel = stringResource(Res.string.zen_filter_visibility_private)
    val visibilityOptions = remember(visibilityAllLabel, visibilityPublicLabel, visibilityPrivateLabel) {
        persistentListOf(
            ComposeZenOption<Boolean?>(null, visibilityAllLabel),
            ComposeZenOption<Boolean?>(false, visibilityPublicLabel),
            ComposeZenOption<Boolean?>(true, visibilityPrivateLabel),
        )
    }
    val selectedVisibility: Boolean? = draftQuery.isPrivate ?: if (!draftQuery.includePrivate) false else null

    ZenFilterSheet(
        onDismissRequest = onDismiss,
        activeCount = draftQuery.activeFilterCount,
        onReset = {
            val defaultDisplay = ComposeCollectionDisplayPreferences()
            draftQuery = draftQuery.copy(
                selectedTags = persistentListOf(),
                selectedMetaTags = persistentListOf(),
                minRating = null,
                maxRating = null,
                unratedOnly = false,
                minGlobalScore = null,
                maxGlobalScore = null,
                hasComment = null,
                year = null,
                yearStart = null,
                yearEnd = null,
                decade = null,
                isPrivate = null,
                includePrivate = true,
            )
            draftViewMode = defaultDisplay.viewMode
            draftShowRank = defaultDisplay.showRank
            draftShowComment = defaultDisplay.showComment
            draftShowTags = defaultDisplay.showTags
        },
        onApply = {
            onAction(
                ZenCollectionAction.OnApplySheetFilters(
                    query = draftQuery,
                    viewMode = draftViewMode,
                    showRank = draftShowRank,
                    showComment = draftShowComment,
                    showTags = draftShowTags,
                )
            )
            onDismiss()
        },
    ) {
        ZenPersonalRatingRangeSection(
            minRating = draftQuery.minRating,
            maxRating = draftQuery.maxRating,
            unratedOnly = draftQuery.unratedOnly,
            hasCommentOnly = draftQuery.hasComment == true,
            onRangeChange = { min, max ->
                draftQuery = draftQuery.copy(
                    minRating = min?.takeIf { it > 0 },
                    maxRating = max?.takeIf { it > 0 },
                    unratedOnly = false,
                )
            },
            onToggleUnratedOnly = {
                val nextUnrated = !draftQuery.unratedOnly
                draftQuery = draftQuery.copy(
                    unratedOnly = nextUnrated,
                    minRating = if (nextUnrated) null else draftQuery.minRating,
                    maxRating = if (nextUnrated) null else draftQuery.maxRating,
                )
            },
            onToggleHasCommentOnly = {
                draftQuery = draftQuery.copy(
                    hasComment = if (draftQuery.hasComment == true) null else true,
                )
            },
        )

        ZenScoreRangeSection(
            title = stringResource(Res.string.zen_filter_global_score),
            startScore = draftQuery.minGlobalScore?.toFloat() ?: SubjectFilterRange.MIN_RATING,
            endScore = draftQuery.maxGlobalScore?.toFloat() ?: SubjectFilterRange.MAX_RATING,
            commitOnFinish = true,
            onRangeChange = { start, end ->
                val minVal = start.takeIf { it > SubjectFilterRange.MIN_RATING + 0.01f }?.toDouble()
                val maxVal = end.takeIf { it < SubjectFilterRange.MAX_RATING - 0.01f }?.toDouble()
                draftQuery = draftQuery.copy(
                    minGlobalScore = minVal,
                    maxGlobalScore = maxVal,
                )
            },
        )

        if (state.facets.years.isNotEmpty()) {
            val minYear = state.facets.years.minOrNull() ?: 0
            val maxYear = state.facets.years.maxOrNull() ?: 0
            if (minYear > 0 && maxYear > minYear) {
                val activeStart = draftQuery.yearStart ?: draftQuery.year ?: minYear
                val activeEnd = draftQuery.yearEnd ?: draftQuery.year ?: maxYear
                ZenYearRangeSection(
                    startYear = activeStart,
                    endYear = activeEnd,
                    minYear = minYear,
                    maxYear = maxYear,
                    currentYear = currentYear(),
                    commitOnFinish = true,
                    onRangeChange = { start, end ->
                        draftQuery = if (start <= minYear && end >= maxYear) {
                            draftQuery.copy(year = null, yearStart = null, yearEnd = null)
                        } else {
                            draftQuery.copy(year = null, yearStart = start, yearEnd = end)
                        }
                    },
                )
            } else {
                ZenFilterSection(title = stringResource(Res.string.zen_filter_year)) {
                    ZenFilterScrollChipRow(
                        options = yearOptions,
                        selected = draftQuery.year,
                        onSelect = { year ->
                            draftQuery = draftQuery.copy(year = year, yearStart = null, yearEnd = null)
                        },
                    )
                }
            }
        }

        if (tagOptions.isNotEmpty()) {
            ZenFilterTagSection(
                tags = tagOptions,
                selectedTags = selectedTagSet,
                onToggleTag = { tag ->
                    val current = draftQuery.selectedTags
                    val nextTags = if (tag in current) {
                        current.filterNot { it == tag }.toImmutableList()
                    } else {
                        (current + tag).toImmutableList()
                    }
                    draftQuery = draftQuery.copy(selectedTags = nextTags)
                },
            )
        }

        if (isMyCollection) {
            ZenFilterSection(title = stringResource(Res.string.zen_filter_visibility)) {
                ZenFilterScrollChipRow(
                    options = visibilityOptions,
                    selected = selectedVisibility,
                    onSelect = { visibility ->
                        draftQuery = draftQuery.copy(
                            isPrivate = visibility,
                            includePrivate = true,
                        )
                    },
                )
            }
        }

        ZenFilterViewModeSection(
            viewMode = draftViewMode,
            onViewModeChange = { draftViewMode = it },
        )

        ZenFilterSection(title = stringResource(Res.string.zen_filter_display)) {
            Column(verticalArrangement = Arrangement.spacedBy(ContentMarginHalf)) {
                ZenFilterToggleRow(
                    label = stringResource(Res.string.zen_filter_show_rank),
                    checked = draftShowRank,
                    onCheckedChange = { draftShowRank = it },
                )
                ZenFilterToggleRow(
                    label = stringResource(Res.string.zen_filter_show_comment),
                    checked = draftShowComment,
                    onCheckedChange = { draftShowComment = it },
                )
                ZenFilterToggleRow(
                    label = stringResource(Res.string.zen_filter_show_tags),
                    checked = draftShowTags,
                    onCheckedChange = { draftShowTags = it },
                )
            }
        }
    }
}

@Composable
private fun rememberActiveFilters(
    state: ComposeZenCollectionState,
) = run {
    val q = state.query
    val unratedLabel = stringResource(Res.string.zen_unrated)
    val hasCommentLabel = stringResource(Res.string.zen_has_comment)
    val globalScorePrefix = stringResource(Res.string.zen_filter_global_score)
    val visibilityPublicLabel = stringResource(Res.string.zen_filter_visibility_public)
    val visibilityPrivateLabel = stringResource(Res.string.zen_filter_visibility_private)
    val visibilityLabel = when {
        q.isPrivate == true -> visibilityPrivateLabel
        q.isPrivate == false || !q.includePrivate -> visibilityPublicLabel
        else -> null
    }
    val ratingLabel = when {
        q.unratedOnly -> unratedLabel
        q.minRating != null && q.maxRating != null && q.minRating == q.maxRating ->
            stringResource(Res.string.zen_filter_range_personal_single, q.minRating!!)
        q.minRating != null && q.maxRating != null ->
            stringResource(Res.string.zen_filter_range_personal_pair, q.minRating!!, q.maxRating!!)
        q.minRating != null ->
            stringResource(Res.string.zen_filter_rating_gte, q.minRating!!)
        q.maxRating != null ->
            stringResource(Res.string.zen_filter_range_personal_pair, 1, q.maxRating!!)
        else -> null
    }
    val globalScoreLabel = when {
        q.minGlobalScore != null && q.maxGlobalScore != null ->
            "$globalScorePrefix ${stringResource(
                Res.string.zen_filter_range_score_pair,
                SubjectFilterRange.formatScore(q.minGlobalScore!!.toFloat()),
                SubjectFilterRange.formatScore(q.maxGlobalScore!!.toFloat()),
            )}"
        q.minGlobalScore != null ->
            "$globalScorePrefix ${stringResource(
                Res.string.zen_filter_range_score_min,
                SubjectFilterRange.formatScore(q.minGlobalScore!!.toFloat()),
            )}"
        q.maxGlobalScore != null ->
            "$globalScorePrefix ${stringResource(
                Res.string.zen_filter_range_score_max,
                SubjectFilterRange.formatScore(q.maxGlobalScore!!.toFloat()),
            )}"
        else -> null
    }
    val yearLabel = when {
        q.year != null -> stringResource(Res.string.zen_filter_range_year_single, q.year!!)
        q.yearStart != null && q.yearEnd != null && q.yearStart == q.yearEnd ->
            stringResource(Res.string.zen_filter_range_year_single, q.yearStart!!)
        q.yearStart != null && q.yearEnd != null ->
            stringResource(Res.string.zen_filter_range_year_pair, q.yearStart!!, q.yearEnd!!)
        q.yearStart != null -> "${q.yearStart}+"
        q.yearEnd != null -> "≤${q.yearEnd}"
        else -> null
    }
    remember(
        q.keyword,
        ratingLabel,
        globalScoreLabel,
        q.hasComment,
        yearLabel,
        visibilityLabel,
        q.selectedTags,
        hasCommentLabel,
    ) {
        buildList {
            if (q.keyword.isNotBlank()) {
                add(ComposeZenActiveFilter(ZenCollectionFilterKeys.KEYWORD, q.keyword.trim()))
            }
            if (ratingLabel != null) {
                add(ComposeZenActiveFilter(ZenCollectionFilterKeys.RATING, ratingLabel))
            }
            if (globalScoreLabel != null) {
                add(ComposeZenActiveFilter(ZenCollectionFilterKeys.GLOBAL_SCORE, globalScoreLabel))
            }
            if (q.hasComment == true) {
                add(ComposeZenActiveFilter(ZenCollectionFilterKeys.HAS_COMMENT, hasCommentLabel))
            }
            if (yearLabel != null) {
                add(ComposeZenActiveFilter(ZenCollectionFilterKeys.YEAR, yearLabel))
            }
            if (visibilityLabel != null) {
                add(ComposeZenActiveFilter(ZenCollectionFilterKeys.VISIBILITY, visibilityLabel))
            }
            q.selectedTags.forEach { tag ->
                add(ComposeZenActiveFilter("${ZenCollectionFilterKeys.TAG_PREFIX}$tag", "#$tag"))
            }
        }.toImmutableList()
    }
}
