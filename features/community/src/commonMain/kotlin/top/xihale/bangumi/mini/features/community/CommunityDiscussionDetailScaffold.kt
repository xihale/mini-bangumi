package top.xihale.bangumi.mini.features.community

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.community_delete_comment_message
import top.xihale.bangumi.mini.core_resource.resources.community_delete_comment_title
import top.xihale.bangumi.mini.core_resource.resources.community_open_in_browser
import top.xihale.bangumi.mini.core_resource.resources.global_share
import top.xihale.bangumi.mini.core_resource.resources.ic_action_more_vert
import top.xihale.bangumi.mini.core_resource.resources.ic_action_post_add
import top.xihale.bangumi.mini.core_resource.resources.ic_action_share
import top.xihale.bangumi.mini.core_resource.resources.reply_comment
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.ui.component.action.LocalActionHandler
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.BgmAlertDialog
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.rememberAlertDialogState
import top.xihale.bangumi.mini.shared.ui.component.dialog.comment.CommentDialog
import top.xihale.bangumi.mini.shared.ui.component.dialog.comment.CommentDialogAnchor
import top.xihale.bangumi.mini.shared.ui.component.dialog.comment.CommentTarget
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.scroll.LocalZenChromeState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenHeaderScaffold

/**
 * 社区讨论详情页公共脚手架，统一管理回复弹窗、删除确认弹窗、顶栏分享与浏览器菜单、
 * 随 Zen 折叠的悬浮回复按钮、状态布局及顶部状态栏渐隐遮罩。
 *
 * @param title 顶栏标题文案。
 * @param shareUrl 分享与浏览器打开使用的页面链接。
 * @param commentTarget 发表评论对应的目标锚点。
 * @param uiState 页面通用状态包装。
 * @param onNavUp 返回上一级回调。
 * @param onRefresh 页面刷新回调。
 * @param onAppendComment 发表回复成功后的刷新回调。
 * @param onDeleteComment 确认删除回复后的回调，参数为目标评论 ID。
 * @param loadingContent 加载态骨架屏内容插槽。
 * @param modifier 外部修饰符。
 * @param content 成功态页面主体内容插槽，接收业务状态、回复点击回调与删除点击回调。
 */
@Composable
internal fun <T> CommunityDiscussionDetailScaffold(
    title: String,
    shareUrl: String,
    commentTarget: CommentTarget,
    uiState: UiState<T>,
    onNavUp: () -> Unit,
    onRefresh: (Boolean) -> Unit,
    onAppendComment: () -> Unit,
    onDeleteComment: (Long) -> Unit,
    loadingContent: @Composable BoxScope.() -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (
        state: T,
        onReplyClick: (ComposeReply) -> Unit,
        onDeleteClick: (Long) -> Unit,
    ) -> Unit,
) {
    val actionHandler = LocalActionHandler.current
    var replyTarget by remember { mutableStateOf(ComposeReply.Empty) }
    var pendingDeleteCommentId by remember { mutableStateOf(0L) }
    var menuExpanded by remember { mutableStateOf(false) }

    val commentDialogState = rememberAlertDialogState()
    val deleteDialogState = rememberAlertDialogState()

    CommentDialog(
        dialogState = commentDialogState,
        anchor = remember(commentTarget, replyTarget) {
            CommentDialogAnchor(
                target = commentTarget,
                reply = replyTarget,
            )
        },
        onSendCommentSuccess = {
            replyTarget = ComposeReply.Empty
            onAppendComment()
        },
    )

    BgmAlertDialog(
        state = deleteDialogState,
        title = stringResource(Res.string.community_delete_comment_title),
        text = stringResource(Res.string.community_delete_comment_message),
        onConfirm = {
            if (pendingDeleteCommentId > 0L) {
                onDeleteComment(pendingDeleteCommentId)
            }
            pendingDeleteCommentId = 0L
        },
        onCancel = { pendingDeleteCommentId = 0L },
    )

    val surfaceColor = MaterialTheme.colorScheme.surface

    ZenHeaderScaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            BgmTopAppBar(
                title = title,
                onNavigationClick = onNavUp,
                actions = {
                    IconButton(onClick = { actionHandler.shareContent(shareUrl) }) {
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
                                    actionHandler.openInBrowser(shareUrl)
                                },
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            DiscussionCollapsibleReplyFab(
                onClick = {
                    replyTarget = ComposeReply.Empty
                    commentDialogState.show()
                },
            )
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            StateLayout(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                uiState = uiState,
                onRefresh = onRefresh,
                loadingContent = loadingContent,
            ) { state ->
                content(
                    state,
                    { reply ->
                        replyTarget = reply
                        commentDialogState.show()
                    },
                    { commentId ->
                        pendingDeleteCommentId = commentId
                        deleteDialogState.show()
                    },
                )
            }

            DiscussionZenStatusBarScrim(
                surfaceColor = surfaceColor,
                modifier = Modifier.align(Alignment.TopStart),
            )
        }
    }
}

/**
 * 随 [LocalZenChromeState] 滚动折叠淡出的悬浮回复按钮。
 *
 * @param onClick 点击触发新建回复的回调。
 */
@Composable
private fun DiscussionCollapsibleReplyFab(
    onClick: () -> Unit,
) {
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
        onClick = onClick,
    ) {
        Icon(
            imageVector = vectorResource(Res.drawable.ic_action_post_add),
            contentDescription = stringResource(Res.string.reply_comment),
        )
    }
}

/**
 * Zen 顶栏收起时绘制在状态栏及下方过渡区的半透明底色遮罩。
 *
 * @param surfaceColor 当前页面底色。
 * @param modifier 外部修饰符。
 */
@Composable
private fun DiscussionZenStatusBarScrim(
    surfaceColor: Color,
    modifier: Modifier = Modifier,
) {
    val zenChromeState = LocalZenChromeState.current ?: return
    Column(
        modifier = modifier.fillMaxWidth(),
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
