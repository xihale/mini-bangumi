package top.xihale.bangumi.mini.features.message

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.empty_message_subtitle
import top.xihale.bangumi.mini.core_resource.resources.empty_message_title
import top.xihale.bangumi.mini.core_resource.resources.global_conversation
import top.xihale.bangumi.mini.core_resource.resources.ic_section_mail
import top.xihale.bangumi.mini.features.message.business.MessageMainEvent
import top.xihale.bangumi.mini.features.message.business.MessageMainState
import top.xihale.bangumi.mini.features.message.business.MessageMainViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.ui.kts.rememberRelativeTimeText
import top.xihale.bangumi.mini.shared.core.utils.formatMills
import top.xihale.bangumi.mini.shared.data.constant.userImage
import top.xihale.bangumi.mini.shared.data.model.response.bgm.pm.ComposePmConversation
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.image.StateImage
import top.xihale.bangumi.mini.shared.ui.component.layout.BgmRequireLogin
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonList
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLazyColumn
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptySpec
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyListState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenEditorialCard
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenHeaderScaffold
import org.jetbrains.compose.resources.stringResource
import org.orbitmvi.orbit.compose.collectAsState

const val TAB_INBOX = "TAB_INBOX"
const val TAB_FRIEND = "TAB_FRIEND"

private const val CONTENT_TYPE_CONVERSATION_ITEM = "CONTENT_TYPE_CONVERSATION_ITEM"

@Composable
fun MessageMainRoute(
    viewModel: MessageMainViewModel,
    onNavUp: () -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    val baseState by viewModel.collectAsState()
    val pagingItems = viewModel.messageInbox.collectAsLazyPagingItems()

    viewModel.collectBaseSideEffect {

    }

    var count by rememberSaveable { mutableIntStateOf(0) }

    LifecycleResumeEffect(pagingItems) {
        count++
        if (count >= 1) pagingItems.refresh()
        onPauseOrDispose { }
    }

    MessageMainScreen(
        uiState = baseState,
        pagingItems = pagingItems,
        onActionEvent = viewModel::onEvent,
        onUiEvent = {
            when (it) {
                is MessageMainEvent.UI.OnNavUp -> onNavUp()
                is MessageMainEvent.UI.OnNavScreen -> onNavScreen(it.screen)
            }
        },
    )
}

/**
 * 私信会话列表页，采用 [ZenHeaderScaffold] 统一折叠顶栏与无边框 tonal 会话卡片。
 *
 * @param uiState 会话列表页面状态。
 * @param pagingItems 会话分页数据。
 * @param onUiEvent 返回与跳转聊天页等 UI 事件回调。
 * @param onActionEvent 业务动作回调。
 */
@Composable
private fun MessageMainScreen(
    uiState: UiState<MessageMainState>,
    pagingItems: LazyPagingItems<ComposePmConversation>,
    onUiEvent: (MessageMainEvent.UI) -> Unit,
    onActionEvent: (MessageMainEvent.Action) -> Unit,
) {
    ZenHeaderScaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            BgmTopAppBar(
                title = stringResource(Res.string.global_conversation),
                onNavigationClick = { onUiEvent(MessageMainEvent.UI.OnNavUp) },
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            BgmRequireLogin(
                modifier = Modifier.fillMaxSize(),
            ) {
                StateLayout(
                    modifier = Modifier.fillMaxSize(),
                    uiState = uiState,
                    loadingContent = {
                        SkeletonList(
                            count = 9,
                            showDivider = false,
                            mediaSize = 48.dp,
                            lineCount = 2,
                            showTrailing = true,
                        )
                    },
                ) { state ->
                    MessageMainScreenContent(
                        state = state,
                        pagingItems = pagingItems,
                        onUiEvent = onUiEvent,
                        onActionEvent = onActionEvent
                    )
                }
            }
        }
    }
}


@Composable
private fun MessageMainScreenContent(
    state: MessageMainState,
    pagingItems: LazyPagingItems<ComposePmConversation>,
    onUiEvent: (MessageMainEvent.UI) -> Unit,
    onActionEvent: (MessageMainEvent.Action) -> Unit,
) {
    StateLazyColumn(
        state = rememberScrollUpLazyListState(),
        modifier = Modifier.fillMaxSize(),
        pagingItems = pagingItems,
        key = { item, _ -> item.id },
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        contentPadding = PaddingValues(
            start = ContentMargin,
            end = ContentMargin,
            top = ContentMarginHalf,
            bottom = zenContentBottomPadding(),
        ),
        contentType = { CONTENT_TYPE_CONVERSATION_ITEM },
        emptySpec = ZenEmptySpec(
            icon = Res.drawable.ic_section_mail,
            titleRes = Res.string.empty_message_title,
            subtitleRes = Res.string.empty_message_subtitle,
            primaryAction = null,
        ),
        loadLayout = {
            SkeletonList(
                count = 9,
                showDivider = false,
                mediaSize = 48.dp,
                lineCount = 2,
                showTrailing = true,
            )
        },
    ) { item, _ ->
        val onClick = remember(item.id, item.user.nickname, onUiEvent) {
            {
                onUiEvent(
                    MessageMainEvent.UI.OnNavScreen(
                        Screen.MessageChat(item.id, item.user.nickname)
                    )
                )
            }
        }
        MessageMainConversationItem(
            item = item,
            onClick = onClick,
        )
    }
}

@Composable
private fun MessageMainConversationItem(
    item: ComposePmConversation,
    onClick: () -> Unit,
) {
    ZenEditorialCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        onClick = onClick,
    ) {
        ListItem(
            modifier = Modifier.fillMaxWidth(),
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            leadingContent = {
                BadgedBox(
                    badge = {
                        if (item.unread > 0) {
                            Badge {
                                Text(
                                    text = item.unread.toString(),
                                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                                )
                            }
                        }
                    }
                ) {
                    StateImage(
                        modifier = Modifier.size(48.dp),
                        model = item.user.avatar.displaySmallImage.ifBlank { userImage(item.user.username, type = "medium") },
                        shape = CircleShape,
                    )
                }
            },
            headlineContent = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        modifier = Modifier.weight(1f),
                        text = item.user.nickname,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = if (item.unread > 0) FontWeight.SemiBold else FontWeight.Medium,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    val timeMillis = remember(item.time) { item.time.formatMills() }
                    Text(
                        text = timeMillis.rememberRelativeTimeText(),
                        maxLines = 1,
                        style = MaterialTheme.typography.bodySmall.tabularNums(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            supportingContent = {
                Text(
                    modifier = Modifier.padding(top = ContentMarginHalf / 2),
                    text = item.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        )
    }
}
