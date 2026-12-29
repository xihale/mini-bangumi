package top.xihale.bangumi.mini.features.community.topic

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.orbitmvi.orbit.compose.collectAsState
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.community_topic_add_reaction
import top.xihale.bangumi.mini.core_resource.resources.community_topic_add_reaction_cd
import top.xihale.bangumi.mini.core_resource.resources.community_topic_group_title
import top.xihale.bangumi.mini.core_resource.resources.community_topic_subject_title
import top.xihale.bangumi.mini.core_resource.resources.ic_action_emoji_emotions
import top.xihale.bangumi.mini.core_resource.resources.topic_title
import top.xihale.bangumi.mini.features.community.CommunityDetailSkeleton
import top.xihale.bangumi.mini.features.community.CommunityDiscussionCommentList
import top.xihale.bangumi.mini.features.community.CommunityDiscussionDetailScaffold
import top.xihale.bangumi.mini.features.community.topic.business.TopicDetailEvent
import top.xihale.bangumi.mini.features.community.topic.business.TopicDetailSideEffect
import top.xihale.bangumi.mini.features.community.topic.business.TopicDetailState
import top.xihale.bangumi.mini.features.community.topic.business.TopicDetailViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.TopicType
import top.xihale.bangumi.mini.shared.core.utils.clickWithoutRipped
import top.xihale.bangumi.mini.shared.ui.kts.rememberRelativeTimeText
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.reaction.ComposeReaction
import top.xihale.bangumi.mini.shared.data.model.response.bgm.topic.ComposeTopicDetail
import top.xihale.bangumi.mini.shared.ui.component.dialog.comment.CommentTarget
import top.xihale.bangumi.mini.shared.ui.component.emoji.PopupReaction
import top.xihale.bangumi.mini.shared.ui.component.emoji.ReactionGroup
import top.xihale.bangumi.mini.shared.ui.component.emoji.rememberPopupReactionState
import top.xihale.bangumi.mini.shared.ui.component.image.StateImage
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.text.BgmLinkedText
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import top.xihale.bangumi.mini.shared.ui.theme.ThinBorderStrokeVariant

private const val CONTENT_TYPE_TOPIC_HEADER = "topic_header"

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
    val titleRes = when (uiState.data.topicType) {
        TopicType.TYPE_GROUP -> Res.string.community_topic_group_title
        TopicType.TYPE_SUBJECT -> Res.string.community_topic_subject_title
        else -> Res.string.topic_title
    }

    CommunityDiscussionDetailScaffold(
        title = stringResource(titleRes),
        shareUrl = uiState.data.shareUrl,
        commentTarget = remember(uiState.data.topicType, uiState.data.topicId) {
            CommentTarget.Topic(uiState.data.topicType, uiState.data.topicId)
        },
        uiState = uiState,
        onNavUp = { onUiEvent(TopicDetailEvent.UI.OnNavUp) },
        onNavScreen = { screen -> onUiEvent(TopicDetailEvent.UI.OnNavScreen(screen)) },
        onRefresh = { loading -> onActionEvent(TopicDetailEvent.Action.OnRefresh(loading)) },
        onAppendComment = { onActionEvent(TopicDetailEvent.Action.OnAppendComment) },
        onDeleteComment = { commentId ->
            onActionEvent(TopicDetailEvent.Action.OnDeleteComment(commentId))
        },
        loadingContent = {
            CommunityDetailSkeleton(
                headerMediaSize = 44.dp,
                headerLineCount = 5,
                sectionTitleWidth = 96.dp,
                commentCount = 6,
            )
        },
    ) { state, onReplyClick, onDeleteClick ->
        TopicDetailContent(
            state = state,
            onUiEvent = onUiEvent,
            onActionEvent = onActionEvent,
            onReplyClick = onReplyClick,
            onDeleteClick = onDeleteClick,
        )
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
    val authorUsername = state.topic.creator.username.ifBlank {
        state.originalPost?.user?.username.orEmpty()
    }
    CommunityDiscussionCommentList(
        comments = state.comments,
        currentUsername = state.currentUsername,
        authorUsername = authorUsername,
        headerKey = CONTENT_TYPE_TOPIC_HEADER,
        onClickReaction = { commentId, reaction ->
            onActionEvent(TopicDetailEvent.Action.OnClickReaction(commentId, reaction))
        },
        onClickUser = remember(onUiEvent) {
            { username: String ->
                onUiEvent(TopicDetailEvent.UI.OnNavScreen(Screen.UserDetail(username)))
            }
        },
        onReplyClick = onReplyClick,
        onDeleteClick = onDeleteClick,
    ) {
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
    val createdTimestamp = if (topic.createdAt > 0L) topic.createdAt else originalPost?.createdAt ?: 0L
    val createdAt = createdTimestamp.rememberRelativeTimeText()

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

            if (originalPost != null) {
                TopicOriginalPostReactionBar(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = ContentMarginHalf),
                    originalPost = originalPost,
                    onClickReaction = onClickReaction,
                )
            }
        }
    }
}

/**
 * 话题主楼贴贴区域，展示已有贴贴列表并提供添加贴贴触发按钮与表情弹窗。
 *
 * @param originalPost 主楼回复节点。
 * @param onClickReaction 点击或新增主楼贴贴回调。
 * @param modifier 外部修饰符。
 */
@Composable
private fun TopicOriginalPostReactionBar(
    originalPost: ComposeReply,
    onClickReaction: (Long, ComposeReaction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val reactionState = rememberPopupReactionState()
    val hasReactions = originalPost.reactions.isNotEmpty()

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        verticalAlignment = Alignment.Top,
    ) {
        if (hasReactions) {
            ReactionGroup(
                modifier = Modifier.weight(1f),
                reactions = originalPost.reactions,
                onClick = { reaction -> onClickReaction(originalPost.id, reaction) },
            )
        }

        Box {
            Surface(
                shape = MaterialTheme.shapes.extraSmall,
                color = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                onClick = { reactionState.show() },
            ) {
                Row(
                    modifier = Modifier
                        .height(30.dp)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        modifier = Modifier.size(16.dp),
                        imageVector = vectorResource(Res.drawable.ic_action_emoji_emotions),
                        contentDescription = stringResource(Res.string.community_topic_add_reaction_cd),
                    )
                    if (!hasReactions) {
                        Text(
                            text = stringResource(Res.string.community_topic_add_reaction),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }

            PopupReaction(
                state = reactionState,
                onClick = { value ->
                    onClickReaction(originalPost.id, ComposeReaction(value = value))
                },
            )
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
