package top.xihale.bangumi.mini.features.subject.detail.page.rant

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.PagingData
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.empty_rant_subtitle
import top.xihale.bangumi.mini.core_resource.resources.empty_rant_title
import top.xihale.bangumi.mini.core_resource.resources.ic_action_comment
import top.xihale.bangumi.mini.features.subject.detail.business.SubjectDetailEvent
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.model.PreviewComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.reaction.ComposeReaction
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonList
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLazyColumn
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptyAction
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptySpec
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyListState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import top.xihale.bangumi.mini.shared.ui.view.comment.CommentReplyItem
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenEditorialCard
import kotlinx.coroutines.flow.flowOf

private const val ItemCommentItem = "KeyCommentTip"

@Composable
fun SubjectDetailRantPageRoute(
    subjectId: Long,
    @CollectionType type: Int,
    isActivated: Boolean = true,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit
) {
    if (!isActivated) {
        SubjectDetailRantSkeleton()
        return
    }
    val viewModel = koinSubjectDetailRantViewModel(
        subjectId = subjectId,
        type = type
    )
    val commentPagingItems = viewModel.subjectComments.collectAsLazyPagingItems()
    val pendingReactions by viewModel.pendingReactions.collectAsStateWithLifecycle()

    viewModel.collectBaseSideEffect {

    }

    SubjectDetailRantPageScreen(
        commentPagingItems = commentPagingItems,
        pendingReactions = pendingReactions,
        onUiEvent = onUiEvent,
        onActionEvent = viewModel::onEvent
    )
}


@Composable
fun SubjectDetailRantPageScreen(
    commentPagingItems: LazyPagingItems<ComposeReply>,
    pendingReactions: Map<Long, SerializeList<ComposeReaction>> = emptyMap(),
    onActionEvent: (SubjectDetailRantEvent) -> Unit,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit
) {
    val onClickUser = remember(onUiEvent) {
        { user: String -> onUiEvent(SubjectDetailEvent.UI.OnNavScreen(Screen.UserDetail(user))) }
    }
    val onClickReport = remember { {} }

    StateLazyColumn(
        modifier = Modifier.fillMaxSize(),
        pagingItems = commentPagingItems,
        state = rememberScrollUpLazyListState(),
        userScrollEnabled = true,
        contentPadding = PaddingValues(
            start = ContentMargin,
            end = ContentMargin,
            top = ContentMarginHalf,
            bottom = zenContentBottomPadding(),
        ),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        key = { item, _ -> item.id },
        contentType = { _ -> ItemCommentItem },
        emptySpec = ZenEmptySpec(
            icon = Res.drawable.ic_action_comment,
            titleRes = Res.string.empty_rant_title,
            subtitleRes = Res.string.empty_rant_subtitle,
            primaryAction = ZenEmptyAction.refresh(),
        ),
        loadLayout = { SubjectDetailRantSkeleton() },
        itemContent = { item, _ ->
            val pending = pendingReactions[item.id]
            val displayItem = remember(item, pending) {
                if (pending != null) item.copy(reactions = pending) else item
            }
            val onClickReaction = remember(displayItem.id, displayItem.reactions, onActionEvent) {
                { reaction: ComposeReaction -> onActionEvent(SubjectDetailRantEvent.OnReactionClick(displayItem, reaction)) }
            }
            ZenEditorialCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                CommentReplyItem(
                    modifier = Modifier.fillMaxWidth(),
                    item = displayItem,
                    level = 0,
                    isLikeable = true,
                    onClickUser = onClickUser,
                    onClickReport = onClickReport,
                    onClickReaction = onClickReaction,
                )
            }
        }
    )
}

/**
 * 吐槽墙首屏及未激活 Tab 的静态骨架占位。
 */
@Composable
private fun SubjectDetailRantSkeleton() {
    SkeletonList(
        count = 8,
        showDivider = false,
        showMedia = true,
        mediaSize = 40.dp,
        lineCount = 3,
    )
}


@Composable
@Preview
private fun PreviewSubjectDetailRantPageScreen() {
    PreviewColumn(modifier = Modifier.fillMaxSize()) {
        SubjectDetailRantPageScreen(
            commentPagingItems = flowOf(PagingData.from(listOf(PreviewComposeReply))).collectAsLazyPagingItems(),
            onUiEvent = { },
            onActionEvent = {}
        )
    }
}