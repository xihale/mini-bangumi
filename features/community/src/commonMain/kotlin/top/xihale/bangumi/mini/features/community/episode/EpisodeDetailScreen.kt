package top.xihale.bangumi.mini.features.community.episode

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import org.orbitmvi.orbit.compose.collectAsState
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.community_episode_title
import top.xihale.bangumi.mini.features.community.CommunityDetailSkeleton
import top.xihale.bangumi.mini.features.community.CommunityDiscussionCommentList
import top.xihale.bangumi.mini.features.community.CommunityDiscussionDetailScaffold
import top.xihale.bangumi.mini.features.community.episode.business.EpisodeDetailEvent
import top.xihale.bangumi.mini.features.community.episode.business.EpisodeDetailSideEffect
import top.xihale.bangumi.mini.features.community.episode.business.EpisodeDetailState
import top.xihale.bangumi.mini.features.community.episode.business.EpisodeDetailViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.TopicType
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.ui.component.dialog.comment.CommentTarget
import top.xihale.bangumi.mini.shared.ui.component.image.StateImage
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.text.BgmLinkedText
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import top.xihale.bangumi.mini.shared.ui.theme.ThinBorderStrokeVariant

private const val CONTENT_TYPE_EPISODE_HEADER = "episode_header"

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
    CommunityDiscussionDetailScaffold(
        title = stringResource(Res.string.community_episode_title),
        shareUrl = uiState.data.shareUrl,
        commentTarget = remember(uiState.data.episodeId) {
            CommentTarget.Topic(TopicType.TYPE_EP, uiState.data.episodeId)
        },
        uiState = uiState,
        onNavUp = { onUiEvent(EpisodeDetailEvent.UI.OnNavUp) },
        onNavScreen = { screen -> onUiEvent(EpisodeDetailEvent.UI.OnNavScreen(screen)) },
        onRefresh = { loading -> onActionEvent(EpisodeDetailEvent.Action.OnRefresh(loading)) },
        onAppendComment = { onActionEvent(EpisodeDetailEvent.Action.OnAppendComment) },
        onDeleteComment = { commentId ->
            onActionEvent(EpisodeDetailEvent.Action.OnDeleteComment(commentId))
        },
        loadingContent = {
            CommunityDetailSkeleton(
                headerMediaSize = 44.dp,
                headerLineCount = 4,
                sectionTitleWidth = 96.dp,
                commentCount = 6,
            )
        },
    ) { state, onReplyClick, onDeleteClick ->
        EpisodeDetailContent(
            state = state,
            onUiEvent = onUiEvent,
            onActionEvent = onActionEvent,
            onReplyClick = onReplyClick,
            onDeleteClick = onDeleteClick,
        )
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
    CommunityDiscussionCommentList(
        comments = state.comments,
        currentUsername = state.currentUsername,
        headerKey = CONTENT_TYPE_EPISODE_HEADER,
        onClickReaction = { commentId, reaction ->
            onActionEvent(EpisodeDetailEvent.Action.OnClickReaction(commentId, reaction))
        },
        onClickUser = remember(onUiEvent) {
            { username: String ->
                onUiEvent(EpisodeDetailEvent.UI.OnNavScreen(Screen.UserDetail(username)))
            }
        },
        onReplyClick = onReplyClick,
        onDeleteClick = onDeleteClick,
    ) {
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
