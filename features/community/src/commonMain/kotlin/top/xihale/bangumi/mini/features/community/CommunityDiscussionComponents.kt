package top.xihale.bangumi.mini.features.community

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.community_comment_empty
import top.xihale.bangumi.mini.features.community.common.CommunityCommentControlState
import top.xihale.bangumi.mini.features.community.common.CommunityCommentControlsBar
import top.xihale.bangumi.mini.features.community.common.CommunityFilteredEmptyCommentTip
import top.xihale.bangumi.mini.features.community.common.CommunityFloorJumpDialog
import top.xihale.bangumi.mini.features.community.common.buildCommunityCommentProjection
import top.xihale.bangumi.mini.shared.core.utils.nodesIndexed
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.reaction.ComposeReaction
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonList
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonListItem
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonSectionHeader
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyListState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.view.comment.CommentReplyItem
import top.xihale.bangumi.mini.shared.ui.view.comment.LocalCommentTargetAuthorUsername

private const val CONTENT_TYPE_COMMENT_HEADER = "comment_header"
private const val CONTENT_TYPE_COMMENT_ITEM = "comment_item"
private const val CONTENT_TYPE_COMMENT_EMPTY = "comment_empty"
private const val CONTENT_TYPE_COMMENT_FILTERED_EMPTY = "comment_filtered_empty"
private const val DISCUSSION_HEADER_ITEM_COUNT = 2

/**
 * 社区讨论详情页公共评论列表，包含头部内容槽位、吸顶评论控制栏（排序/筛选/跳楼）、嵌套回复节点及空评论占位提示。
 *
 * 仅在 [authorUsername] 非空时提供 [LocalCommentTargetAuthorUsername]，
 * 从而保留话题页的楼主高亮标识与剧集页的默认行为。
 *
 * @param comments 顶层及嵌套评论树列表。
 * @param currentUsername 当前登录用户名，用于判断评论是否允许删除以及“只看自己”筛选。
 * @param headerKey 头部项在 [LazyColumn] 中的唯一 key 与 contentType。
 * @param onClickReaction 点击评论贴贴回调，参数为评论 ID 与目标表情。
 * @param onClickUser 点击评论作者头像或昵称的回调。
 * @param onReplyClick 点击回复某条评论的回调。
 * @param onDeleteClick 点击删除自己评论的回调。
 * @param modifier 外部修饰符。
 * @param authorUsername 可选楼主用户名；为 `null` 时不覆盖 [LocalCommentTargetAuthorUsername]。
 * @param supportsReactions 当前页面是否支持贴贴反应，决定是否展示“有贴贴”筛选芯片。
 * @param headerContent 列表顶部卡片内容插槽。
 */
@Composable
internal fun CommunityDiscussionCommentList(
    comments: SerializeList<ComposeReply>,
    currentUsername: String,
    headerKey: String,
    onClickReaction: (Long, ComposeReaction) -> Unit,
    onClickUser: (String) -> Unit,
    onReplyClick: (ComposeReply) -> Unit,
    onDeleteClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    authorUsername: String? = null,
    supportsReactions: Boolean = true,
    headerContent: @Composable () -> Unit,
) {
    val totalReplyCount = remember(comments) { comments.countAllReplies() }
    var controlState by remember { mutableStateOf(CommunityCommentControlState()) }
    var showFloorJumpDialog by remember { mutableStateOf(false) }
    var pendingJumpFloor by remember { mutableStateOf<Int?>(null) }
    val listState = rememberScrollUpLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val projection = remember(
        comments,
        controlState,
        authorUsername,
        currentUsername,
        supportsReactions,
    ) {
        buildCommunityCommentProjection(
            comments = comments,
            state = controlState,
            authorUsername = authorUsername,
            currentUsername = currentUsername,
            supportsReactions = supportsReactions,
            headerItemCount = DISCUSSION_HEADER_ITEM_COUNT,
        )
    }

    LaunchedEffect(pendingJumpFloor, projection) {
        val targetFloor = pendingJumpFloor ?: return@LaunchedEffect
        val targetIndex = projection.floorToItemIndex[targetFloor] ?: return@LaunchedEffect
        pendingJumpFloor = null
        listState.animateScrollToItem(targetIndex)
    }

    if (showFloorJumpDialog) {
        CommunityFloorJumpDialog(
            totalFloorCount = projection.totalFloorCount,
            onDismiss = { showFloorJumpDialog = false },
            onConfirmFloor = { floor ->
                showFloorJumpDialog = false
                val targetIndex = projection.floorToItemIndex[floor]
                if (targetIndex != null) {
                    coroutineScope.launch {
                        listState.animateScrollToItem(targetIndex)
                    }
                } else if (floor in 1..projection.totalFloorCount) {
                    controlState = controlState.resetFilter()
                    pendingJumpFloor = floor
                }
            },
        )
    }

    val listContent: @Composable () -> Unit = {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(
                top = ContentMarginHalf,
                bottom = zenContentBottomPadding(),
            ),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf / 2),
        ) {
            item(key = headerKey, contentType = headerKey) {
                headerContent()
            }

            stickyHeader(key = CONTENT_TYPE_COMMENT_HEADER, contentType = CONTENT_TYPE_COMMENT_HEADER) {
                CommunityCommentControlsBar(
                    totalReplyCount = totalReplyCount,
                    controlState = controlState,
                    projection = projection,
                    onToggleSort = { controlState = controlState.toggleSortOrder() },
                    onSelectFilter = { filter -> controlState = controlState.selectFilter(filter) },
                    onOpenFloorJump = { showFloorJumpDialog = true },
                )
            }

            nodesIndexed(
                nodes = projection.visibleComments,
                key = { it.id },
                contentType = { CONTENT_TYPE_COMMENT_ITEM },
            ) { reply, level, _ ->
                val isDeletable = currentUsername.isNotBlank() &&
                    reply.user.username == currentUsername
                CommentReplyItem(
                    modifier = Modifier.fillMaxWidth(),
                    item = reply,
                    level = level,
                    isLikeable = supportsReactions,
                    isDeletable = isDeletable,
                    onClickReaction = { reaction ->
                        onClickReaction(reply.id, reaction)
                    },
                    onClickUser = onClickUser,
                    onClickDelete = { onDeleteClick(reply.id) },
                    onClick = remember(reply, onReplyClick) {
                        { onReplyClick(reply) }
                    },
                )
            }

            if (comments.isEmpty()) {
                item(key = CONTENT_TYPE_COMMENT_EMPTY, contentType = CONTENT_TYPE_COMMENT_EMPTY) {
                    CommunityEmptyCommentTip()
                }
            } else if (projection.visibleComments.isEmpty()) {
                item(
                    key = CONTENT_TYPE_COMMENT_FILTERED_EMPTY,
                    contentType = CONTENT_TYPE_COMMENT_FILTERED_EMPTY,
                ) {
                    CommunityFilteredEmptyCommentTip(
                        onResetFilter = { controlState = controlState.resetFilter() },
                    )
                }
            }
        }
    }

    if (authorUsername != null) {
        CompositionLocalProvider(
            LocalCommentTargetAuthorUsername provides authorUsername,
            content = listContent,
        )
    } else {
        listContent()
    }
}

/**
 * 社区详情页评论区为空时的居中提示文案。
 *
 * @param modifier 外部修饰符。
 */
@Composable
internal fun CommunityEmptyCommentTip(
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = ContentMargin, vertical = ContentMargin * 2),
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
 * 社区详情页参数化静态骨架屏，包含顶部正文占位、评论标题栏与回复列表占位。
 *
 * @param headerMediaSize 头部头像/封面占位尺寸。
 * @param headerLineCount 头部文本占位行数。
 * @param sectionTitleWidth 评论区标题占位宽度。
 * @param commentCount 评论列表占位条数。
 * @param modifier 外部修饰符。
 */
@Composable
internal fun CommunityDetailSkeleton(
    headerMediaSize: Dp,
    headerLineCount: Int,
    sectionTitleWidth: Dp,
    commentCount: Int,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        SkeletonListItem(
            mediaSize = headerMediaSize,
            lineCount = headerLineCount,
            showTrailing = false,
            contentPadding = PaddingValues(horizontal = ContentMargin, vertical = ContentMargin),
        )
        SkeletonSectionHeader(
            titleWidth = sectionTitleWidth,
            titleHeight = 20.dp,
            showTrailing = false,
        )
        SkeletonList(
            count = commentCount,
            showDivider = false,
            mediaSize = 36.dp,
            lineCount = 2,
            showTrailing = true,
        )
    }
}
