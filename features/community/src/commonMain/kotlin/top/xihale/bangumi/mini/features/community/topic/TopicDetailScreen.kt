package top.xihale.bangumi.mini.features.community.topic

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
import androidx.compose.runtime.CompositionLocalProvider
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
import top.xihale.bangumi.mini.core_resource.resources.community_open_in_browser
import top.xihale.bangumi.mini.core_resource.resources.community_topic_group_title
import top.xihale.bangumi.mini.core_resource.resources.community_topic_subject_title
import top.xihale.bangumi.mini.core_resource.resources.global_share
import top.xihale.bangumi.mini.core_resource.resources.ic_action_more_vert
import top.xihale.bangumi.mini.core_resource.resources.ic_action_post_add
import top.xihale.bangumi.mini.core_resource.resources.ic_action_share
import top.xihale.bangumi.mini.core_resource.resources.reply_comment
import top.xihale.bangumi.mini.core_resource.resources.topic_title
import top.xihale.bangumi.mini.features.community.topic.business.TopicDetailEvent
import top.xihale.bangumi.mini.features.community.topic.business.TopicDetailSideEffect
import top.xihale.bangumi.mini.features.community.topic.business.TopicDetailState
import top.xihale.bangumi.mini.features.community.topic.business.TopicDetailViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.TopicType
import top.xihale.bangumi.mini.shared.core.utils.clickWithoutRipped
import top.xihale.bangumi.mini.shared.core.utils.formatAgo
import top.xihale.bangumi.mini.shared.core.utils.nodesIndexed
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.reaction.ComposeReaction
import top.xihale.bangumi.mini.shared.data.model.response.bgm.topic.ComposeTopicDetail
import top.xihale.bangumi.mini.shared.ui.component.action.LocalActionHandler
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.BgmAlertDialog
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.rememberAlertDialogState
import top.xihale.bangumi.mini.shared.ui.component.dialog.comment.CommentDialog
import top.xihale.bangumi.mini.shared.ui.component.dialog.comment.CommentDialogAnchor
import top.xihale.bangumi.mini.shared.ui.component.dialog.comment.CommentTarget
import top.xihale.bangumi.mini.shared.ui.component.emoji.ReactionGroup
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
import top.xihale.bangumi.mini.shared.ui.view.comment.LocalCommentTargetAuthorUsername
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenHeaderScaffold

private const val CONTENT_TYPE_TOPIC_HEADER = "topic_header"
private const val CONTENT_TYPE_COMMENT_HEADER = "comment_header"
private const val CONTENT_TYPE_COMMENT_ITEM = "comment_item"
private const val CONTENT_TYPE_COMMENT_EMPTY = "comment_empty"

/**
 * 小组或条目话题详情页路由入口，绑定 [TopicDetailViewModel] 并处理返回与跳转事件。
 *
 * @param viewModel 话题详情页状态控制器。
 * @param onNavUp 返回上一级回调。
 * @param onNavScreen 跳转目标页面回调。
 */
@Composable
fun TopicDetailRoute(
    viewModel: TopicDetailViewModel,
    onNavUp: () -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    val uiState by viewModel.collectAsState()

    viewModel.collectBaseSideEffect { sideEffect ->
        when (sideEffect) {
            TopicDetailSideEffect.OnNavUp -> onNavUp()
        }
    }

    TopicDetailScreen(
        uiState = uiState,
        onActionEvent = viewModel::onEvent,
        onUiEvent = { event ->
            when (event) {
                TopicDetailEvent.UI.OnNavUp -> onNavUp()
                is TopicDetailEvent.UI.OnNavScreen -> onNavScreen(event.screen)
            }
        },
    )
}

/**
 * 话题详情页主界面。
 *
 * @param uiState 页面状态包装。
 * @param onUiEvent 纯 UI 导航事件回调。
 * @param onActionEvent 业务动作事件回调。
 */
@Composable
private fun TopicDetailScreen(
    uiState: UiState<TopicDetailState>,
    onUiEvent: (TopicDetailEvent.UI) -> Unit,
    onActionEvent: (TopicDetailEvent.Action) -> Unit,
) {
    val actionHandler = LocalActionHandler.current
    var replyTarget by remember { mutableStateOf(ComposeReply.Empty) }
    var pendingDeleteCommentId by remember { mutableStateOf(0L) }
    var menuExpanded by remember { mutableStateOf(false) }

    val commentDialogState = rememberAlertDialogState()
    val deleteDialogState = rememberAlertDialogState()

    CommentDialog(
        dialogState = commentDialogState,
        anchor = remember(uiState.data.topicType, uiState.data.topicId, replyTarget) {
            CommentDialogAnchor(
                target = CommentTarget.Topic(uiState.data.topicType, uiState.data.topicId),
                reply = replyTarget,
            )
        },
        onSendCommentSuccess = {
            replyTarget = ComposeReply.Empty
            onActionEvent(TopicDetailEvent.Action.OnAppendComment)
        },
    )

    BgmAlertDialog(
        state = deleteDialogState,
        title = stringResource(Res.string.community_delete_comment_title),
        text = stringResource(Res.string.community_delete_comment_message),
        onConfirm = {
            if (pendingDeleteCommentId > 0L) {
                onActionEvent(TopicDetailEvent.Action.OnDeleteComment(pendingDeleteCommentId))
            }
            pendingDeleteCommentId = 0L
        },
        onCancel = { pendingDeleteCommentId = 0L },
    )

    val titleRes = when (uiState.data.topicType) {
        TopicType.TYPE_GROUP -> Res.string.community_topic_group_title
        TopicType.TYPE_SUBJECT -> Res.string.community_topic_subject_title
        else -> Res.string.topic_title
    }
    val surfaceColor = MaterialTheme.colorScheme.surface

    ZenHeaderScaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            BgmTopAppBar(
                title = stringResource(titleRes),
                onNavigationClick = { onUiEvent(TopicDetailEvent.UI.OnNavUp) },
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
                onRefresh = { loading -> onActionEvent(TopicDetailEvent.Action.OnRefresh(loading)) },
                loadingContent = { TopicDetailSkeleton() },
            ) { state ->
                TopicDetailContent(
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
 * 话题详情页滚动内容区域，包含主楼卡片、回复计数吸顶栏和嵌套回复列表。
 *
 * @param state 页面业务状态。
 * @param onUiEvent 纯 UI 导航事件回调。
 * @param onActionEvent 业务动作事件回调。
 * @param onReplyClick 点击回复回调。
 * @param onDeleteClick 点击删除回复回调。
 */
@Composable
private fun TopicDetailContent(
    state: TopicDetailState,
    onUiEvent: (TopicDetailEvent.UI) -> Unit,
    onActionEvent: (TopicDetailEvent.Action) -> Unit,
    onReplyClick: (ComposeReply) -> Unit,
    onDeleteClick: (Long) -> Unit,
) {
    val totalReplyCount = remember(state.comments) { state.comments.countAllReplies() }

    CompositionLocalProvider(
        LocalCommentTargetAuthorUsername provides state.topic.creator.username,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = rememberScrollUpLazyListState(),
            contentPadding = PaddingValues(
                top = ContentMarginHalf,
                bottom = zenContentBottomPadding(),
            ),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf / 2),
        ) {
            item(key = CONTENT_TYPE_TOPIC_HEADER, contentType = CONTENT_TYPE_TOPIC_HEADER) {
                TopicHeaderCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
                    topic = state.topic,
                    originalPost = state.originalPost,
                    onClickGroup = { groupName ->
                        onUiEvent(TopicDetailEvent.UI.OnNavScreen(Screen.GroupDetail(groupName)))
                    },
                    onClickSubject = { subjectId ->
                        onUiEvent(TopicDetailEvent.UI.OnNavScreen(Screen.SubjectDetail(subjectId)))
                    },
                    onClickUser = { username ->
                        onUiEvent(TopicDetailEvent.UI.OnNavScreen(Screen.UserDetail(username)))
                    },
                    onClickReaction = { commentId, reaction ->
                        onActionEvent(TopicDetailEvent.Action.OnClickReaction(commentId, reaction))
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
                        onActionEvent(TopicDetailEvent.Action.OnClickReaction(reply.id, reaction))
                    },
                    onClickUser = remember(onUiEvent) {
                        { username: String ->
                            onUiEvent(TopicDetailEvent.UI.OnNavScreen(Screen.UserDetail(username)))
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
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = ContentMargin * 2, horizontal = ContentMargin),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(Res.string.community_comment_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

/**
 * 话题主楼卡片，展示所属小组/条目入口、标题、作者信息、正文以及主楼贴贴表情。
 *
 * @param topic 话题详情数据。
 * @param originalPost 主楼回复节点。
 * @param modifier 外部修饰符。
 * @param onClickGroup 点击所属小组回调。
 * @param onClickSubject 点击所属条目回调。
 * @param onClickUser 点击作者头像或昵称回调。
 * @param onClickReaction 点击主楼贴贴回调。
 */
@Composable
private fun TopicHeaderCard(
    topic: ComposeTopicDetail,
    originalPost: ComposeReply?,
    modifier: Modifier = Modifier,
    onClickGroup: (String) -> Unit,
    onClickSubject: (Long) -> Unit,
    onClickUser: (String) -> Unit,
    onClickReaction: (Long, ComposeReaction) -> Unit,
) {
    val bodyText = originalPost?.content?.ifBlank { topic.summary } ?: topic.summary
    val createdAt = remember(topic.createdAt, originalPost?.createdAt) {
        val ts = if (topic.createdAt > 0L) topic.createdAt else originalPost?.createdAt ?: 0L
        if (ts > 0L) ts.formatAgo() else ""
    }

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
            TopicContextRow(
                topic = topic,
                onClickGroup = onClickGroup,
                onClickSubject = onClickSubject,
            )

            if (topic.title.isNotBlank()) {
                Text(
                    text = topic.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            if (topic.creator.username.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickWithoutRipped { onClickUser(topic.creator.username) },
                    horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StateImage(
                        modifier = Modifier.size(32.dp),
                        model = topic.creator.avatar.displaySmallImage,
                        shape = MaterialTheme.shapes.small,
                        border = ThinBorderStrokeVariant,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = topic.creator.nickname.ifBlank { topic.creator.username },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (createdAt.isNotBlank()) {
                            Text(
                                text = createdAt,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (bodyText.isNotBlank()) {
                BgmLinkedText(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = ContentMarginHalf),
                    text = bodyText,
                    textStyle = MaterialTheme.typography.bodyLarge,
                )
            }

            if (originalPost != null && originalPost.reactions.isNotEmpty()) {
                ReactionGroup(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = ContentMarginHalf),
                    reactions = originalPost.reactions,
                    onClick = { reaction -> onClickReaction(originalPost.id, reaction) },
                )
            }
        }
    }
}

/**
 * 话题所属小组或条目的跳转提示行。
 *
 * @param topic 话题详情数据。
 * @param onClickGroup 点击小组回调。
 * @param onClickSubject 点击条目回调。
 */
@Composable
private fun TopicContextRow(
    topic: ComposeTopicDetail,
    onClickGroup: (String) -> Unit,
    onClickSubject: (Long) -> Unit,
) {
    when {
        topic.group.name.isNotBlank() -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onClickGroup(topic.group.name) },
                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StateImage(
                    modifier = Modifier.size(24.dp),
                    model = topic.group.images.displaySmallImage,
                    shape = MaterialTheme.shapes.extraSmall,
                    border = ThinBorderStrokeVariant,
                )
                Text(
                    modifier = Modifier.weight(1f),
                    text = topic.group.title.ifBlank { topic.group.name },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        topic.subject.id > 0L -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onClickSubject(topic.subject.id) },
                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StateImage(
                    modifier = Modifier.size(28.dp),
                    model = topic.subject.images.displaySmallImage,
                    shape = MaterialTheme.shapes.extraSmall,
                    border = ThinBorderStrokeVariant,
                )
                Text(
                    modifier = Modifier.weight(1f),
                    text = topic.subject.displayName,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * 话题详情页静态骨架屏占位。
 */
@Composable
private fun TopicDetailSkeleton() {
    Column(modifier = Modifier.fillMaxSize()) {
        SkeletonListItem(
            mediaSize = 44.dp,
            lineCount = 5,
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
private fun PreviewTopicDetailScreen() {
    PreviewColumn(modifier = Modifier.fillMaxSize()) {
        TopicDetailScreen(
            uiState = UiState(
                data = TopicDetailState(
                    topicId = 1L,
                    topicType = TopicType.TYPE_GROUP,
                    topic = ComposeTopicDetail(
                        id = 1L,
                        title = "示例小组话题标题",
                        summary = "这是一段示例话题正文。",
                    ),
                ),
            ),
            onUiEvent = {},
            onActionEvent = {},
        )
    }
}
