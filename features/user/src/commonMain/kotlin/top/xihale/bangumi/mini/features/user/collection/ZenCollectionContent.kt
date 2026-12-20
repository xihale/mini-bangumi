package top.xihale.bangumi.mini.features.user.collection

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.stringResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_all
import top.xihale.bangumi.mini.core_resource.resources.global_anime
import top.xihale.bangumi.mini.core_resource.resources.global_book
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
import top.xihale.bangumi.mini.core_resource.resources.zen_empty_filtered_desc
import top.xihale.bangumi.mini.core_resource.resources.zen_empty_filtered_title
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_clear_all
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_display
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_rating_gte
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_show_comment
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_show_rank
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_show_tags
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_sort
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_status
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_type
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
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.ui.component.layout.LocalCollapsingPullRefresh
import top.xihale.bangumi.mini.shared.ui.component.layout.refresh.PullToRefreshBox
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionKeys
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionOrigins
import top.xihale.bangumi.mini.shared.ui.component.navigation.SubjectPreviewSeed
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedContainerBounds
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedCoverElement
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyGridState
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyListState
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.view.zen.ComposeZenActiveFilter
import top.xihale.bangumi.mini.shared.ui.view.zen.ComposeZenOption
import top.xihale.bangumi.mini.shared.ui.view.zen.ComposeZenTagOption
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterChipGroup
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterCollapsibleSection
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterRatingSection
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterScrollChipRow
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterSection
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterSheet
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterSortDirectionSection
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterTagSection
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterToggleRow
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterToolbar
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterViewModeSection
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSubjectDetailedItem
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSubjectDetailedSkeletonItem
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSubjectGridCard
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSubjectGridSkeletonCard
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSubjectMinimalItem
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSubjectMinimalSkeletonItem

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
 */
@Composable
fun ZenCollectionContent(
    state: ComposeZenCollectionState,
    username: String,
    onAction: (ZenCollectionAction) -> Unit,
    onNavScreen: (Screen) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showFilterSheet by remember { mutableStateOf(false) }

    LaunchedEffect(username, state.subjectType, state.collectionType) {
        if (username.isNotBlank()) {
            onAction(ZenCollectionAction.EnsureLoaded(username))
        }
    }

    val sortLabel = resolveSortLabel(state.query.sortField)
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

    Column(modifier = modifier.fillMaxSize()) {
        ZenFilterToolbar(
            viewMode = state.viewMode,
            onViewModeChange = { onAction(ZenCollectionAction.OnChangeViewMode(it)) },
            searchQuery = state.query.keyword,
            onSearchQueryChange = { onAction(ZenCollectionAction.OnChangeKeyword(it)) },
            activeFilterCount = state.query.activeFilterCount,
            onFilterClick = { showFilterSheet = true },
            sortLabel = sortLabel,
            sortAscending = state.query.sortDirection == SortDirection.ASC,
            onSortClick = { showFilterSheet = true },
            onToggleSortDirection = { onAction(ZenCollectionAction.OnToggleSortDirection) },
            sortMenuOptions = sortMenuOptions,
            selectedSortKey = state.query.sortField,
            onSelectSortOption = { field ->
                onAction(ZenCollectionAction.OnChangeSortField(field))
            },
            activeFilters = activeFilters,
            onRemoveActiveFilter = { onAction(ZenCollectionAction.OnRemoveActiveFilter(it)) },
            onClearAllFilters = { onAction(ZenCollectionAction.OnClearAllFilters) },
            resultCount = if (state.isPartial) state.totalCount else state.filteredItems.size,
        )

        ZenCollectionScopeBar(
            subjectType = state.subjectType,
            collectionType = state.collectionType,
            resultCount = if (state.isPartial) state.totalCount else state.filteredItems.size,
            showCount = activeFilters.isEmpty() && !(state.isLoading && state.rawSnapshotItems.isEmpty()),
            isSyncing = state.isRefreshing || (state.isLoading && state.rawSnapshotItems.isNotEmpty()),
            onClick = { showFilterSheet = true },
        )

        if (state.isPartial) {
            // 超过本地全量快照阈值时优雅回退至 Web 端分页列表
            SubjectPageRoute(
                param = state.toFallbackListParam(username),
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
                            subjectId = subject.id,
                            seed = SubjectPreviewSeed(
                                id = subject.id,
                                title = subject.displayName,
                                coverUrl = subject.images.displayMediumImage,
                                score = subject.rating.score.toFloat(),
                                rank = subject.rating.rank,
                            ),
                        )
                        onNavScreen(Screen.SubjectDetail(subject.id))
                    },
                    onClearFilters = { onAction(ZenCollectionAction.OnClearAllFilters) },
                    onRetry = { onAction(ZenCollectionAction.OnRefresh(username, forceRefresh = true)) },
                )
            }
        }
    }

    if (showFilterSheet) {
        ZenCollectionFilterSheet(
            state = state,
            onAction = onAction,
            onDismiss = { showFilterSheet = false },
        )
    }
}

/**
 * 静默上下文栏，展示当前集合范围（如“动画 · 看过”）与筛选后的结果数量。
 *
 * @param subjectType 当前条目类型。
 * @param collectionType 当前收藏状态。
 * @param resultCount 当前展示或总结果数。
 * @param showCount 是否在右侧显示结果数（活跃筛选胶囊条展示时已内含计数，避免重复）。
 * @param isSyncing 是否正在后台同步。
 * @param onClick 点击整行打开筛选面板回调。
 */
@Composable
private fun ZenCollectionScopeBar(
    @SubjectType subjectType: Int,
    @CollectionType collectionType: Int,
    resultCount: Int,
    showCount: Boolean,
    isSyncing: Boolean,
    onClick: () -> Unit,
) {
    val typeLabel = resolveSubjectTypeLabel(subjectType)
    val statusLabel = CollectionType.string(subjectType, collectionType)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = ContentMargin)
            .padding(bottom = ContentMarginHalf),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        Text(
            text = "$typeLabel · $statusLabel",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (isSyncing) {
            CircularProgressIndicator(
                modifier = Modifier.size(12.dp),
                strokeWidth = 1.5.dp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        if (showCount) {
            Text(
                text = stringResource(Res.string.zen_result_count, resultCount),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * 收藏内容主体区，根据加载/错误/空态与视图模式切换渲染对应组件。
 *
 * @param state 当前收藏状态。
 * @param onNavSubject 点击条目跳转详情回调。
 * @param onClearFilters 点击清空筛选条件回调。
 * @param onRetry 点击重试刷新回调。
 */
@Composable
private fun ZenCollectionBody(
    state: ComposeZenCollectionState,
    onNavSubject: (ComposeSubject) -> Unit,
    onClearFilters: () -> Unit,
    onRetry: () -> Unit,
) {
    when {
        state.isLoading && state.rawSnapshotItems.isEmpty() -> {
            ZenCollectionSkeleton(viewMode = state.viewMode)
        }

        state.errorMessage != null && state.rawSnapshotItems.isEmpty() -> {
            ZenCollectionErrorState(
                message = state.errorMessage,
                onRetry = onRetry,
            )
        }

        state.filteredItems.isEmpty() -> {
            ZenCollectionEmptyState(
                filtered = state.query.hasActiveFilters,
                onClearFilters = onClearFilters,
                onRefresh = onRetry,
            )
        }

        else -> {
            AnimatedContent(
                targetState = state.viewMode,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "zenCollectionViewMode",
            ) { mode ->
                when (mode) {
                    CollectionViewMode.GRID -> ZenCollectionGrid(
                        items = state.filteredItems,
                        state = state,
                        onNavSubject = onNavSubject,
                    )

                    CollectionViewMode.DETAILED -> ZenCollectionDetailedList(
                        items = state.filteredItems,
                        state = state,
                        onNavSubject = onNavSubject,
                    )

                    else -> ZenCollectionMinimalList(
                        items = state.filteredItems,
                        state = state,
                        onNavSubject = onNavSubject,
                    )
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
 */
@Composable
private fun ZenCollectionMinimalList(
    items: List<ComposeSubject>,
    state: ComposeZenCollectionState,
    onNavSubject: (ComposeSubject) -> Unit,
) {
    val listState = rememberScrollUpLazyListState()
    val displayOptions = state.displayOptions

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(bottom = ContentMargin),
    ) {
        itemsIndexed(
            items = items,
            key = { index, item -> if (item.id > 0L) item.id else "empty-$index" },
            contentType = { _, _ -> CollectionViewMode.MINIMAL },
        ) { _, subject ->
            ZenSubjectMinimalItem(
                subject = subject,
                displayOptions = displayOptions,
                modifier = Modifier.sharedContainerBounds(
                    key = SharedTransitionKeys.subjectCard(subject.id),
                    shape = RectangleShape,
                ),
                coverModifier = Modifier.sharedCoverElement(
                    key = SharedTransitionKeys.subjectCover(subject.id),
                    shape = MaterialTheme.shapes.small,
                ),
                onClick = { onNavSubject(subject) },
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
 */
@Composable
private fun ZenCollectionGrid(
    items: List<ComposeSubject>,
    state: ComposeZenCollectionState,
    onNavSubject: (ComposeSubject) -> Unit,
) {
    val gridState = rememberScrollUpLazyGridState()
    val displayOptions = state.displayOptions
    val cardShape = MaterialTheme.shapes.small

    LazyVerticalGrid(
        modifier = Modifier.fillMaxSize(),
        state = gridState,
        columns = GridCells.Fixed(ZenGridColumns),
        contentPadding = PaddingValues(
            start = ContentMargin,
            end = ContentMargin,
            top = ContentMarginHalf,
            bottom = ContentMargin,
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
                modifier = Modifier.sharedContainerBounds(
                    key = SharedTransitionKeys.subjectCard(subject.id),
                    shape = cardShape,
                ),
                coverModifier = Modifier.sharedCoverElement(
                    key = SharedTransitionKeys.subjectCover(subject.id),
                    shape = cardShape,
                ),
                onClick = { onNavSubject(subject) },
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
 */
@Composable
private fun ZenCollectionDetailedList(
    items: List<ComposeSubject>,
    state: ComposeZenCollectionState,
    onNavSubject: (ComposeSubject) -> Unit,
) {
    val listState = rememberScrollUpLazyListState()
    val displayOptions = state.displayOptions
    val cardShape = MaterialTheme.shapes.medium

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(
            start = ContentMargin,
            end = ContentMargin,
            top = ContentMarginHalf,
            bottom = ContentMargin,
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
                modifier = Modifier.sharedContainerBounds(
                    key = SharedTransitionKeys.subjectCard(subject.id),
                    shape = cardShape,
                ),
                coverModifier = Modifier.sharedCoverElement(
                    key = SharedTransitionKeys.subjectCover(subject.id),
                    shape = cardShape,
                ),
                onClick = { onNavSubject(subject) },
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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ContentMargin * 2, vertical = ContentMargin * 3),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf, Alignment.CenterVertically),
    ) {
        Text(
            text = stringResource(
                if (filtered) Res.string.zen_empty_filtered_title else Res.string.global_empty_tip
            ),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        if (filtered) {
            Text(
                text = stringResource(Res.string.zen_empty_filtered_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(ContentMarginHalf))
            TextButton(onClick = onClearFilters) {
                Text(text = stringResource(Res.string.zen_filter_clear_all))
            }
        } else {
            Spacer(modifier = Modifier.height(ContentMarginHalf))
            OutlinedButton(onClick = onRefresh) {
                Text(text = stringResource(Res.string.global_refresh))
            }
        }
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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ContentMargin * 2, vertical = ContentMargin * 3),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf, Alignment.CenterVertically),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(ContentMarginHalf))
        OutlinedButton(onClick = onRetry) {
            Text(text = stringResource(Res.string.global_refresh))
        }
    }
}

/**
 * 收藏多维筛选与排序底部面板，所有选项均直接作用于本地快照实时生效。
 *
 * @param state 当前收藏状态。
 * @param onAction 分发 [ZenCollectionAction] 回调。
 * @param onDismiss 关闭面板回调。
 */
@Composable
private fun ZenCollectionFilterSheet(
    state: ComposeZenCollectionState,
    onAction: (ZenCollectionAction) -> Unit,
    onDismiss: () -> Unit,
) {
    val statusOptions = listOf(
        ComposeZenOption(CollectionType.WISH, CollectionType.string(state.subjectType, CollectionType.WISH)),
        ComposeZenOption(CollectionType.DONE, CollectionType.string(state.subjectType, CollectionType.DONE)),
        ComposeZenOption(CollectionType.DOING, CollectionType.string(state.subjectType, CollectionType.DOING)),
        ComposeZenOption(CollectionType.ASIDE, CollectionType.string(state.subjectType, CollectionType.ASIDE)),
        ComposeZenOption(CollectionType.DROP, CollectionType.string(state.subjectType, CollectionType.DROP)),
        ComposeZenOption(CollectionType.UNKNOWN, stringResource(Res.string.global_all)),
    ).toImmutableList()

    val subjectTypeOptions = listOf(
        ComposeZenOption(SubjectType.ANIME, stringResource(Res.string.global_anime)),
        ComposeZenOption(SubjectType.BOOK, stringResource(Res.string.global_book)),
        ComposeZenOption(SubjectType.MUSIC, stringResource(Res.string.global_music)),
        ComposeZenOption(SubjectType.GAME, stringResource(Res.string.global_game)),
        ComposeZenOption(SubjectType.REAL, stringResource(Res.string.global_real)),
        ComposeZenOption(SubjectType.UNKNOWN, stringResource(Res.string.global_all)),
    ).toImmutableList()

    val sortOptions = buildList {
        add(ComposeZenOption(CollectionSortField.UPDATED, stringResource(Res.string.global_sort_update)))
        add(ComposeZenOption(CollectionSortField.RATE, stringResource(Res.string.global_sort_rate)))
        add(ComposeZenOption(CollectionSortField.DATE, stringResource(Res.string.global_sort_date)))
        add(ComposeZenOption(CollectionSortField.TITLE, stringResource(Res.string.global_sort_title)))
        add(ComposeZenOption(CollectionSortField.RANK, stringResource(Res.string.global_sort_rank)))
        add(ComposeZenOption(CollectionSortField.SCORE, stringResource(Res.string.global_sort_rating)))
        add(ComposeZenOption(CollectionSortField.PROGRESS, stringResource(Res.string.global_progress)))
        if (state.query.keyword.isNotBlank()) {
            add(ComposeZenOption(CollectionSortField.MATCH, stringResource(Res.string.global_sort_match)))
        }
    }.toImmutableList()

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
    val selectedTagSet = remember(state.query.selectedTags) { state.query.selectedTags.toSet() }

    ZenFilterSheet(
        onDismissRequest = onDismiss,
        activeCount = state.query.activeFilterCount,
        onReset = { onAction(ZenCollectionAction.OnResetSheetFilters) },
        onApply = onDismiss,
    ) {
        ZenFilterSection(title = stringResource(Res.string.zen_filter_status)) {
            ZenFilterScrollChipRow(
                options = statusOptions,
                selected = state.collectionType,
                onSelect = { onAction(ZenCollectionAction.OnChangeCollectionType(it)) },
            )
        }

        ZenFilterSection(title = stringResource(Res.string.zen_filter_type)) {
            ZenFilterScrollChipRow(
                options = subjectTypeOptions,
                selected = state.subjectType,
                onSelect = { onAction(ZenCollectionAction.OnChangeSubjectType(it)) },
            )
        }

        ZenFilterSection(title = stringResource(Res.string.zen_filter_sort)) {
            ZenFilterScrollChipRow(
                options = sortOptions,
                selected = state.query.sortField,
                onSelect = { onAction(ZenCollectionAction.OnChangeSortField(it)) },
            )
        }

        ZenFilterSortDirectionSection(
            isAscending = state.query.sortDirection == SortDirection.ASC,
            onChangeAscending = { asc ->
                onAction(
                    ZenCollectionAction.OnChangeSortDirection(
                        if (asc) SortDirection.ASC else SortDirection.DESC
                    )
                )
            },
        )

        ZenFilterRatingSection(
            minRating = state.query.minRating ?: 0,
            unratedOnly = state.query.unratedOnly,
            hasCommentOnly = state.query.hasComment == true,
            onSelectMinRating = { onAction(ZenCollectionAction.OnChangeMinRating(it)) },
            onToggleUnratedOnly = { onAction(ZenCollectionAction.OnToggleUnratedOnly) },
            onToggleHasCommentOnly = { onAction(ZenCollectionAction.OnToggleHasComment) },
        )

        if (state.facets.years.isNotEmpty()) {
            ZenFilterSection(title = stringResource(Res.string.zen_filter_year)) {
                ZenFilterScrollChipRow(
                    options = yearOptions,
                    selected = state.query.year,
                    onSelect = { onAction(ZenCollectionAction.OnChangeYear(it)) },
                )
            }
        }

        if (tagOptions.isNotEmpty()) {
            ZenFilterTagSection(
                tags = tagOptions,
                selectedTags = selectedTagSet,
                onToggleTag = { onAction(ZenCollectionAction.OnToggleTag(it)) },
            )
        }

        ZenFilterViewModeSection(
            viewMode = state.viewMode,
            onViewModeChange = { onAction(ZenCollectionAction.OnChangeViewMode(it)) },
        )

        ZenFilterCollapsibleSection(
            title = stringResource(Res.string.zen_filter_display),
            initiallyExpanded = false,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(ContentMarginHalf)) {
                ZenFilterToggleRow(
                    label = stringResource(Res.string.zen_filter_show_rank),
                    checked = state.showRank,
                    onCheckedChange = { onAction(ZenCollectionAction.OnChangeShowRank(it)) },
                )
                ZenFilterToggleRow(
                    label = stringResource(Res.string.zen_filter_show_comment),
                    checked = state.showComment,
                    onCheckedChange = { onAction(ZenCollectionAction.OnChangeShowComment(it)) },
                )
                ZenFilterToggleRow(
                    label = stringResource(Res.string.zen_filter_show_tags),
                    checked = state.showTags,
                    onCheckedChange = { onAction(ZenCollectionAction.OnChangeShowTags(it)) },
                )
            }
        }
    }
}

@Composable
private fun rememberActiveFilters(
    state: ComposeZenCollectionState,
) = run {
    val unratedLabel = stringResource(Res.string.zen_unrated)
    val hasCommentLabel = stringResource(Res.string.zen_has_comment)
    val minRatingLabel = state.query.minRating?.let {
        stringResource(Res.string.zen_filter_rating_gte, it)
    }
    remember(
        state.query.keyword,
        state.query.unratedOnly,
        state.query.minRating,
        state.query.hasComment,
        state.query.year,
        state.query.selectedTags,
        unratedLabel,
        hasCommentLabel,
        minRatingLabel,
    ) {
        buildList {
            val q = state.query
            if (q.keyword.isNotBlank()) {
                add(ComposeZenActiveFilter(ZenCollectionFilterKeys.KEYWORD, q.keyword.trim()))
            }
            if (q.unratedOnly) {
                add(ComposeZenActiveFilter(ZenCollectionFilterKeys.RATING, unratedLabel))
            } else if (minRatingLabel != null) {
                add(ComposeZenActiveFilter(ZenCollectionFilterKeys.RATING, minRatingLabel))
            }
            if (q.hasComment == true) {
                add(ComposeZenActiveFilter(ZenCollectionFilterKeys.HAS_COMMENT, hasCommentLabel))
            }
            q.year?.let { year ->
                add(ComposeZenActiveFilter(ZenCollectionFilterKeys.YEAR, year.toString()))
            }
            q.selectedTags.forEach { tag ->
                add(ComposeZenActiveFilter("${ZenCollectionFilterKeys.TAG_PREFIX}$tag", "#$tag"))
            }
        }.toImmutableList()
    }
}

@Composable
private fun resolveSubjectTypeLabel(@SubjectType subjectType: Int): String = when (subjectType) {
    SubjectType.ANIME -> stringResource(Res.string.global_anime)
    SubjectType.BOOK -> stringResource(Res.string.global_book)
    SubjectType.MUSIC -> stringResource(Res.string.global_music)
    SubjectType.GAME -> stringResource(Res.string.global_game)
    SubjectType.REAL -> stringResource(Res.string.global_real)
    else -> stringResource(Res.string.global_all)
}

@Composable
private fun resolveSortLabel(@CollectionSortField sortField: String): String = when (sortField) {
    CollectionSortField.RATE -> stringResource(Res.string.global_sort_rate)
    CollectionSortField.DATE -> stringResource(Res.string.global_sort_date)
    CollectionSortField.TITLE -> stringResource(Res.string.global_sort_title)
    CollectionSortField.RANK -> stringResource(Res.string.global_sort_rank)
    CollectionSortField.SCORE -> stringResource(Res.string.global_sort_rating)
    CollectionSortField.PROGRESS -> stringResource(Res.string.global_progress)
    CollectionSortField.MATCH -> stringResource(Res.string.global_sort_match)
    else -> stringResource(Res.string.global_sort_update)
}
