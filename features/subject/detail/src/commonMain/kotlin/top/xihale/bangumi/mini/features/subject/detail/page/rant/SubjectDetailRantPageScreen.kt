package top.xihale.bangumi.mini.features.subject.detail.page.rant

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.paging.PagingData
import top.xihale.bangumi.mini.features.subject.detail.business.SubjectDetailEvent
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.data.model.PreviewComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.reaction.ComposeReaction
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonList
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLazyColumn
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyListState
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import top.xihale.bangumi.mini.shared.ui.view.comment.CommentReplyItem
import kotlinx.coroutines.flow.flowOf

private const val ItemCommentItem = "KeyCommentTip"

@Composable
fun SubjectDetailRantPageRoute(
    subjectId: Long,
    @CollectionType type: Int,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit
) {
    val viewModel = koinSubjectDetailRantViewModel(
        subjectId = subjectId,
        type = type
    )
    val commentPagingItems = viewModel.subjectComments.collectAsLazyPagingItems()

    viewModel.collectBaseSideEffect {

    }

    SubjectDetailRantPageScreen(
        commentPagingItems = commentPagingItems,
        onUiEvent = onUiEvent,
        onActionEvent = viewModel::onEvent
    )
}


@Composable
fun SubjectDetailRantPageScreen(
    commentPagingItems: LazyPagingItems<ComposeReply>,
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
        key = { item, _ -> item.id },
        contentType = { _ -> ItemCommentItem },
        loadLayout = {
            SkeletonList(
                count = 8,
                showDivider = true,
                showMedia = true,
                mediaSize = 40.dp,
                lineCount = 3,
            )
        },
        itemContent = { item, _ ->
            val onClickReaction = remember(item.id, onActionEvent) {
                { reaction: ComposeReaction -> onActionEvent(SubjectDetailRantEvent.OnReactionClick(item, reaction)) }
            }
            CommentReplyItem(
                modifier = Modifier.fillMaxWidth(),
                item = item,
                level = 0,
                isLikeable = true,
                onClickUser = onClickUser,
                onClickReport = onClickReport,
                onClickReaction = onClickReaction,
            )
            HorizontalDivider(thickness = 0.5.dp)
        }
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