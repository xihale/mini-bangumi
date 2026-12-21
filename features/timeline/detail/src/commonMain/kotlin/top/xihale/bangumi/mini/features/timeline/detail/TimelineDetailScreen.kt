package top.xihale.bangumi.mini.features.timeline.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.orbitmvi.orbit.compose.collectAsState
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_comments
import top.xihale.bangumi.mini.core_resource.resources.ic_action_post_add
import top.xihale.bangumi.mini.core_resource.resources.timeline_title
import top.xihale.bangumi.mini.features.timeline.detail.business.TimelineDetailEvent
import top.xihale.bangumi.mini.features.timeline.detail.business.TimelineDetailSideEffect
import top.xihale.bangumi.mini.features.timeline.detail.business.TimelineDetailState
import top.xihale.bangumi.mini.features.timeline.detail.business.TimelineDetailViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.utils.nodesIndexed
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.rememberAlertDialogState
import top.xihale.bangumi.mini.shared.ui.component.dialog.comment.CommentDialog
import top.xihale.bangumi.mini.shared.ui.component.dialog.comment.CommentDialogAnchor
import top.xihale.bangumi.mini.shared.ui.component.dialog.comment.CommentTarget
import top.xihale.bangumi.mini.shared.ui.component.layout.state.CommentNoDataTip
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonList
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonListItem
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonSectionHeader
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionKeys
import top.xihale.bangumi.mini.shared.ui.component.navigation.rememberTimelineOriginTag
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedContainerBounds
import top.xihale.bangumi.mini.shared.ui.component.scroll.LocalZenChromeState
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyListState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import top.xihale.bangumi.mini.shared.ui.view.comment.CommentReplyItem
import top.xihale.bangumi.mini.shared.ui.view.comment.LocalCommentTargetAuthorUsername
import top.xihale.bangumi.mini.shared.ui.view.timeline.TimelinePageItem
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenHeaderScaffold

private const val CONTENT_TYPE_TIMELINE = "timeline"
private const val CONTENT_TYPE_COMMENT_HEADER = "comment_header"
private const val CONTENT_TYPE_COMMENT_ITEM = "comment_item"
private const val CONTENT_TYPE_COMMENT_END = "comment_end"

/**
 * 时间线详情页路由入口，绑定 [TimelineDetailViewModel] 并处理返回与跳转事件。
 *
 * @param viewModel 时间线详情状态控制器。
 * @param onNavUp 返回上一级回调。
 * @param onNavScreen 跳转目标页面回调。
 */
@Composable
fun TimelineDetailRoute(
    viewModel: TimelineDetailViewModel,
    onNavUp: () -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    val uiState by viewModel.collectAsState()

    viewModel.collectBaseSideEffect { sideEffect ->
        when (sideEffect) {
            TimelineDetailSideEffect.OnNavUp -> onNavUp()
        }
    }

    TimelineDetailScreen(
        uiState = uiState,
        onActionEvent = viewModel::onEvent,
        onUiEvent = {
            when (it) {
                is TimelineDetailEvent.UI.OnNavUp -> onNavUp()
                is TimelineDetailEvent.UI.OnNavScreen -> onNavScreen(it.screen)
            }
        },
    )
}

@Composable
private fun TimelineDetailScreen(
    uiState: UiState<TimelineDetailState>,
    onUiEvent: (TimelineDetailEvent.UI) -> Unit,
    onActionEvent: (TimelineDetailEvent.Action) -> Unit
) {
    var replyTarget by remember { mutableStateOf(ComposeReply.Empty) }
    val commentDialogState = rememberAlertDialogState()

    CommentDialog(
        dialogState = commentDialogState,
        anchor = remember(uiState.data.timeline.id, replyTarget) {
            CommentDialogAnchor(
                target = CommentTarget.Timeline(uiState.data.timeline.id),
                reply = replyTarget,
            )
        },
        onSendCommentSuccess = {
            replyTarget = ComposeReply.Empty
            onActionEvent(TimelineDetailEvent.Action.OnAppendComment)
        },
    )

    val timelineOriginTag = rememberTimelineOriginTag(uiState.data.timeline.id)
    val surfaceColor = MaterialTheme.colorScheme.surface
    ZenHeaderScaffold(
        modifier = Modifier
            .fillMaxSize()
            .sharedContainerBounds(
                key = SharedTransitionKeys.timelineCard(uiState.data.timeline.id, timelineOriginTag),
                shape = MaterialTheme.shapes.large,
                enabled = uiState.data.timeline.id > 0L,
            ),
        topBar = {
            BgmTopAppBar(
                title = stringResource(Res.string.timeline_title),
                onNavigationClick = { onUiEvent(TimelineDetailEvent.UI.OnNavUp) }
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
                Icon(imageVector = vectorResource(Res.drawable.ic_action_post_add), contentDescription = null)
            }
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            StateLayout(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                onRefresh = { loading -> onActionEvent(TimelineDetailEvent.Action.OnRefresh(loading)) },
                uiState = uiState,
                loadingContent = { TimelineDetailSkeleton() },
            ) { state ->
                TimelineDetailScreenContent(
                    state = state,
                    onUiEvent = onUiEvent,
                    onActionEvent = onActionEvent,
                    onReplyClick = { reply ->
                        replyTarget = reply
                        commentDialogState.show()
                    }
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


@Composable
private fun TimelineDetailScreenContent(
    state: TimelineDetailState,
    onUiEvent: (TimelineDetailEvent.UI) -> Unit,
    onActionEvent: (TimelineDetailEvent.Action) -> Unit,
    onReplyClick: (ComposeReply) -> Unit,
) {
    CompositionLocalProvider(LocalCommentTargetAuthorUsername provides state.timeline.user.username) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = rememberScrollUpLazyListState(),
            contentPadding = PaddingValues(
                top = ContentMarginHalf,
                bottom = zenContentBottomPadding(),
            ),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf / 2),
        ) {
            item(key = CONTENT_TYPE_TIMELINE, contentType = CONTENT_TYPE_TIMELINE) {
                TimelinePageItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ContentMargin),
                    item = state.timeline,
                    enableDetailNavigation = false,
                    onNavigate = { onUiEvent(TimelineDetailEvent.UI.OnNavScreen(it)) },
                    onReactionClick = { timeline, reaction ->
                        onActionEvent(TimelineDetailEvent.Action.OnClickReaction(timeline, reaction))
                    },
                    onDeleteClick = { timeline ->
                        onActionEvent(TimelineDetailEvent.Action.OnDeleteTimeline(timeline))
                    },
                )
            }

            stickyHeader(key = CONTENT_TYPE_COMMENT_HEADER, contentType = CONTENT_TYPE_COMMENT_HEADER) {
                Text(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
                    text = stringResource(Res.string.global_comments),
                    style = MaterialTheme.typography.titleLarge,
                )
            }

            nodesIndexed(
                nodes = state.replies,
                key = { it.id },
                contentType = { CONTENT_TYPE_COMMENT_ITEM },
            ) { reply, level, _ ->
                CommentReplyItem(
                    modifier = Modifier.fillMaxWidth(),
                    item = reply,
                    level = level,
                    onClickUser = remember(onUiEvent) {
                        { username: String ->
                            onUiEvent(TimelineDetailEvent.UI.OnNavScreen(Screen.UserDetail(username)))
                        }
                    },
                    onClickReport = {},
                    onClick = remember(reply, onReplyClick) {
                        { onReplyClick(reply) }
                    },
                )
            }

            item(key = CONTENT_TYPE_COMMENT_END, contentType = CONTENT_TYPE_COMMENT_END) {
                CommentNoDataTip(isEmpty = state.replies.isEmpty())
            }
        }
    }
}


/**
 * 时间线详情页静态骨架屏，包含动态主体行、评论标题栏与回复列表占位。
 */
@Composable
private fun TimelineDetailSkeleton() {
    Column(modifier = Modifier.fillMaxSize()) {
        SkeletonListItem(
            mediaSize = 44.dp,
            lineCount = 4,
            showTrailing = true,
            contentPadding = PaddingValues(horizontal = ContentMargin, vertical = ContentMargin),
        )
        SkeletonSectionHeader(
            titleWidth = 72.dp,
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

@Preview
@Composable
private fun PreviewTimelineDetailScreenScreen() {
    PreviewColumn(modifier = Modifier.fillMaxSize()) {
        TimelineDetailScreen(
            uiState = UiState(
                TimelineDetailState()
            ),
            onUiEvent = {},
            onActionEvent = {}
        )
    }
}
