package com.xiaoyv.bangumi.features.index.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.xiaoyv.bangumi.core_resource.resources.Res
import com.xiaoyv.bangumi.core_resource.resources.global_all
import com.xiaoyv.bangumi.core_resource.resources.global_bookmark
import com.xiaoyv.bangumi.core_resource.resources.global_loading
import com.xiaoyv.bangumi.core_resource.resources.ic_action_bookmark_add
import com.xiaoyv.bangumi.core_resource.resources.ic_action_bookmark_added
import com.xiaoyv.bangumi.core_resource.resources.ic_action_post_add
import com.xiaoyv.bangumi.core_resource.resources.index_comment_add
import com.xiaoyv.bangumi.core_resource.resources.index_detail_collect_suffix
import com.xiaoyv.bangumi.core_resource.resources.index_detail_created_label
import com.xiaoyv.bangumi.core_resource.resources.index_detail_delete_confirm
import com.xiaoyv.bangumi.core_resource.resources.index_detail_delete_title
import com.xiaoyv.bangumi.core_resource.resources.index_detail_desc_collapse
import com.xiaoyv.bangumi.core_resource.resources.index_detail_desc_expand
import com.xiaoyv.bangumi.core_resource.resources.index_detail_fav_suffix
import com.xiaoyv.bangumi.core_resource.resources.index_detail_private_badge
import com.xiaoyv.bangumi.core_resource.resources.index_detail_updated_label
import com.xiaoyv.bangumi.core_resource.resources.index_edit_title
import com.xiaoyv.bangumi.features.index.detail.business.IndexDetailEvent
import com.xiaoyv.bangumi.features.index.detail.business.IndexDetailSideEffect
import com.xiaoyv.bangumi.features.index.detail.business.IndexDetailState
import com.xiaoyv.bangumi.features.index.detail.business.IndexDetailViewModel
import com.xiaoyv.bangumi.features.index.detail.page.IndexDetailPageScreen
import com.xiaoyv.bangumi.shared.core.mvi.UiState
import com.xiaoyv.bangumi.shared.core.types.ButtonType
import com.xiaoyv.bangumi.shared.core.types.IndexCatWebTabType
import com.xiaoyv.bangumi.shared.core.types.TopicType
import com.xiaoyv.bangumi.shared.core.utils.formatDate
import com.xiaoyv.bangumi.shared.core.utils.nodesIndexed
import com.xiaoyv.bangumi.shared.data.model.request.list.index.ListIndexRelatedParam
import com.xiaoyv.bangumi.shared.data.model.response.bgm.ComposeReply
import com.xiaoyv.bangumi.shared.data.model.response.bgm.index.ComposeIndex
import com.xiaoyv.bangumi.shared.ui.component.action.LocalActionHandler
import com.xiaoyv.bangumi.shared.ui.component.bar.BgmTopAppBar
import com.xiaoyv.bangumi.shared.ui.component.chip.DropMenuActionButton
import com.xiaoyv.bangumi.shared.ui.component.dialog.alert.BgmAlertDialog
import com.xiaoyv.bangumi.shared.ui.component.dialog.alert.rememberAlertDialogState
import com.xiaoyv.bangumi.shared.ui.component.dialog.comment.CommentDialog
import com.xiaoyv.bangumi.shared.ui.component.dialog.comment.CommentDialogAnchor
import com.xiaoyv.bangumi.shared.ui.component.dialog.comment.CommentTarget
import com.xiaoyv.bangumi.shared.ui.component.divider.BgmHorizontalDivider
import com.xiaoyv.bangumi.shared.ui.component.image.ImageColorState
import com.xiaoyv.bangumi.shared.ui.component.image.StateImage
import com.xiaoyv.bangumi.shared.ui.component.image.rememberImageColorState
import com.xiaoyv.bangumi.shared.ui.component.layout.BgmCollapsingScaffold
import com.xiaoyv.bangumi.shared.ui.component.layout.rememberCollapsingScaffoldState
import com.xiaoyv.bangumi.shared.ui.component.layout.state.CommentNoDataTip
import com.xiaoyv.bangumi.shared.ui.component.layout.state.StateEmptyLayout
import com.xiaoyv.bangumi.shared.ui.component.layout.state.StateLayout
import com.xiaoyv.bangumi.shared.ui.component.navigation.Screen
import com.xiaoyv.bangumi.shared.ui.component.pager.BgmTabHorizontalPager
import com.xiaoyv.bangumi.shared.ui.component.pager.rememberPagerState
import com.xiaoyv.bangumi.shared.ui.component.scroll.rememberScrollUpLazyListState
import com.xiaoyv.bangumi.shared.ui.component.tab.ComposeTextTab
import com.xiaoyv.bangumi.shared.ui.component.tab.rememberButtonTypeMenu
import com.xiaoyv.bangumi.shared.ui.component.text.StarColor
import com.xiaoyv.bangumi.shared.ui.kts.collectBaseSideEffect
import com.xiaoyv.bangumi.shared.ui.platform.component.image.BlurImage
import com.xiaoyv.bangumi.shared.ui.theme.ContentMargin
import com.xiaoyv.bangumi.shared.ui.theme.ContentMarginHalf
import com.xiaoyv.bangumi.shared.ui.theme.PreviewColumn
import com.xiaoyv.bangumi.shared.ui.view.comment.CommentReplyItem
import com.xiaoyv.bangumi.shared.ui.view.comment.LocalCommentTargetAuthorUsername
import com.xiaoyv.bangumi.shared.ui.view.index.IndexEditDialog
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

    viewModel.collectBaseSideEffect { effect ->
        when (effect) {
            IndexDetailSideEffect.OnNavUp -> onNavUp()
        }
    }

    IndexDetailScreen(
        uiState = baseState,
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
    onUiEvent: (IndexDetailEvent.UI) -> Unit,
    onActionEvent: (IndexDetailEvent.Action) -> Unit,
) {
    val imageColorState = rememberImageColorState()
    val collapsingState = rememberCollapsingScaffoldState()
    val pagerState = rememberPagerState { uiState.data.tabs.size }
    val commentDialogState = rememberAlertDialogState()
    val deleteDialogState = rememberAlertDialogState()
    var showEditDialog by remember { mutableStateOf(false) }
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
            onDismiss = { showEditDialog = false },
            onConfirm = { title, desc, isPrivate ->
                showEditDialog = false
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

    Box(modifier = Modifier.fillMaxSize()) {
        BgmCollapsingScaffold(
            modifier = Modifier.fillMaxSize(),
            collapsingState = collapsingState,
            topBar = { progressProvider ->
                val progress = progressProvider()
                val iconColor = androidx.compose.ui.graphics.lerp(
                    imageColorState.contentColor,
                    MaterialTheme.colorScheme.onSurface,
                    progress
                )
                BgmTopAppBar(
                    title = uiState.data.index.title,
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = progress),
                        titleContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = progress),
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
                                    tint = if (uiState.data.index.isBookmarked) StarColor else LocalContentColor.current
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
                                    ButtonType.Edit -> showEditDialog = true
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
                    onUiEvent = onUiEvent,
                )
            }
        ) { _ ->
            StateLayout(
                modifier = Modifier.fillMaxSize(),
                onRefresh = { loading -> onActionEvent(IndexDetailEvent.Action.OnRefresh(loading)) },
                uiState = uiState,
            ) { state ->
                IndexDetailScreenContent(
                    state = state,
                    pagerState = pagerState,
                    onUiEvent = onUiEvent,
                    onActionEvent = onActionEvent,
                    onReplyClick = { reply ->
                        replyTarget = reply
                        commentDialogState.show()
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
                onClick = {
                    replyTarget = ComposeReply.Empty
                    commentDialogState.show()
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
                        StateImage(
                            modifier = Modifier
                                .size(64.dp)
                                .clickable(enabled = state.index.creator.username.isNotBlank()) {
                                    onUiEvent(
                                        IndexDetailEvent.UI.OnNavScreen(
                                            Screen.UserDetail(state.index.creator.username)
                                        )
                                    )
                                }
                                .border(2.dp, MaterialTheme.colorScheme.surface, MaterialTheme.shapes.small),
                            model = state.index.creator.avatar.displayMediumImage,
                            shape = MaterialTheme.shapes.small,
                        )
                    },
                    headlineContent = {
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
                                Text(
                                    modifier = Modifier
                                        .background(
                                            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f),
                                            shape = MaterialTheme.shapes.small,
                                        )
                                        .padding(horizontal = ContentMarginHalf, vertical = 2.dp),
                                    text = stringResource(Res.string.index_detail_private_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    },
                    supportingContent = {
                        Column {
                            Text(
                                modifier = Modifier.padding(vertical = ContentMarginHalf),
                                text = if (state.index == ComposeIndex.Empty) "\u3000" else buildString {
                                    append(stringResource(Res.string.index_detail_collect_suffix, state.index.total))
                                    append("\u3000")
                                    append(stringResource(Res.string.index_detail_fav_suffix, state.index.collects))
                                }
                            )
                            Text(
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
        StateEmptyLayout(
            onRefresh = { onActionEvent(IndexDetailEvent.Action.OnRefresh(true)) }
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
            contentPadding = PaddingValues(bottom = 88.dp),
        ) {
            nodesIndexed(
                nodes = state.replies,
                key = { it.id },
                contentType = { CONTENT_TYPE_INDEX_COMMENT_ITEM },
            ) { reply, level, index ->
                if (index > 0 && reply.relatedID == 0L) {
                    BgmHorizontalDivider(
                        modifier = Modifier.padding(start = if (level == 0) 0.dp else 76.dp),
                    )
                }

                CommentReplyItem(
                    modifier = Modifier.fillMaxWidth(),
                    item = reply,
                    level = level,
                    onClickUser = { username ->
                        if (username.isNotBlank()) {
                            onUiEvent(IndexDetailEvent.UI.OnNavScreen(Screen.UserDetail(username)))
                        }
                    },
                    onClickReport = { },
                    onClick = { onReplyClick(reply) },
                )
            }

            item(key = CONTENT_TYPE_INDEX_COMMENT_END, contentType = CONTENT_TYPE_INDEX_COMMENT_END) {
                CommentNoDataTip(isEmpty = state.replies.isEmpty())
            }
        }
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
