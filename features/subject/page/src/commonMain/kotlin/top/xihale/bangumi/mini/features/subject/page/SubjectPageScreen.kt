package top.xihale.bangumi.mini.features.subject.page

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.collections.immutable.ImmutableMap
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.empty_filter_title
import top.xihale.bangumi.mini.core_resource.resources.empty_search_subtitle
import top.xihale.bangumi.mini.core_resource.resources.empty_subject_subtitle
import top.xihale.bangumi.mini.core_resource.resources.empty_subject_title
import top.xihale.bangumi.mini.core_resource.resources.ic_action_search
import top.xihale.bangumi.mini.core_resource.resources.ic_filter
import top.xihale.bangumi.mini.core_resource.resources.ic_nav_browse
import top.xihale.bangumi.mini.core_resource.resources.subject_recommendation_count
import top.xihale.bangumi.mini.core_resource.resources.zen_empty_filtered_desc
import top.xihale.bangumi.mini.core_resource.resources.zen_empty_filtered_title
import top.xihale.bangumi.mini.features.subject.page.business.SubjectPageEvent
import top.xihale.bangumi.mini.features.subject.page.business.SubjectPageState
import top.xihale.bangumi.mini.features.subject.page.business.SubjectPageViewModel
import top.xihale.bangumi.mini.features.subject.page.business.koinSubjectPageViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.CollectionViewMode
import top.xihale.bangumi.mini.shared.core.types.list.ListSubjectType
import top.xihale.bangumi.mini.shared.core.utils.ignoreLazyGridContentPadding
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.ListSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.LocalListSubjectParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLazyColumn
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLazyVerticalGrid
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptyAction
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptySpec
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionKeys
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionOrigins
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedContainerBounds
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedCoverElement
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyGridState
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyListState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.kts.HideInPreview
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.kts.isExtraSmallScreen
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.view.zen.ComposeZenSubjectDisplayOptions
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSubjectDetailedItem
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSubjectDetailedSkeletonItem
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSubjectGridCard
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSubjectGridSkeletonCard
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSubjectMinimalItem
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSubjectMinimalSkeletonItem
import org.jetbrains.compose.resources.stringResource
import org.orbitmvi.orbit.compose.collectAsState

private const val ITEM_HEADER = "Header"
private const val CONTENT_TYPE_SUBJECT_CARD = "SubjectCard"
private const val CONTENT_TYPE_SUBJECT_LINE = "SubjectLine"
private const val CONTENT_TYPE_SUBJECT_DETAILED = "SubjectDetailed"

/**
 * 条目分页列表路由入口。
 *
 * 支持通过 [viewMode] 在极简、海报网格、详细卡片三种 Zen 视图间切换，
 * 并默认挂载容器展开与封面共享元素转场键（使用默认 `originTag = ""` 以与详情页严格匹配）。
 *
 * @param param 分页查询参数
 * @param header 可选列表头部插槽
 * @param headerSticky 头部是否吸顶
 * @param viewMode 列表视图模式，取值见 [CollectionViewMode]；默认依据 `param.ui.gridLayout` 回退
 * @param displayOptions 元数据展示开关配置
 * @param emptySpec 可选语义化空态规格；为空时依据 [param] 类型自动回退默认规格
 * @param onNavScreen 路由跳转回调
 */
@Composable
fun SubjectPageRoute(
    param: ListSubjectParam,
    header: (@Composable () -> Unit)? = null,
    headerSticky: Boolean = false,
    @CollectionViewMode viewMode: Int = if (param.ui.gridLayout) CollectionViewMode.GRID else CollectionViewMode.MINIMAL,
    displayOptions: ComposeZenSubjectDisplayOptions = ComposeZenSubjectDisplayOptions.BrowseDefault,
    emptySpec: ZenEmptySpec? = null,
    onNavScreen: (Screen) -> Unit,
) = HideInPreview {
    val viewModel: SubjectPageViewModel = koinSubjectPageViewModel(param)
    val baseState by viewModel.collectAsState()
    val pagingItems = viewModel.subjects.collectAsLazyPagingItems()
    val collectionStatusMap by viewModel.collectionStatusMap.collectAsStateWithLifecycle()

    viewModel.collectBaseSideEffect { }

    val onUiEvent = remember(onNavScreen) {
        { event: SubjectPageEvent.UI ->
            when (event) {
                is SubjectPageEvent.UI.OnNavScreen -> onNavScreen(event.screen)
            }
        }
    }

    val resolvedEmptySpec = emptySpec ?: remember(param.type) {
        defaultSubjectPageEmptySpec(param.type)
    }

    CompositionLocalProvider(LocalListSubjectParam provides param) {
        SubjectPageScreen(
            uiState = baseState,
            pagingItems = pagingItems,
            collectionStatusMap = collectionStatusMap,
            applyCollectionStatusOverlay = viewModel.isDiscoveryCollectionOverlayEnabled,
            header = header,
            headerSticky = headerSticky,
            viewMode = viewMode,
            displayOptions = displayOptions,
            emptySpec = resolvedEmptySpec,
            onActionEvent = viewModel::onEvent,
            onUiEvent = onUiEvent,
        )
    }
}

/**
 * 根据条目分页请求类型提供默认的语义化空态规格。
 *
 * @param type 条目分页请求类型，取值见 [ListSubjectType]。
 */
private fun defaultSubjectPageEmptySpec(@ListSubjectType type: Int): ZenEmptySpec = when (type) {
    ListSubjectType.SEARCH -> ZenEmptySpec(
        icon = Res.drawable.ic_action_search,
        titleRes = Res.string.zen_empty_filtered_title,
        subtitleRes = Res.string.empty_search_subtitle,
        primaryAction = null,
    )

    ListSubjectType.BROWSER -> ZenEmptySpec(
        icon = Res.drawable.ic_filter,
        titleRes = Res.string.empty_filter_title,
        subtitleRes = Res.string.zen_empty_filtered_desc,
        primaryAction = ZenEmptyAction.refresh(),
    )

    else -> ZenEmptySpec(
        icon = Res.drawable.ic_nav_browse,
        titleRes = Res.string.empty_subject_title,
        subtitleRes = Res.string.empty_subject_subtitle,
        primaryAction = ZenEmptyAction.refresh(),
    )
}

@Composable
private fun SubjectPageScreen(
    uiState: UiState<SubjectPageState>,
    pagingItems: LazyPagingItems<ComposeSubjectRelation>,
    collectionStatusMap: ImmutableMap<Long, Int>,
    applyCollectionStatusOverlay: Boolean,
    header: (@Composable () -> Unit)? = null,
    headerSticky: Boolean = false,
    @CollectionViewMode viewMode: Int,
    displayOptions: ComposeZenSubjectDisplayOptions,
    emptySpec: ZenEmptySpec,
    onUiEvent: (SubjectPageEvent.UI) -> Unit,
    onActionEvent: (SubjectPageEvent.Action) -> Unit,
) {
    val gridColumns = if (isExtraSmallScreen) 3 else 4
    StateLayout(
        modifier = Modifier.fillMaxSize(),
        onRefresh = { onActionEvent(SubjectPageEvent.Action.OnRefresh(it)) },
        uiState = uiState,
        loadingContent = {
            SubjectPageSkeletonList(
                viewMode = viewMode,
                gridColumns = gridColumns,
            )
        },
    ) { _ ->
        SubjectPageScreenContent(
            pagingItems = pagingItems,
            collectionStatusMap = collectionStatusMap,
            applyCollectionStatusOverlay = applyCollectionStatusOverlay,
            header = header,
            headerSticky = headerSticky,
            viewMode = viewMode,
            displayOptions = displayOptions,
            emptySpec = emptySpec,
            onUiEvent = onUiEvent,
        )
    }
}

@Composable
private fun SubjectPageScreenContent(
    pagingItems: LazyPagingItems<ComposeSubjectRelation>,
    collectionStatusMap: ImmutableMap<Long, Int>,
    applyCollectionStatusOverlay: Boolean,
    header: (@Composable () -> Unit)? = null,
    headerSticky: Boolean = false,
    @CollectionViewMode viewMode: Int,
    displayOptions: ComposeZenSubjectDisplayOptions,
    emptySpec: ZenEmptySpec,
    onUiEvent: (SubjectPageEvent.UI) -> Unit,
) {
    val isExtraSmall = isExtraSmallScreen
    when (viewMode) {
        CollectionViewMode.GRID -> {
            val gridCells = if (isExtraSmall) GridCells.Fixed(3) else GridCells.Adaptive(100.dp)
            val skeletonColumns = if (isExtraSmall) 3 else 4

            StateLazyVerticalGrid(
                state = rememberScrollUpLazyGridState(),
                modifier = Modifier.fillMaxSize(),
                columns = gridCells,
                pagingItems = pagingItems,
                emptySpec = emptySpec,
                header = {
                    if (header != null) {
                        if (headerSticky) stickyHeader(
                            key = ITEM_HEADER,
                            contentType = ITEM_HEADER,
                            content = {
                                Box(modifier = Modifier.ignoreLazyGridContentPadding(ContentMargin)) { header() }
                            },
                        )
                        else item(
                            key = ITEM_HEADER,
                            contentType = ITEM_HEADER,
                            span = { GridItemSpan(maxLineSpan) },
                            content = {
                                Box(modifier = Modifier.ignoreLazyGridContentPadding(ContentMargin)) { header() }
                            },
                        )
                    }
                },
                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                verticalArrangement = Arrangement.spacedBy(ContentMarginHalf + 4.dp),
                contentPadding = PaddingValues(
                    start = ContentMargin,
                    end = ContentMargin,
                    top = ContentMarginHalf,
                    bottom = zenContentBottomPadding(),
                ),
                key = ::subjectPagePagingKey,
                contentType = { CONTENT_TYPE_SUBJECT_CARD },
                loadLayout = {
                    SubjectGridSkeletonList(
                        columns = skeletonColumns,
                        rows = 4,
                        contentPadding = PaddingValues(0.dp),
                    )
                },
            ) { item, _ ->
                val listParam = LocalListSubjectParam.current
                val subjectId = item.subject.id
                val resolvedSubject = item.subject.withResolvedCollectionStatus(
                    collectionStatusMap = collectionStatusMap,
                    applyOverlay = applyCollectionStatusOverlay,
                )
                val trailingMetaOverride = if (
                    listParam.type == ListSubjectType.SUBJECT_RECOMMENDATION && item.order > 0
                ) {
                    stringResource(Res.string.subject_recommendation_count, item.order)
                } else {
                    ""
                }
                ZenSubjectGridCard(
                    modifier = rememberSubjectContainerModifier(
                        subjectId = subjectId,
                        shape = MaterialTheme.shapes.small,
                    ),
                    coverModifier = rememberSubjectCoverModifier(subjectId = subjectId),
                    subject = resolvedSubject,
                    displayOptions = displayOptions,
                    trailingMetaOverride = trailingMetaOverride,
                    onClick = rememberSubjectClickHandler(
                        subject = item.subject,
                        onUiEvent = onUiEvent,
                    ),
                )
            }
        }

        CollectionViewMode.DETAILED -> {
            SubjectPageLazyColumn(
                pagingItems = pagingItems,
                collectionStatusMap = collectionStatusMap,
                applyCollectionStatusOverlay = applyCollectionStatusOverlay,
                header = header,
                headerSticky = headerSticky,
                emptySpec = emptySpec,
                contentPadding = PaddingValues(
                    start = ContentMargin,
                    end = ContentMargin,
                    top = ContentMarginHalf,
                    bottom = zenContentBottomPadding(),
                ),
                verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                contentType = CONTENT_TYPE_SUBJECT_DETAILED,
                loadLayout = {
                    SubjectDetailedSkeletonList(contentPadding = PaddingValues(0.dp))
                },
                onUiEvent = onUiEvent,
            ) { resolvedSubject, onClick ->
                ZenSubjectDetailedItem(
                    modifier = rememberSubjectContainerModifier(
                        subjectId = resolvedSubject.id,
                        shape = MaterialTheme.shapes.medium,
                    ),
                    coverModifier = rememberSubjectCoverModifier(subjectId = resolvedSubject.id),
                    subject = resolvedSubject,
                    displayOptions = displayOptions,
                    onClick = onClick,
                )
            }
        }

        else -> {
            SubjectPageLazyColumn(
                pagingItems = pagingItems,
                collectionStatusMap = collectionStatusMap,
                applyCollectionStatusOverlay = applyCollectionStatusOverlay,
                header = header,
                headerSticky = headerSticky,
                emptySpec = emptySpec,
                contentPadding = PaddingValues(bottom = zenContentBottomPadding()),
                contentType = CONTENT_TYPE_SUBJECT_LINE,
                loadLayout = { SubjectMinimalSkeletonList() },
                useSmallCoverSeed = true,
                onUiEvent = onUiEvent,
            ) { resolvedSubject, onClick ->
                ZenSubjectMinimalItem(
                    modifier = rememberSubjectContainerModifier(
                        subjectId = resolvedSubject.id,
                        shape = MaterialTheme.shapes.small,
                    ),
                    coverModifier = rememberSubjectCoverModifier(subjectId = resolvedSubject.id),
                    subject = resolvedSubject,
                    displayOptions = displayOptions,
                    onClick = onClick,
                )
            }
        }
    }
}

/**
 * 条目纵向分页列表容器，统一封装吸顶/普通头部、分页键、实时收藏状态覆盖与点击跳转逻辑。
 *
 * @param pagingItems 条目分页数据流。
 * @param collectionStatusMap 实时收藏状态映射表。
 * @param applyCollectionStatusOverlay 是否应用发现页收藏状态覆盖。
 * @param header 可选列表头部插槽。
 * @param headerSticky 头部是否吸顶。
 * @param emptySpec 语义化空态规格。
 * @param contentPadding 列表内边距。
 * @param verticalArrangement 列表项纵向排列方式。
 * @param contentType 列表项复用类型标识。
 * @param loadLayout 首次加载骨架占位内容。
 * @param onUiEvent 条目列表界面事件回调。
 * @param itemContent 已解析收藏状态与点击回调的单项渲染内容。
 */
@Composable
private fun SubjectPageLazyColumn(
    pagingItems: LazyPagingItems<ComposeSubjectRelation>,
    collectionStatusMap: ImmutableMap<Long, Int>,
    applyCollectionStatusOverlay: Boolean,
    header: (@Composable () -> Unit)?,
    headerSticky: Boolean,
    emptySpec: ZenEmptySpec,
    contentPadding: PaddingValues,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    contentType: String,
    loadLayout: @Composable () -> Unit,
    useSmallCoverSeed: Boolean = false,
    onUiEvent: (SubjectPageEvent.UI) -> Unit,
    itemContent: @Composable (resolvedSubject: ComposeSubject, onClick: () -> Unit) -> Unit,
) {
    val lazyListState = rememberScrollUpLazyListState()

    StateLazyColumn(
        state = lazyListState,
        pagingItems = pagingItems,
        emptySpec = emptySpec,
        header = {
            if (header != null) {
                if (headerSticky) stickyHeader(key = ITEM_HEADER, contentType = ITEM_HEADER) { header() }
                else item(key = ITEM_HEADER, contentType = ITEM_HEADER) { header() }
            }
        },
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = verticalArrangement,
        key = ::subjectPagePagingKey,
        contentType = { contentType },
        loadLayout = loadLayout,
    ) { item, _ ->
        val resolvedSubject = item.subject.withResolvedCollectionStatus(
            collectionStatusMap = collectionStatusMap,
            applyOverlay = applyCollectionStatusOverlay,
        )
        val onClick = rememberSubjectClickHandler(
            subject = item.subject,
            useSmallCoverSeed = useSmallCoverSeed,
            onUiEvent = onUiEvent,
        )
        itemContent(resolvedSubject, onClick)
    }
}

/**
 * 生成条目分页列表项稳定键值，在条目 ID 无效时回退至索引占位键避免重复冲突。
 *
 * @param item 分页条目关联模型。
 * @param index 当前列表项索引。
 */
internal fun subjectPagePagingKey(item: ComposeSubjectRelation, index: Int): String =
    if (item.subject.id > 0L) "${item.subject.id}-$index" else "empty-$index"

/**
 * 记住条目点击回调，先登记共享元素首帧预览快照再分发详情页导航事件。
 *
 * @param subject 被点击的条目展示模型。
 * @param onUiEvent 条目列表界面事件回调。
 */
@Composable
private fun rememberSubjectClickHandler(
    subject: ComposeSubject,
    useSmallCoverSeed: Boolean = false,
    onUiEvent: (SubjectPageEvent.UI) -> Unit,
): () -> Unit = remember(subject, useSmallCoverSeed, onUiEvent) {
    {
        SharedTransitionOrigins.selectSubject(
            subject = subject,
            coverUrl = if (useSmallCoverSeed) {
                subject.images.displaySmallImage
            } else {
                subject.images.displayMediumImage
            },
        )
        onUiEvent(SubjectPageEvent.UI.OnNavScreen(Screen.SubjectDetail(subject.id)))
    }
}

/**
 * 将共享收藏状态索引中的实时收藏状态覆盖到发现页条目对象上。
 *
 * @param collectionStatusMap 实时收藏状态映射表（`subjectId -> @CollectionType`）
 * @param applyOverlay 是否启用发现页状态覆盖；关闭时保持条目原始收藏状态不变
 */
internal fun ComposeSubject.withResolvedCollectionStatus(
    collectionStatusMap: Map<Long, Int>,
    applyOverlay: Boolean,
): ComposeSubject {
    if (!applyOverlay || id <= 0L) return this
    val resolvedType = collectionStatusMap[id] ?: CollectionType.UNKNOWN
    return if (interest.type == resolvedType) {
        this
    } else {
        copy(interest = interest.copy(type = resolvedType))
    }
}

/**
 * 构建条目卡片容器的共享边界修饰符，仅在条目 ID 有效时挂载（默认 `originTag = ""`）。
 *
 * @param subjectId 条目 ID
 * @param shape 转场叠层裁剪形状
 */
@Composable
private fun rememberSubjectContainerModifier(
    subjectId: Long,
    shape: Shape,
): Modifier {
    val base = Modifier.fillMaxWidth()
    return if (subjectId > 0L) {
        base.sharedContainerBounds(
            key = SharedTransitionKeys.subjectCard(subjectId),
            shape = shape,
        )
    } else {
        base
    }
}

/**
 * 构建条目封面的共享元素修饰符，仅在条目 ID 有效时挂载（默认 `originTag = ""`）。
 *
 * @param subjectId 条目 ID
 */
@Composable
private fun rememberSubjectCoverModifier(subjectId: Long): Modifier {
    return if (subjectId > 0L) {
        Modifier.sharedCoverElement(
            key = SharedTransitionKeys.subjectCover(subjectId),
            shape = MaterialTheme.shapes.small,
        )
    } else {
        Modifier
    }
}

/**
 * 按当前视图模式渲染对应的静态骨架占位列表。
 *
 * @param viewMode 当前视图模式，取值见 [CollectionViewMode]
 * @param gridColumns 网格视图列数
 */
@Composable
private fun SubjectPageSkeletonList(
    @CollectionViewMode viewMode: Int,
    gridColumns: Int,
) {
    when (viewMode) {
        CollectionViewMode.GRID -> SubjectGridSkeletonList(columns = gridColumns, rows = 4)
        CollectionViewMode.DETAILED -> SubjectDetailedSkeletonList()
        else -> SubjectMinimalSkeletonList()
    }
}

/**
 * 极简视图下的静态骨架占位列表。
 *
 * @param count 渲染的骨架行数量
 */
@Composable
private fun SubjectMinimalSkeletonList(count: Int = 8) {
    Column(modifier = Modifier.fillMaxWidth()) {
        repeat(count) {
            ZenSubjectMinimalSkeletonItem(modifier = Modifier.fillMaxWidth())
        }
    }
}

/**
 * 详细卡片视图下的静态骨架占位列表。
 *
 * @param count 渲染的骨架卡片数量
 * @param contentPadding 列表外边距
 */
@Composable
private fun SubjectDetailedSkeletonList(
    count: Int = 6,
    contentPadding: PaddingValues = PaddingValues(horizontal = ContentMargin, vertical = ContentMarginHalf),
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        repeat(count) {
            ZenSubjectDetailedSkeletonItem(modifier = Modifier.fillMaxWidth())
        }
    }
}

/**
 * 海报网格视图下的静态骨架占位网格。
 *
 * @param columns 网格列数
 * @param rows 网格行数
 * @param contentPadding 网格外边距
 */
@Composable
private fun SubjectGridSkeletonList(
    columns: Int,
    rows: Int,
    contentPadding: PaddingValues = PaddingValues(horizontal = ContentMargin, vertical = ContentMarginHalf),
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf + 4.dp),
    ) {
        repeat(rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            ) {
                repeat(columns) {
                    ZenSubjectGridSkeletonCard(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
