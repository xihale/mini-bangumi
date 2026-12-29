package top.xihale.bangumi.mini.features.community.blog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.orbitmvi.orbit.compose.collectAsState
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.blog_title
import top.xihale.bangumi.mini.core_resource.resources.community_blog_related_subjects
import top.xihale.bangumi.mini.features.community.CommunityDetailSkeleton
import top.xihale.bangumi.mini.features.community.CommunityDiscussionDetailScaffold
import top.xihale.bangumi.mini.features.community.CommunityEmptyCommentTip
import top.xihale.bangumi.mini.features.community.common.CommunityCommentControlState
import top.xihale.bangumi.mini.features.community.common.CommunityCommentControlsBar
import top.xihale.bangumi.mini.features.community.common.CommunityFilteredEmptyCommentTip
import top.xihale.bangumi.mini.features.community.common.CommunityFloorJumpDialog
import top.xihale.bangumi.mini.features.community.common.buildCommunityCommentProjection
import top.xihale.bangumi.mini.features.community.countAllReplies
import top.xihale.bangumi.mini.features.community.blog.business.BlogDetailEvent
import top.xihale.bangumi.mini.features.community.blog.business.BlogDetailSideEffect
import top.xihale.bangumi.mini.features.community.blog.business.BlogDetailState
import top.xihale.bangumi.mini.features.community.blog.business.BlogDetailViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.TopicType
import top.xihale.bangumi.mini.shared.core.utils.clickWithoutRipped
import top.xihale.bangumi.mini.shared.ui.kts.rememberRelativeTimeText
import top.xihale.bangumi.mini.shared.core.utils.nodesIndexed
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeBlogEntry
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import top.xihale.bangumi.mini.shared.ui.component.dialog.comment.CommentTarget
import top.xihale.bangumi.mini.shared.ui.component.divider.BgmHorizontalDivider
import top.xihale.bangumi.mini.shared.ui.component.image.StateImage
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyListState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.component.text.BgmLinkedText
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.ThinBorderStrokeVariant
import top.xihale.bangumi.mini.shared.ui.view.comment.CommentReplyItem
import top.xihale.bangumi.mini.shared.ui.view.comment.LocalCommentTargetAuthorUsername
import top.xihale.bangumi.mini.shared.ui.view.subject.SubjectLineItem

private const val CONTENT_TYPE_BLOG_HEADER = "blog_header"
private const val CONTENT_TYPE_BLOG_BODY = "blog_body"
private const val CONTENT_TYPE_RELATED_HEADER = "related_header"
private const val CONTENT_TYPE_RELATED_ITEM = "related_item"
private const val CONTENT_TYPE_COMMENT_HEADER = "comment_header"
private const val CONTENT_TYPE_COMMENT_ITEM = "comment_item"
private const val CONTENT_TYPE_COMMENT_EMPTY = "comment_empty"
private const val CONTENT_TYPE_COMMENT_FILTERED_EMPTY = "comment_filtered_empty"

private const val KEY_BLOG_HEADER = "blog_header"
private const val KEY_BLOG_BODY = "blog_body"
private const val KEY_RELATED_HEADER = "related_header"
private const val KEY_COMMENT_HEADER = "comment_header"
private const val KEY_COMMENT_EMPTY = "comment_empty"
private const val KEY_COMMENT_FILTERED_EMPTY = "comment_filtered_empty"

/**
 * 日志详情页路由入口，绑定 [BlogDetailViewModel] 并处理返回与跨页跳转事件。
 *
 * @param viewModel 日志详情状态控制器。
 * @param onNavUp 返回上一级页面回调。
 * @param onNavScreen 跳转目标页面回调。
 */
@Composable
fun BlogDetailRoute(
    viewModel: BlogDetailViewModel,
    onNavUp: () -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    val uiState by viewModel.collectAsState()

    viewModel.collectBaseSideEffect { sideEffect ->
        when (sideEffect) {
            BlogDetailSideEffect.OnNavUp -> onNavUp()
        }
    }

    BlogDetailScreen(
        uiState = uiState,
        onActionEvent = viewModel::onEvent,
        onUiEvent = { event ->
            when (event) {
                BlogDetailEvent.UI.OnNavUp -> onNavUp()
                is BlogDetailEvent.UI.OnNavScreen -> onNavScreen(event.screen)
            }
        },
    )
}

@Composable
private fun BlogDetailScreen(
    uiState: UiState<BlogDetailState>,
    onUiEvent: (BlogDetailEvent.UI) -> Unit,
    onActionEvent: (BlogDetailEvent.Action) -> Unit,
) {
    CommunityDiscussionDetailScaffold(
        title = stringResource(Res.string.blog_title),
        shareUrl = uiState.data.shareUrl,
        commentTarget = remember(uiState.data.activeBlogId) {
            CommentTarget.Topic(TopicType.TYPE_BLOG, uiState.data.activeBlogId)
        },
        uiState = uiState,
        onNavUp = { onUiEvent(BlogDetailEvent.UI.OnNavUp) },
        onRefresh = { loading -> onActionEvent(BlogDetailEvent.Action.OnRefresh(loading)) },
        onAppendComment = { onActionEvent(BlogDetailEvent.Action.OnAppendComment) },
        onDeleteComment = { commentId ->
            onActionEvent(BlogDetailEvent.Action.OnDeleteComment(commentId))
        },
        enablePullRefresh = true,
        loadingContent = {
            CommunityDetailSkeleton(
                headerMediaSize = 40.dp,
                headerLineCount = 5,
                sectionTitleWidth = 88.dp,
                commentCount = 5,
            )
        },
    ) { state, onReplyClick, onDeleteClick ->
        BlogDetailContent(
            state = state,
            onUiEvent = onUiEvent,
            onReplyClick = onReplyClick,
            onDeleteClick = onDeleteClick,
        )
    }
}

@Composable
private fun BlogDetailContent(
    state: BlogDetailState,
    onUiEvent: (BlogDetailEvent.UI) -> Unit,
    onReplyClick: (ComposeReply) -> Unit,
    onDeleteClick: (Long) -> Unit,
) {
    var controlState by remember { mutableStateOf(CommunityCommentControlState()) }
    var showFloorJumpDialog by remember { mutableStateOf(false) }
    var pendingJumpFloor by remember { mutableStateOf<Int?>(null) }
    val listState = rememberScrollUpLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val headerItemCount = remember(state.relatedSubjects.size) {
        3 + if (state.relatedSubjects.isNotEmpty()) 1 + state.relatedSubjects.size else 0
    }
    val totalReplyCount = remember(state.blog.replies, state.replies) {
        state.blog.replies.coerceAtLeast(state.replies.countAllReplies())
    }
    val projection = remember(
        state.replies,
        controlState,
        state.blog.user.username,
        state.currentUsername,
        headerItemCount,
    ) {
        buildCommunityCommentProjection(
            comments = state.replies,
            state = controlState,
            authorUsername = state.blog.user.username,
            currentUsername = state.currentUsername,
            supportsReactions = false,
            headerItemCount = headerItemCount,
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

    CompositionLocalProvider(LocalCommentTargetAuthorUsername provides state.blog.user.username) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(
                top = ContentMarginHalf,
                bottom = zenContentBottomPadding(),
            ),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            item(key = KEY_BLOG_HEADER, contentType = CONTENT_TYPE_BLOG_HEADER) {
                BlogHeaderSection(
                    blog = state.blog,
                    onClickUser = { username ->
                        if (username.isNotBlank()) {
                            onUiEvent(BlogDetailEvent.UI.OnNavScreen(Screen.UserDetail(username)))
                        }
                    },
                )
            }

            item(key = KEY_BLOG_BODY, contentType = CONTENT_TYPE_BLOG_BODY) {
                BlogBodySection(blog = state.blog)
            }

            if (state.relatedSubjects.isNotEmpty()) {
                item(key = KEY_RELATED_HEADER, contentType = CONTENT_TYPE_RELATED_HEADER) {
                    BlogRelatedSubjectsHeader()
                }

                items(
                    items = state.relatedSubjects,
                    key = { subject -> "related_${subject.id}" },
                    contentType = { CONTENT_TYPE_RELATED_ITEM },
                ) { subject ->
                    BlogRelatedSubjectRow(
                        subject = subject,
                        onClick = {
                            onUiEvent(BlogDetailEvent.UI.OnNavScreen(Screen.SubjectDetail(subject.id)))
                        },
                    )
                }
            }

            stickyHeader(key = KEY_COMMENT_HEADER, contentType = CONTENT_TYPE_COMMENT_HEADER) {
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
                key = { reply -> reply.id },
                contentType = { CONTENT_TYPE_COMMENT_ITEM },
            ) { reply, level, _ ->
                val isDeletable = state.currentUsername.isNotBlank() &&
                    reply.user.username == state.currentUsername
                CommentReplyItem(
                    modifier = Modifier.fillMaxWidth(),
                    item = reply,
                    level = level,
                    isLikeable = false,
                    isDeletable = isDeletable,
                    onClickUser = remember(onUiEvent) {
                        { username: String ->
                            onUiEvent(BlogDetailEvent.UI.OnNavScreen(Screen.UserDetail(username)))
                        }
                    },
                    onClickDelete = remember(reply.id, onDeleteClick) {
                        { onDeleteClick(reply.id) }
                    },
                    onClick = remember(reply, onReplyClick) {
                        { onReplyClick(reply) }
                    },
                )
            }

            if (state.replies.isEmpty()) {
                item(key = KEY_COMMENT_EMPTY, contentType = CONTENT_TYPE_COMMENT_EMPTY) {
                    CommunityEmptyCommentTip()
                }
            } else if (projection.visibleComments.isEmpty()) {
                item(
                    key = KEY_COMMENT_FILTERED_EMPTY,
                    contentType = CONTENT_TYPE_COMMENT_FILTERED_EMPTY,
                ) {
                    CommunityFilteredEmptyCommentTip(
                        onResetFilter = { controlState = controlState.resetFilter() },
                    )
                }
            }
        }
    }
}

/**
 * 日志详情头部信息区域，包含标题、作者头像昵称、发布时间及标签。
 *
 * @param blog 日志实体信息。
 * @param onClickUser 点击作者头像或昵称时的回调。
 */
@Composable
private fun BlogHeaderSection(
    blog: ComposeBlogEntry,
    onClickUser: (String) -> Unit,
) {
    val createdAgo = blog.createdAt.rememberRelativeTimeText()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        if (blog.title.isNotBlank()) {
            Text(
                text = blog.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickWithoutRipped { onClickUser(blog.user.username) },
            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StateImage(
                modifier = Modifier.size(40.dp),
                shape = MaterialTheme.shapes.small,
                border = ThinBorderStrokeVariant,
                model = blog.user.avatar.displaySmallImage,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = blog.user.nickname.ifBlank { blog.user.username },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = createdAgo,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        val visibleTags = remember(blog.tags) {
            blog.tags.map { it.trim() }.filter { it.isNotEmpty() }
        }
        if (visibleTags.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                verticalArrangement = Arrangement.spacedBy(ContentMarginHalf / 2),
            ) {
                visibleTags.forEach { tag ->
                    BlogTagBadge(tag = tag)
                }
            }
        }
    }
}

/**
 * 日志只读标签徽章，采用无交互态的胶囊外观展示。
 *
 * @param tag 标签文案。
 */
@Composable
private fun BlogTagBadge(tag: String) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        border = ThinBorderStrokeVariant,
    ) {
        Text(
            modifier = Modifier.padding(horizontal = ContentMarginHalf, vertical = 4.dp),
            text = tag,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * 日志正文区域，使用 [BgmLinkedText] 渲染已转换为 HTML 的正文与内嵌图片。
 *
 * @param blog 日志实体信息。
 */
@Composable
private fun BlogBodySection(blog: ComposeBlogEntry) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ContentMargin),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        if (blog.content.isNotBlank()) {
            BgmLinkedText(
                modifier = Modifier.fillMaxWidth(),
                text = blog.content,
                textStyle = MaterialTheme.typography.bodyLarge,
            )
        }
        BgmHorizontalDivider(modifier = Modifier.padding(top = ContentMarginHalf))
    }
}

/**
 * 关联条目分区标题栏。
 */
@Composable
private fun BlogRelatedSubjectsHeader() {
    Text(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
        text = stringResource(Res.string.community_blog_related_subjects),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

/**
 * 单条关联条目行项。
 *
 * @param subject 关联条目数据。
 * @param onClick 点击跳转条目详情的回调。
 */
@Composable
private fun BlogRelatedSubjectRow(
    subject: ComposeSubject,
    onClick: () -> Unit,
) {
    SubjectLineItem(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = ContentMargin, vertical = ContentMarginHalf),
        display = remember(subject) { ComposeSubjectRelation(subject = subject) },
        onClick = onClick,
    )
}
