package top.xihale.bangumi.mini.features.community.episode

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.orbitmvi.orbit.compose.collectAsState
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.community_comment_count
import top.xihale.bangumi.mini.core_resource.resources.community_comment_empty
import top.xihale.bangumi.mini.core_resource.resources.community_delete_comment_message
import top.xihale.bangumi.mini.core_resource.resources.community_delete_comment_title
import top.xihale.bangumi.mini.core_resource.resources.community_episode_title
import top.xihale.bangumi.mini.core_resource.resources.community_open_in_browser
import top.xihale.bangumi.mini.core_resource.resources.global_share
import top.xihale.bangumi.mini.core_resource.resources.ic_action_more_vert
import top.xihale.bangumi.mini.core_resource.resources.ic_action_post_add
import top.xihale.bangumi.mini.core_resource.resources.ic_action_share
import top.xihale.bangumi.mini.core_resource.resources.reply_comment
import top.xihale.bangumi.mini.features.community.episode.business.EpisodeDetailEvent
import top.xihale.bangumi.mini.features.community.episode.business.EpisodeDetailSideEffect
import top.xihale.bangumi.mini.features.community.episode.business.EpisodeDetailState
import top.xihale.bangumi.mini.features.community.episode.business.EpisodeDetailViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.TopicType
import top.xihale.bangumi.mini.shared.core.utils.nodesIndexed
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.ui.component.action.LocalActionHandler
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.BgmAlertDialog
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.rememberAlertDialogState
import top.xihale.bangumi.mini.shared.ui.component.dialog.comment.CommentDialog
import top.xihale.bangumi.mini.shared.ui.component.dialog.comment.CommentDialogAnchor
import top.xihale.bangumi.mini.shared.ui.component.dialog.comment.CommentTarget
import top.xihale.bangumi.mini.shared.ui.component.image.StateImage
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonList
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonListItem
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonSectionHeader
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.scroll.LocalZenChromeState
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyListState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.component.text.BgmLinkedText
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import top.xihale.bangumi.mini.shared.ui.theme.ThinBorderStrokeVariant
import top.xihale.bangumi.mini.shared.ui.view.comment.CommentReplyItem
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenHeaderScaffold

private const val CONTENT_TYPE_EPISODE_HEADER = "episode_header"
private const val CONTENT_TYPE_COMMENT_HEADER = "comment_header"
private const val CONTENT_TYPE_COMMENT_ITEM = "comment_item"
private const val CONTENT_TYPE_COMMENT_EMPTY = "comment_empty"

/**
 * 剧集讨论详情页路由入口，绑定 [EpisodeDetailViewModel] 并处理返回与页面跳转事件。
 *
 * @param viewModel 剧集讨论详情页状态控制器。
 * @param onNavUp 返回上一级回调。
 * @param onNavScreen 跳转目标页面回调。
 */
@Composable
fun EpisodeDetailRoute(
    viewModel: EpisodeDetailViewModel,
    onNavUp: () -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    val uiState by viewModel.collectAsState()

    viewModel.collectBaseSideEffect { sideEffect ->
        when (sideEffect) {
            EpisodeDetailSideEffect.OnNavUp -> onNavUp()
        }
    }

    EpisodeDetailScreen(
        uiState = uiState,
        onActionEvent = viewModel::onEvent,
        onUiEvent = { event ->
            when (event) {
                EpisodeDetailEvent.UI.OnNavUp -> onNavUp()
                is EpisodeDetailEvent.UI.OnNavScreen -> onNavScreen(event.screen)
            }
        },
    )
}

/**
 * 剧集讨论详情页主界面。
 *
 * @param uiState 页面状态包装。
 * @param onUiEvent 纯 UI 导航事件回调。
 * @param onActionEvent 业务动作事件回调。
 */
@Composable
private fun EpisodeDetailScreen(
    uiState: UiState<EpisodeDetailState>,
    onUiEvent: (EpisodeDetailEvent.UI) -> Unit,
    onActionEvent: (EpisodeDetailEvent.Action) -> Unit,
) {
    val actionHandler = LocalActionHandler.current
    var replyTarget by remember { mutableStateOf(ComposeReply.Empty) }
    var pendingDeleteCommentId by remember { mutableStateOf(0L) }
    var menuExpanded by remember { mutableStateOf(false) }

    val commentDialogState = rememberAlertDialogState()
    val deleteDialogState = rememberAlertDialogState()

    CommentDialog(
        dialogState = commentDialogState,
        anchor = remember(uiState.data.episodeId, replyTarget) {
            CommentDialogAnchor(
                target = CommentTarget.Topic(TopicType.TYPE_EP, uiState.data.episodeId),
                reply = replyTarget,
            )
        },
        onSendCommentSuccess = {
            replyTarget = ComposeReply.Empty
            onActionEvent(EpisodeDetailEvent.Action.OnAppendComment)
        },
    )

    BgmAlertDialog(
        state = deleteDialogState,
        title = stringResource(Res.string.community_delete_comment_title),
        text = stringResource(Res.string.community_delete_comment_message),
        onConfirm = {
            if (pendingDeleteCommentId > 0L) {
                onActionEvent(EpisodeDetailEvent.Action.OnDeleteComment(pendingDeleteCommentId))
            }
            pendingDeleteCommentId = 0L
        },
        onCancel = { pendingDeleteCommentId = 0L },
    )

    val surfaceColor = MaterialTheme.colorScheme.surface
    ZenHeaderScaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            BgmTopAppBar(
                title = stringResource(Res.string.community_episode_title),
                onNavigationClick = { onUiEvent(EpisodeDetailEvent.UI.OnNavUp) },
                actions = {
                    IconButton(onClick = { actionHandler.shareContent(uiState.data.shareUrl) }) {
                        Icon(
                            imageVector = vectorResource(Res.drawable.ic_action_share),
                            contentDescription = stringResource(Res.string.global_share),
                        )
                    }
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(
                                imageVector = vectorResource(Res.drawable.ic_action_more_vert),
                                contentDescription = null,
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.community_open_in_browser)) },
                                onClick = {
                                    menuExpanded = false
                                    actionHandler.openInBrowser(uiState.data.shareUrl)
                                },
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            val zenChromeState = LocalZenChromeState.current
            FloatingActionButton(
                modifier = Modifier
                    .padding(bottom = zenContentBottomPadding(extra = ContentMarginHalf))
                    .graphicsLayer {
                        val progress = zenChromeState?.collapseFraction?.coerceIn(0f, 1f) ?: 0f
                        translationY = progress * 48.dp.toPx()
                        alpha = (1f - progress * 1.15f).coerceIn(0f, 1f)
                    },
                shape = MaterialTheme.shapes.small,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                onClick = {
                    replyTarget = ComposeReply.Empty
                    commentDialogState.show()
                },
            ) {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_action_post_add),
                    contentDescription = stringResource(Res.string.reply_comment),
                )
            }
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            StateLayout(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                uiState = uiState,
                onRefresh = { loading -> onActionEvent(EpisodeDetailEvent.Action.OnRefresh(loading)) },
                loadingContent = { EpisodeDetailSkeleton() },
            ) { state ->
                EpisodeDetailContent(
                    state = state,
                    onUiEvent = onUiEvent,
                    onActionEvent = onActionEvent,
                    onReplyClick = { reply ->
                        replyTarget = reply
                        commentDialogState.show()
                    },
                    onDeleteClick = { commentId ->
                        pendingDeleteCommentId = commentId
                        deleteDialogState.show()
                    },
                )
            }

            val zenChromeState = LocalZenChromeState.current
            if (zenChromeState != null) {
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
                                val fraction = zenChromeState.collapseFraction.coerceIn(0f, 1f)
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
                                val fraction = zenChromeState.collapseFraction.coerceIn(0f, 1f)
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
}

/**
 * 剧集讨论详情页滚动内容区域，包含剧集头部卡片、回复计数吸顶栏和嵌套评论列表。
 *
 * @param state 页面业务状态。
 * @param onUiEvent 纯 UI 导航事件回调。
 * @param onActionEvent 业务动作事件回调。
 * @param onReplyClick 点击评论回复回调。
 * @param onDeleteClick 点击删除评论回调。
 */
@Composable
private fun EpisodeDetailContent(
    state: EpisodeDetailState,
    onUiEvent: (EpisodeDetailEvent.UI) -> Unit,
    onActionEvent: (EpisodeDetailEvent.Action) -> Unit,
    onReplyClick: (ComposeReply) -> Unit,
    onDeleteClick: (Long) -> Unit,
) {
    val totalReplyCount = remember(state.comments) { state.comments.countAllReplies() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = rememberScrollUpLazyListState(),
        contentPadding = PaddingValues(
            top = ContentMarginHalf,
            bottom = zenContentBottomPadding(),
        ),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf / 2),
    ) {
        item(key = CONTENT_TYPE_EPISODE_HEADER, contentType = CONTENT_TYPE_EPISODE_HEADER) {
            EpisodeHeaderCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
                episode = state.episode,
                onClickSubject = { subjectId ->
                    onUiEvent(EpisodeDetailEvent.UI.OnNavScreen(Screen.SubjectDetail(subjectId)))
                },
            )
        }

        stickyHeader(key = CONTENT_TYPE_COMMENT_HEADER, contentType = CONTENT_TYPE_COMMENT_HEADER) {
            Text(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
                text = stringResource(Res.string.community_comment_count, totalReplyCount),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        nodesIndexed(
            nodes = state.comments,
            key = { it.id },
            contentType = { CONTENT_TYPE_COMMENT_ITEM },
        ) { reply, level, _ ->
            val isDeletable = state.currentUsername.isNotBlank() &&
                reply.user.username == state.currentUsername
            CommentReplyItem(
                modifier = Modifier.fillMaxWidth(),
                item = reply,
                level = level,
                isLikeable = true,
                isDeletable = isDeletable,
                onClickReaction = { reaction ->
                    onActionEvent(EpisodeDetailEvent.Action.OnClickReaction(reply.id, reaction))
                },
                onClickUser = remember(onUiEvent) {
                    { username: String ->
                        onUiEvent(EpisodeDetailEvent.UI.OnNavScreen(Screen.UserDetail(username)))
                    }
                },
                onClickDelete = { onDeleteClick(reply.id) },
                onClick = remember(reply, onReplyClick) {
                    { onReplyClick(reply) }
                },
            )
        }

        if (state.comments.isEmpty()) {
            item(key = CONTENT_TYPE_COMMENT_EMPTY, contentType = CONTENT_TYPE_COMMENT_EMPTY) {
                CommunityEmptyCommentTip(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = ContentMargin * 2, horizontal = ContentMargin),
                )
            }
        }
    }
}

/**
 * 剧集信息头部卡片，展示所属条目入口、剧集标题、首播与时长以及剧集简介。
 *
 * @param episode 剧集数据。
 * @param modifier 外部修饰符。
 * @param onClickSubject 点击所属条目跳转回调。
 */
@Composable
private fun EpisodeHeaderCard(
    episode: ComposeEpisode,
    modifier: Modifier = Modifier,
    onClickSubject: (Long) -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(ContentMargin),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            if (episode.subject.id > 0L) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onClickSubject(episode.subject.id) },
                    horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StateImage(
                        modifier = Modifier.size(36.dp),
                        model = episode.subject.images.displaySmallImage,
                        shape = MaterialTheme.shapes.small,
                        border = ThinBorderStrokeVariant,
                    )
                    Text(
                        modifier = Modifier.weight(1f),
                        text = episode.subject.displayName,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Text(
                text = episode.displayTitle,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Text(
                text = episode.rememberDisplaySubtitle(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (episode.description.isNotBlank()) {
                BgmLinkedText(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = ContentMarginHalf),
                    text = episode.description,
                    textStyle = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

/**
 * 评论区为空时的居中提示文案。
 *
 * @param modifier 外部修饰符。
 */
@Composable
private fun CommunityEmptyCommentTip(
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(Res.string.community_comment_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * 剧集讨论详情页静态骨架屏占位。
 */
@Composable
private fun EpisodeDetailSkeleton() {
    Column(modifier = Modifier.fillMaxSize()) {
        SkeletonListItem(
            mediaSize = 44.dp,
            lineCount = 4,
            showTrailing = false,
            contentPadding = PaddingValues(horizontal = ContentMargin, vertical = ContentMargin),
        )
        SkeletonSectionHeader(
            titleWidth = 96.dp,
            titleHeight = 20.dp,
            showTrailing = false,
        )
        SkeletonList(
            count = 6,
            showDivider = false,
            mediaSize = 36.dp,
            lineCount = 2,
            showTrailing = true,
        )
    }
}

private fun List<ComposeReply>.countAllReplies(): Int {
    var count = 0
    for (reply in this) {
        count += 1 + reply.replies.countAllReplies()
    }
    return count
}

@Preview
@Composable
private fun PreviewEpisodeDetailScreen() {
    PreviewColumn(modifier = Modifier.fillMaxSize()) {
        EpisodeDetailScreen(
            uiState = UiState(
                data = EpisodeDetailState(
                    episodeId = 1L,
                    episode = ComposeEpisode(
                        id = 1L,
                        sortOrder = 1.0,
                        chineseName = "示例剧集",
                        duration = "24m",
                        airdate = "2026-01-01",
                    ),
                ),
            ),
            onUiEvent = {},
            onActionEvent = {},
        )
    }
}
