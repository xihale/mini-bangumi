package top.xihale.bangumi.mini.features.community.blog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.orbitmvi.orbit.compose.collectAsState
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.blog_title
import top.xihale.bangumi.mini.core_resource.resources.community_blog_related_subjects
import top.xihale.bangumi.mini.core_resource.resources.community_comment_count
import top.xihale.bangumi.mini.core_resource.resources.community_comment_empty
import top.xihale.bangumi.mini.core_resource.resources.community_delete_comment_message
import top.xihale.bangumi.mini.core_resource.resources.community_delete_comment_title
import top.xihale.bangumi.mini.core_resource.resources.community_open_in_browser
import top.xihale.bangumi.mini.core_resource.resources.global_cancel
import top.xihale.bangumi.mini.core_resource.resources.global_confirm
import top.xihale.bangumi.mini.core_resource.resources.ic_action_more_horiz
import top.xihale.bangumi.mini.core_resource.resources.ic_action_post_add
import top.xihale.bangumi.mini.core_resource.resources.reply_comment
import top.xihale.bangumi.mini.features.community.blog.business.BlogDetailEvent
import top.xihale.bangumi.mini.features.community.blog.business.BlogDetailSideEffect
import top.xihale.bangumi.mini.features.community.blog.business.BlogDetailState
import top.xihale.bangumi.mini.features.community.blog.business.BlogDetailViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.TopicType
import top.xihale.bangumi.mini.shared.core.utils.clickWithoutRipped
import top.xihale.bangumi.mini.shared.core.utils.formatAgo
import top.xihale.bangumi.mini.shared.core.utils.nodesIndexed
import top.xihale.bangumi.mini.shared.data.constant.WebConstant
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeBlogEntry
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import top.xihale.bangumi.mini.shared.ui.component.action.LocalActionHandler
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.rememberAlertDialogState
import top.xihale.bangumi.mini.shared.ui.component.dialog.comment.CommentDialog
import top.xihale.bangumi.mini.shared.ui.component.dialog.comment.CommentDialogAnchor
import top.xihale.bangumi.mini.shared.ui.component.dialog.comment.CommentTarget
import top.xihale.bangumi.mini.shared.ui.component.divider.BgmHorizontalDivider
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
import top.xihale.bangumi.mini.shared.ui.theme.ThinBorderStrokeVariant
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import top.xihale.bangumi.mini.shared.ui.view.comment.CommentReplyItem
import top.xihale.bangumi.mini.shared.ui.view.comment.LocalCommentTargetAuthorUsername
import top.xihale.bangumi.mini.shared.ui.view.subject.SubjectLineItem
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenHeaderScaffold

private const val CONTENT_TYPE_BLOG_HEADER = "blog_header"
private const val CONTENT_TYPE_BLOG_BODY = "blog_body"
private const val CONTENT_TYPE_RELATED_HEADER = "related_header"
private const val CONTENT_TYPE_RELATED_ITEM = "related_item"
private const val CONTENT_TYPE_COMMENT_HEADER = "comment_header"
private const val CONTENT_TYPE_COMMENT_ITEM = "comment_item"
private const val CONTENT_TYPE_COMMENT_EMPTY = "comment_empty"

private const val KEY_BLOG_HEADER = "blog_header"
private const val KEY_BLOG_BODY = "blog_body"
private const val KEY_RELATED_HEADER = "related_header"
private const val KEY_COMMENT_HEADER = "comment_header"
private const val KEY_COMMENT_EMPTY = "comment_empty"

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
    var replyTarget by remember { mutableStateOf(ComposeReply.Empty) }
    var pendingDeleteCommentId by remember { mutableStateOf<Long?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }
    val commentDialogState = rememberAlertDialogState()
    val actionHandler = LocalActionHandler.current

    CommentDialog(
        dialogState = commentDialogState,
        anchor = remember(uiState.data.blog.id, replyTarget) {
            CommentDialogAnchor(
                target = CommentTarget.Topic(TopicType.TYPE_BLOG, uiState.data.blog.id),
                reply = replyTarget,
            )
        },
        onSendCommentSuccess = {
            replyTarget = ComposeReply.Empty
            onActionEvent(BlogDetailEvent.Action.OnAppendComment)
        },
    )

    if (pendingDeleteCommentId != null) {
        val commentId = pendingDeleteCommentId ?: 0L
        AlertDialog(
            onDismissRequest = { pendingDeleteCommentId = null },
            title = { Text(text = stringResource(Res.string.community_delete_comment_title)) },
            text = { Text(text = stringResource(Res.string.community_delete_comment_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteCommentId = null
                        onActionEvent(BlogDetailEvent.Action.OnDeleteComment(commentId))
                    },
                ) {
                    Text(text = stringResource(Res.string.global_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteCommentId = null }) {
                    Text(text = stringResource(Res.string.global_cancel))
                }
            },
        )
    }

    ZenHeaderScaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            BgmTopAppBar(
                title = stringResource(Res.string.blog_title),
                onNavigationClick = { onUiEvent(BlogDetailEvent.UI.OnNavUp) },
                actions = {
                    if (uiState.data.blog.id > 0L) {
                        Box {
                            IconButton(onClick = { menuExpanded = true }) {
                                Icon(
                                    imageVector = vectorResource(Res.drawable.ic_action_more_horiz),
                                    contentDescription = null,
                                )
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text(text = stringResource(Res.string.community_open_in_browser)) },
                                    onClick = {
                                        menuExpanded = false
                                        actionHandler.openInBrowser(
                                            WebConstant.URL_BASE_WEB + "blog/" + uiState.data.blog.id,
                                        )
                                    },
                                )
                            }
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            if (uiState.data.blog.id > 0L) {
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
            }
        },
    ) { innerPadding ->
        StateLayout(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            enablePullRefresh = true,
            onRefresh = { loading -> onActionEvent(BlogDetailEvent.Action.OnRefresh(loading)) },
            uiState = uiState,
            loadingContent = { BlogDetailSkeleton() },
        ) { state ->
            BlogDetailContent(
                state = state,
                onUiEvent = onUiEvent,
                onReplyClick = { reply ->
                    replyTarget = reply
                    commentDialogState.show()
                },
                onDeleteClick = { commentId ->
                    pendingDeleteCommentId = commentId
                },
            )
        }
    }
}

@Composable
private fun BlogDetailContent(
    state: BlogDetailState,
    onUiEvent: (BlogDetailEvent.UI) -> Unit,
    onReplyClick: (ComposeReply) -> Unit,
    onDeleteClick: (Long) -> Unit,
) {
    CompositionLocalProvider(LocalCommentTargetAuthorUsername provides state.blog.user.username) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = rememberScrollUpLazyListState(),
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
                val commentCount = state.blog.replies.coerceAtLeast(state.replies.size)
                Text(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
                    text = stringResource(Res.string.community_comment_count, commentCount),
                    style = MaterialTheme.typography.titleMedium.tabularNums(),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            nodesIndexed(
                nodes = state.replies,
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
                    BlogEmptyCommentsTip()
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
    val createdAgo = remember(blog.createdAt) { blog.createdAt.formatAgo() }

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

        if (blog.tags.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                verticalArrangement = Arrangement.spacedBy(ContentMarginHalf / 2),
            ) {
                blog.tags.forEach { tag ->
                    SuggestionChip(
                        onClick = {},
                        label = {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        },
                    )
                }
            }
        }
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

/**
 * 日志暂无评论时的占位提示。
 */
@Composable
private fun BlogEmptyCommentsTip() {
    Box(
        modifier = Modifier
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
 * 日志详情页静态骨架屏，包含正文占位、评论标题栏与回复列表占位。
 */
@Composable
private fun BlogDetailSkeleton() {
    Column(modifier = Modifier.fillMaxSize()) {
        SkeletonListItem(
            mediaSize = 40.dp,
            lineCount = 5,
            showTrailing = false,
            contentPadding = PaddingValues(horizontal = ContentMargin, vertical = ContentMargin),
        )
        SkeletonSectionHeader(
            titleWidth = 88.dp,
            titleHeight = 20.dp,
            showTrailing = false,
        )
        SkeletonList(
            count = 5,
            showDivider = false,
            mediaSize = 36.dp,
            lineCount = 2,
            showTrailing = true,
        )
    }
}
