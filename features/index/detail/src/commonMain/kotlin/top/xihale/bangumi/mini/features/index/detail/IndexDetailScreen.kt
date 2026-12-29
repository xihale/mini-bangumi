package top.xihale.bangumi.mini.features.index.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_all
import top.xihale.bangumi.mini.core_resource.resources.global_bookmark
import top.xihale.bangumi.mini.core_resource.resources.global_loading
import top.xihale.bangumi.mini.core_resource.resources.ic_action_bookmark_add
import top.xihale.bangumi.mini.core_resource.resources.ic_action_bookmark_added
import top.xihale.bangumi.mini.core_resource.resources.ic_action_post_add
import top.xihale.bangumi.mini.core_resource.resources.index_comment_add
import top.xihale.bangumi.mini.core_resource.resources.index_detail_collect_suffix
import top.xihale.bangumi.mini.core_resource.resources.index_detail_created_label
import top.xihale.bangumi.mini.core_resource.resources.index_detail_delete_confirm
import top.xihale.bangumi.mini.core_resource.resources.index_detail_delete_title
import top.xihale.bangumi.mini.core_resource.resources.index_detail_desc_collapse
import top.xihale.bangumi.mini.core_resource.resources.index_detail_desc_expand
import top.xihale.bangumi.mini.core_resource.resources.index_detail_fav_suffix
import top.xihale.bangumi.mini.core_resource.resources.index_detail_private_badge
import top.xihale.bangumi.mini.core_resource.resources.index_detail_updated_label
import top.xihale.bangumi.mini.core_resource.resources.index_edit_title
import top.xihale.bangumi.mini.features.index.detail.business.IndexDetailEvent
import top.xihale.bangumi.mini.features.index.detail.business.IndexDetailSideEffect
import top.xihale.bangumi.mini.features.index.detail.business.IndexDetailState
import top.xihale.bangumi.mini.features.index.detail.business.IndexDetailViewModel
import top.xihale.bangumi.mini.features.index.detail.page.IndexDetailPageScreen
import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.ButtonType
import top.xihale.bangumi.mini.shared.core.types.IndexCatWebTabType
import top.xihale.bangumi.mini.shared.core.types.TopicType
import top.xihale.bangumi.mini.shared.core.utils.formatDate
import top.xihale.bangumi.mini.shared.core.utils.nodesIndexed
import top.xihale.bangumi.mini.shared.data.manager.shared.LocalSharedState
import top.xihale.bangumi.mini.shared.data.model.request.list.index.ListIndexRelatedParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.index.ComposeIndex
import top.xihale.bangumi.mini.shared.libnative.component.StatusBarIconAppearanceEffect
import top.xihale.bangumi.mini.shared.ui.component.action.LocalActionHandler
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.chip.DropMenuActionButton
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.BgmAlertDialog
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.rememberAlertDialogState
import top.xihale.bangumi.mini.shared.ui.component.dialog.comment.CommentDialog
import top.xihale.bangumi.mini.shared.ui.component.dialog.comment.CommentDialogAnchor
import top.xihale.bangumi.mini.shared.ui.component.dialog.comment.CommentTarget
import top.xihale.bangumi.mini.shared.ui.component.image.ImageColorState
import top.xihale.bangumi.mini.shared.ui.component.image.StateImage
import top.xihale.bangumi.mini.shared.ui.component.image.rememberImageColorState
import top.xihale.bangumi.mini.shared.ui.component.layout.BgmCollapsingScaffold
import top.xihale.bangumi.mini.shared.ui.component.layout.rememberCollapsingScaffoldState
import top.xihale.bangumi.mini.shared.ui.component.layout.state.CommentNoDataTip
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonBox
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonChipRow
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonLine
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonList
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptyState
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionKeys
import top.xihale.bangumi.mini.shared.ui.component.navigation.rememberIndexOriginTag
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedContainerBounds
import top.xihale.bangumi.mini.shared.ui.component.pager.BgmTabHorizontalPager
import top.xihale.bangumi.mini.shared.ui.component.pager.rememberPagerState
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyListState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab
import top.xihale.bangumi.mini.shared.ui.component.tab.rememberButtonTypeMenu
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.platform.component.image.BlurImage
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import top.xihale.bangumi.mini.shared.ui.theme.currentInDarkTheme
import top.xihale.bangumi.mini.shared.ui.theme.semanticColors
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import top.xihale.bangumi.mini.shared.ui.view.comment.CommentReplyItem
import top.xihale.bangumi.mini.shared.ui.view.comment.LocalCommentTargetAuthorUsername
import top.xihale.bangumi.mini.shared.ui.view.index.IndexEditDialog
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenEditorialCard
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenStatusPill
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.drop
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.orbitmvi.orbit.compose.collectAsState

private const val CONTENT_TYPE_INDEX_COMMENT_ITEM = "CONTENT_TYPE_INDEX_COMMENT_ITEM"
private const val CONTENT_TYPE_INDEX_COMMENT_END = "CONTENT_TYPE_INDEX_COMMENT_END"
private const val INDEX_DESC_COLLAPSED_LINES = 3

/**
 * 目录详情页路由入口。
 *
 * @param viewModel 目录详情页 ViewModel
 * @param onNavUp 返回上一页回调
 * @param onNavScreen 页面跳转回调
 */
@Composable
fun IndexDetailRoute(
    viewModel: IndexDetailViewModel,
    onNavUp: () -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    val baseState by viewModel.collectAsState()
    var showEditDialog by remember { mutableStateOf(false) }

    viewModel.collectBaseSideEffect { effect ->
        when (effect) {
            IndexDetailSideEffect.OnNavUp -> onNavUp()
            IndexDetailSideEffect.OnUpdateIndexSuccess -> showEditDialog = false
        }
    }

    IndexDetailScreen(
        uiState = baseState,
        showEditDialog = showEditDialog,
        onShowEditDialogChange = { showEditDialog = it },
        onActionEvent = viewModel::onEvent,
        onUiEvent = {
            when (it) {
                is IndexDetailEvent.UI.OnNavUp -> onNavUp()
                is IndexDetailEvent.UI.OnNavScreen -> onNavScreen(it.screen)
            }
        },
    )
}

@Composable
private fun IndexDetailScreen(
    uiState: UiState<IndexDetailState>,
    showEditDialog: Boolean = false,
    onShowEditDialogChange: (Boolean) -> Unit = {},
    onUiEvent: (IndexDetailEvent.UI) -> Unit,
    onActionEvent: (IndexDetailEvent.Action) -> Unit,
) {
    val imageColorState = rememberImageColorState()
    val collapsingState = rememberCollapsingScaffoldState()
    val pagerState = rememberPagerState { uiState.data.tabs.size }
    val commentDialogState = rememberAlertDialogState()
    val deleteDialogState = rememberAlertDialogState()
    val sharedState = LocalSharedState.current
    var replyTarget by remember { mutableStateOf(ComposeReply.Empty) }

    val currentTabType = uiState.data.tabs.getOrNull(pagerState.currentPage)?.type
    val showCommentFab = uiState.data.index != ComposeIndex.Empty &&
        currentTabType == IndexCatWebTabType.COMMENTS

    LaunchedEffect(pagerState, collapsingState) {
        snapshotFlow { pagerState.currentPage }
            .drop(1)
            .collect { page ->
                if (page != 0) {
                    collapsingState.collapse()
                }
            }
    }

    val appDarkTheme = currentInDarkTheme()
    val isHeaderCollapsed by remember(collapsingState) {
        derivedStateOf { collapsingState.progress > 0.5f }
    }
    val useLightStatusBarIcons = if (isHeaderCollapsed) {
        appDarkTheme
    } else {
        imageColorState.contentColor == Color.White
    }
    StatusBarIconAppearanceEffect(
        useLightIcons = useLightStatusBarIcons,
        restoreUseLightIcons = appDarkTheme,
    )

    CommentDialog(
        dialogState = commentDialogState,
        anchor = remember(uiState.data.index.id, replyTarget) {
            CommentDialogAnchor(
                target = CommentTarget.Topic(TopicType.TYPE_INDEX, uiState.data.index.id),
                reply = replyTarget,
            )
        },
        onSendCommentSuccess = {
            replyTarget = ComposeReply.Empty
            onActionEvent(IndexDetailEvent.Action.OnAppendComment)
        },
    )

    if (showEditDialog) {
        IndexEditDialog(
            dialogTitle = stringResource(Res.string.index_edit_title),
            initialTitle = uiState.data.index.title,
            initialDesc = uiState.data.index.desc,
            initialPrivate = uiState.data.index.private,
            submitting = uiState.data.updatingIndex,
            onDismiss = {
                if (!uiState.data.updatingIndex) {
                    onShowEditDialogChange(false)
                }
            },
            onConfirm = { title, desc, isPrivate ->
                onActionEvent(
                    IndexDetailEvent.Action.OnUpdateIndex(
                        title = title,
                        desc = desc,
                        isPrivate = isPrivate,
                    )
                )
            },
        )
    }

    BgmAlertDialog(
        state = deleteDialogState,
        title = stringResource(Res.string.index_detail_delete_title),
        text = stringResource(Res.string.index_detail_delete_confirm, uiState.data.index.title),
        onConfirm = { onActionEvent(IndexDetailEvent.Action.OnDeleteIndex) },
    )

    val indexId = uiState.data.id.takeIf { it > 0L } ?: uiState.data.index.id
    val originTag = rememberIndexOriginTag(indexId.toString())
    Box(
        modifier = Modifier
            .fillMaxSize()
            .sharedContainerBounds(
                key = SharedTransitionKeys.indexCard(indexId.toString(), originTag),
                shape = MaterialTheme.shapes.medium,
                enabled = indexId > 0L,
            )
            .background(MaterialTheme.colorScheme.surface)
    ) {
        BgmCollapsingScaffold(
            modifier = Modifier.fillMaxSize(),
            collapsingState = collapsingState,
            topBar = { progressProvider ->
                val surfaceColor = MaterialTheme.colorScheme.surface
                val onSurfaceColor = MaterialTheme.colorScheme.onSurface
                val isCollapsed by remember(progressProvider) {
                    derivedStateOf { progressProvider() > 0.5f }
                }
                val iconColor = if (isCollapsed) onSurfaceColor else imageColorState.contentColor
                BgmTopAppBar(
                    modifier = Modifier.drawBehind {
                        val alpha = progressProvider().coerceIn(0f, 1f)
                        if (alpha > 0f) {
                            drawRect(color = surfaceColor, alpha = alpha)
                        }
                    },
                    titleContent = {
                        Text(
                            modifier = Modifier.graphicsLayer {
                                alpha = progressProvider().coerceIn(0f, 1f)
                            },
                            text = uiState.data.index.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        titleContentColor = onSurfaceColor,
                        navigationIconContentColor = iconColor,
                        actionIconContentColor = iconColor.copy(alpha = 0.75f)
                    ),
                    actions = {
                        if (uiState.data.index != ComposeIndex.Empty) {
                            val actionHandler = LocalActionHandler.current

                            IconButton(onClick = { onActionEvent(IndexDetailEvent.Action.OnToggleBookmarkIndex) }) {
                                Icon(
                                    imageVector = if (uiState.data.index.isBookmarked) {
                                        vectorResource(Res.drawable.ic_action_bookmark_added)
                                    } else {
                                        vectorResource(Res.drawable.ic_action_bookmark_add)
                                    },
                                    contentDescription = stringResource(Res.string.global_bookmark),
                                    tint = if (uiState.data.index.isBookmarked) MaterialTheme.semanticColors.starGold else LocalContentColor.current
                                )
                            }

                            DropMenuActionButton(
                                options = rememberButtonTypeMenu(uiState.data.isOwner) {
                                    if (uiState.data.isOwner) {
                                        add(ButtonType.Edit)
                                    }
                                    add(ButtonType.Share)
                                    add(ButtonType.CopyLink)
                                    add(ButtonType.OpenInBrowser)
                                    if (uiState.data.isOwner) {
                                        add(ButtonType.Delete)
                                    }
                                }
                            ) { item ->
                                when (item.type) {
                                    ButtonType.Edit -> onShowEditDialogChange(true)
                                    ButtonType.Delete -> deleteDialogState.show()
                                    ButtonType.Share -> actionHandler.shareContent(uiState.data.index.shareUrl)
                                    ButtonType.OpenInBrowser -> actionHandler.openInBrowser(uiState.data.index.shareUrl)
                                    ButtonType.CopyLink -> actionHandler.copyContent(uiState.data.index.shareUrl)
                                    else -> Unit
                                }
                            }
                        }
                    },
                    onNavigationClick = { onUiEvent(IndexDetailEvent.UI.OnNavUp) }
                )
            },
            collapse = {
                IndexDetailScreenHeader(
                    state = uiState.data,
                    padding = it,
                    imageColorState = imageColorState,
                    isLoading = uiState.status == PageStatus.Loading && uiState.data.index == ComposeIndex.Empty,
                    onUiEvent = onUiEvent,
                )
            }
        ) { _ ->
            StateLayout(
                modifier = Modifier.fillMaxSize(),
                onRefresh = { loading -> onActionEvent(IndexDetailEvent.Action.OnRefresh(loading)) },
                uiState = uiState,
                loadingContent = { IndexDetailBodySkeleton() },
            ) { state ->
                IndexDetailScreenContent(
                    state = state,
                    pagerState = pagerState,
                    onUiEvent = onUiEvent,
                    onActionEvent = onActionEvent,
                    onReplyClick = { reply ->
                        if (sharedState.isLogin) {
                            replyTarget = reply
                            commentDialogState.show()
                        } else {
                            onUiEvent(IndexDetailEvent.UI.OnNavScreen(Screen.SignIn))
                        }
                    },
                )
            }
        }

        if (showCommentFab) {
            FloatingActionButton(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(ContentMargin),
                shape = MaterialTheme.shapes.small,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                onClick = {
                    if (sharedState.isLogin) {
                        replyTarget = ComposeReply.Empty
                        commentDialogState.show()
                    } else {
                        onUiEvent(IndexDetailEvent.UI.OnNavScreen(Screen.SignIn))
                    }
                },
            ) {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_action_post_add),
                    contentDescription = stringResource(Res.string.index_comment_add),
                )
            }
        }
    }
}

@Composable
private fun IndexDetailScreenHeader(
    state: IndexDetailState,
    padding: PaddingValues,
    imageColorState: ImageColorState,
    isLoading: Boolean = false,
    onUiEvent: (IndexDetailEvent.UI) -> Unit,
) {
    var descExpanded by remember(state.index.id) { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        BlurImage(
            modifier = Modifier.matchParentSize(),
            model = state.index.creator.avatar.displayGridImage,
            contentDescription = state.index.title,
            contentScale = ContentScale.Crop,
            onState = imageColorState.onImageState
        )

        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)),
                        startY = 0f,
                        endY = Float.POSITIVE_INFINITY
                    )
                )
        )

        CompositionLocalProvider(LocalContentColor provides imageColorState.contentColor) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(padding)
                    .padding(bottom = ContentMarginHalf),
            ) {
                ListItem(
                    colors = ListItemDefaults.colors(
                        containerColor = Color.Transparent,
                        headlineColor = LocalContentColor.current,
                        supportingColor = LocalContentColor.current.copy(alpha = 0.75f)
                    ),
                    leadingContent = {
                        if (isLoading) {
                            SkeletonBox(
                                modifier = Modifier.size(64.dp),
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f),
                            )
                        } else {
                            StateImage(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clickable(enabled = state.index.creator.username.isNotBlank()) {
                                        onUiEvent(
                                            IndexDetailEvent.UI.OnNavScreen(
                                                Screen.UserDetail(state.index.creator.username)
                                            )
                                        )
                                    },
                                model = state.index.creator.avatar.displayMediumImage,
                                shape = MaterialTheme.shapes.medium,
                            )
                        }
                    },
                    headlineContent = {
                        if (isLoading) {
                            SkeletonLine(
                                height = 22.dp,
                                fraction = 0.65f,
                                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f),
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                            ) {
                                Text(
                                    modifier = Modifier.weight(1f, fill = false),
                                    text = if (state.index == ComposeIndex.Empty) {
                                        stringResource(Res.string.global_loading)
                                    } else {
                                        state.index.title
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (state.index.private) {
                                    ZenStatusPill(
                                        text = stringResource(Res.string.index_detail_private_badge),
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.88f),
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    },
                    supportingContent = {
                        if (isLoading) {
                            Column(
                                modifier = Modifier.padding(top = ContentMarginHalf),
                                verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                            ) {
                                SkeletonLine(
                                    height = 12.dp,
                                    fraction = 0.5f,
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f),
                                )
                                SkeletonLine(
                                    height = 12.dp,
                                    fraction = 0.72f,
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f),
                                )
                            }
                        } else {
                            Column {
                                Text(
                                    modifier = Modifier.padding(vertical = ContentMarginHalf),
                                    style = MaterialTheme.typography.bodySmall.tabularNums(),
                                    text = if (state.index == ComposeIndex.Empty) "\u3000" else buildString {
                                        append(stringResource(Res.string.index_detail_collect_suffix, state.index.total))
                                        append("\u3000")
                                        append(stringResource(Res.string.index_detail_fav_suffix, state.index.collects))
                                    }
                                )
                                Text(
                                    style = MaterialTheme.typography.bodySmall.tabularNums(),
                                    text = if (state.index == ComposeIndex.Empty) "\u3000" else buildString {
                                        append(
                                            stringResource(
                                                Res.string.index_detail_created_label,
                                                state.index.createdAt.formatDate("yyyy-MM-dd")
                                            )
                                        )
                                        append("\u3000")
                                        append(
                                            stringResource(
                                                Res.string.index_detail_updated_label,
                                                state.index.updatedAt.formatDate("yyyy-MM-dd")
                                            )
                                        )
                                    }
                                )
                            }
                        }
                    }
                )

                if (state.index.desc.isNotBlank()) {
                    var hasOverflow by remember(state.index.desc) { mutableStateOf(false) }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = hasOverflow || descExpanded) {
                                descExpanded = !descExpanded
                            }
                            .padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
                        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf / 2),
                    ) {
                        Text(
                            text = state.index.desc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalContentColor.current.copy(alpha = 0.88f),
                            maxLines = if (descExpanded) Int.MAX_VALUE else INDEX_DESC_COLLAPSED_LINES,
                            overflow = TextOverflow.Ellipsis,
                            onTextLayout = { result ->
                                if (!descExpanded) {
                                    hasOverflow = result.hasVisualOverflow
                                }
                            },
                        )
                        if (hasOverflow || descExpanded) {
                            Text(
                                text = stringResource(
                                    if (descExpanded) {
                                        Res.string.index_detail_desc_collapse
                                    } else {
                                        Res.string.index_detail_desc_expand
                                    }
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = LocalContentColor.current.copy(alpha = 0.72f),
                            )
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun IndexDetailScreenContent(
    state: IndexDetailState,
    pagerState: androidx.compose.foundation.pager.PagerState,
    onUiEvent: (IndexDetailEvent.UI) -> Unit,
    onActionEvent: (IndexDetailEvent.Action) -> Unit,
    onReplyClick: (ComposeReply) -> Unit,
) {
    if (state.tabs.isEmpty()) {
        ZenEmptyState(
            modifier = Modifier.fillMaxSize(),
            onAction = { onActionEvent(IndexDetailEvent.Action.OnRefresh(true)) },
        )
        return
    }

    BgmTabHorizontalPager(
        modifier = Modifier.fillMaxSize(),
        pagerState = pagerState,
        tabs = state.tabs,
    ) {
        val tab = state.tabs.getOrNull(it) ?: return@BgmTabHorizontalPager

        if (tab.type == IndexCatWebTabType.COMMENTS) {
            IndexDetailCommentsScreen(
                state = state,
                onUiEvent = onUiEvent,
                onReplyClick = onReplyClick,
            )
        } else {
            IndexDetailPageScreen(
                param = remember(tab, state.index.id) {
                    ListIndexRelatedParam(
                        type = tab.type,
                        indexId = state.index.id
                    )
                },
                isOwner = state.isOwner,
                onRelatedRemoved = {
                    onActionEvent(IndexDetailEvent.Action.OnRefresh(loading = false, broadcastUpdate = true))
                },
                onNavScreen = { screen ->
                    onUiEvent(IndexDetailEvent.UI.OnNavScreen(screen))
                }
            )
        }
    }
}

@Composable
private fun IndexDetailCommentsScreen(
    state: IndexDetailState,
    onUiEvent: (IndexDetailEvent.UI) -> Unit,
    onReplyClick: (ComposeReply) -> Unit,
) {
    CompositionLocalProvider(LocalCommentTargetAuthorUsername provides state.index.creator.username) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = rememberScrollUpLazyListState(),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            contentPadding = PaddingValues(
                top = ContentMarginHalf,
                bottom = zenContentBottomPadding(extra = 76.dp),
            ),
        ) {
            nodesIndexed(
                nodes = state.replies,
                key = { it.id },
                contentType = { CONTENT_TYPE_INDEX_COMMENT_ITEM },
            ) { reply, level, _ ->
                ZenEditorialCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = if (level == 0) ContentMargin else ContentMargin + 24.dp,
                            end = ContentMargin,
                        ),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    CommentReplyItem(
                        modifier = Modifier.fillMaxWidth(),
                        item = reply,
                        level = 0,
                        onClickUser = { username ->
                            if (username.isNotBlank()) {
                                onUiEvent(IndexDetailEvent.UI.OnNavScreen(Screen.UserDetail(username)))
                            }
                        },
                        onClickReport = { },
                        onClick = { onReplyClick(reply) },
                    )
                }
            }

            item(key = CONTENT_TYPE_INDEX_COMMENT_END, contentType = CONTENT_TYPE_INDEX_COMMENT_END) {
                CommentNoDataTip(isEmpty = state.replies.isEmpty())
            }
        }
    }
}


/**
 * 目录详情页内容区骨架屏，包含分类标签占位条和关联条目卡片行占位。
 */
@Composable
private fun IndexDetailBodySkeleton() {
    Column(modifier = Modifier.fillMaxSize()) {
        SkeletonChipRow(
            count = 4,
            chipWidth = 68.dp,
            chipHeight = 32.dp,
            contentPadding = PaddingValues(horizontal = ContentMargin, vertical = ContentMarginHalf),
        )
        SkeletonList(
            count = 7,
            showDivider = false,
            mediaSize = 64.dp,
            mediaShape = MaterialTheme.shapes.medium,
            lineCount = 3,
        )
    }
}

@Composable
@Preview
private fun PreviewIndexDetailScreen() {
    PreviewColumn(modifier = Modifier.fillMaxSize()) {
        IndexDetailScreen(
            uiState = UiState(
                IndexDetailState(
                    tabs = persistentListOf(
                        ComposeTextTab(IndexCatWebTabType.ALL, Res.string.global_all)
                    )
                )
            ),
            onUiEvent = {},
            onActionEvent = {},
        )
    }
}
