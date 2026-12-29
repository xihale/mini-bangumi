package top.xihale.bangumi.mini.features.notification

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_agree
import top.xihale.bangumi.mini.core_resource.resources.global_ignore
import top.xihale.bangumi.mini.core_resource.resources.global_no_more_notice
import top.xihale.bangumi.mini.core_resource.resources.global_notification
import top.xihale.bangumi.mini.core_resource.resources.global_unread
import top.xihale.bangumi.mini.core_resource.resources.notification_no_data
import top.xihale.bangumi.mini.features.notification.business.NotificationEvent
import top.xihale.bangumi.mini.features.notification.business.NotificationSideEffect
import top.xihale.bangumi.mini.features.notification.business.NotificationState
import top.xihale.bangumi.mini.features.notification.business.NotificationViewModel
import top.xihale.bangumi.mini.features.notification.business.shouldAutoMarkReadOnCardClick
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.ButtonType
import top.xihale.bangumi.mini.shared.core.types.NoticeType
import top.xihale.bangumi.mini.shared.core.utils.clickWithoutRipped
import top.xihale.bangumi.mini.shared.ui.kts.rememberRelativeTimeText
import top.xihale.bangumi.mini.shared.data.manager.shared.shareViewModel
import top.xihale.bangumi.mini.shared.data.model.PreviewComposeNotice
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.rememberDisplayAnnotatedString
import top.xihale.bangumi.mini.shared.ui.component.action.LocalActionHandler
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.chip.DropMenuActionButton
import top.xihale.bangumi.mini.shared.ui.component.image.StateImage
import top.xihale.bangumi.mini.shared.ui.component.layout.BgmRequireLogin
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonList
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptyState
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyListState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.component.tab.rememberButtonTypeMenu
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenEditorialCard
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenHeaderScaffold
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenStatusPill
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.stringResource
import org.orbitmvi.orbit.compose.collectAsState

@Composable
fun NotificationRoute(
    viewModel: NotificationViewModel,
    onNavUp: () -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    val baseState by viewModel.collectAsState()
    val shareViewModel = shareViewModel()

    viewModel.collectBaseSideEffect {
        when (it) {
            NotificationSideEffect.OnRefreshNotificationCount -> shareViewModel.onRefreshUserUnreadNotification()
            is NotificationSideEffect.OnNavScreen -> onNavScreen(it.screen)
        }
    }

    NotificationScreen(
        uiState = baseState,
        onActionEvent = viewModel::onEvent,
        onUiEvent = {
            when (it) {
                is NotificationEvent.UI.OnNavUp -> onNavUp()
                is NotificationEvent.UI.OnNavScreen -> onNavScreen(it.screen)
            }
        },
    )
}

@Composable
private fun NotificationScreen(
    uiState: UiState<NotificationState>,
    onUiEvent: (NotificationEvent.UI) -> Unit,
    onActionEvent: (NotificationEvent.Action) -> Unit,
) {
    ZenHeaderScaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            BgmTopAppBar(
                title = stringResource(Res.string.global_notification),
                onNavigationClick = { onUiEvent(NotificationEvent.UI.OnNavUp) },
                actions = {
                    uiState.data.run {
                        val actionHandler = LocalActionHandler.current
                        val hasUnread = notifications.any { it.unread }

                        DropMenuActionButton(
                            options = rememberButtonTypeMenu(key = hasUnread) {
                                if (hasUnread) {
                                    add(ButtonType.MarkAllRead)
                                }
                                add(ButtonType.OpenInBrowser)
                            },
                            onOptionClick = {
                                when (it.type) {
                                    ButtonType.MarkAllRead -> onActionEvent(NotificationEvent.Action.OnMarkAllRead)
                                    ButtonType.OpenInBrowser -> actionHandler.openInBrowser(uiState.data.pageUrl)
                                    else -> Unit
                                }
                            }
                        )
                    }
                },
            )
        }
    ) {
        BgmRequireLogin(
            modifier = Modifier
                .fillMaxSize()
                .padding(it),
        ) {
            StateLayout(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(it),
                enablePullRefresh = true,
                onRefresh = { loading -> onActionEvent(NotificationEvent.Action.OnRefresh(loading = loading)) },
                uiState = uiState,
                loadingContent = {
                    SkeletonList(
                        count = 8,
                        showDivider = false,
                        mediaSize = 44.dp,
                        mediaShape = MaterialTheme.shapes.small,
                        lineCount = 3,
                        showTrailing = true,
                    )
                },
            ) { state ->
                NotificationScreenContent(state, onUiEvent, onActionEvent)
            }
        }
    }
}


private const val CONTENT_TYPE_NOTIFICATION_ITEM = "CONTENT_TYPE_NOTIFICATION_ITEM"

@Composable
private fun NotificationScreenContent(
    state: NotificationState,
    onUiEvent: (NotificationEvent.UI) -> Unit,
    onActionEvent: (NotificationEvent.Action) -> Unit,
) {
    if (state.notifications.isEmpty()) {
        ZenEmptyState(
            title = stringResource(Res.string.notification_no_data),
            modifier = Modifier.fillMaxSize(),
            onAction = { onActionEvent(NotificationEvent.Action.OnRefresh(loading = true)) },
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = rememberScrollUpLazyListState(),
        contentPadding = PaddingValues(
            start = ContentMargin,
            end = ContentMargin,
            top = ContentMarginHalf,
            bottom = zenContentBottomPadding(),
        ),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        itemsIndexed(
            items = state.notifications,
            key = { index, item -> if (item.id != 0L) item.id else "notice_$index" },
            contentType = { _, _ -> CONTENT_TYPE_NOTIFICATION_ITEM },
        ) { _, item ->
            ZenEditorialCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = if (item.unread) {
                    MaterialTheme.colorScheme.surfaceContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                onClick = {
                    onActionEvent(NotificationEvent.Action.OnClickItem(item))
                    if (shouldAutoMarkReadOnCardClick(item)) {
                        onActionEvent(NotificationEvent.Action.OnMarkRead(item, showLoading = false))
                    }
                },
            ) {
                ListItem(
                    colors = ListItemDefaults.colors(
                        containerColor = androidx.compose.ui.graphics.Color.Transparent,
                    ),
                    leadingContent = {
                        StateImage(
                            modifier = Modifier
                                .size(44.dp)
                                .clickWithoutRipped {
                                    if (item.sender.username.isNotBlank()) {
                                        onUiEvent(NotificationEvent.UI.OnNavScreen(Screen.UserDetail(item.sender.username)))
                                    }
                                },
                            model = item.sender.avatar.displayMediumImage,
                            shape = MaterialTheme.shapes.small
                        )
                    },
                    overlineContent = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                modifier = Modifier.weight(1f),
                                text = item.sender.nickname,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium
                                )
                            )

                            if (item.unread) {
                                ZenStatusPill(
                                    text = stringResource(Res.string.global_unread),
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                        }
                    },
                    headlineContent = {
                        Text(
                            modifier = Modifier.fillMaxWidth(),
                            text = item.rememberDisplayAnnotatedString(),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    },
                    supportingContent = {
                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(ContentMarginHalf)) {
                            Text(
                                modifier = Modifier.padding(top = ContentMarginHalf / 2),
                                text = item.createdAt.rememberRelativeTimeText(),
                                style = MaterialTheme.typography.bodySmall.tabularNums().copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )

                            if (item.type == NoticeType.REQUEST_FRIEND && item.unread) Row(
                                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                FilledTonalButton(
                                    shape = MaterialTheme.shapes.small,
                                    onClick = { onActionEvent(NotificationEvent.Action.OnMarkRead(item)) }
                                ) {
                                    Text(text = stringResource(Res.string.global_ignore))
                                }
                                Button(
                                    shape = MaterialTheme.shapes.small,
                                    onClick = { onActionEvent(NotificationEvent.Action.OnAgreeFriendRequest(item)) }
                                ) {
                                    Text(text = stringResource(Res.string.global_agree))
                                }
                            }
                        }
                    }
                )
            }
        }

        if (state.notifications.isNotEmpty() && state.notifications.size == 40) {
            item {
                Text(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ContentMargin, vertical = ContentMargin),
                    text = stringResource(Res.string.global_no_more_notice),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
@Preview
private fun PreviewNotificationScreen() {
    PreviewColumn(modifier = Modifier.fillMaxSize()) {
        NotificationScreen(
            uiState = UiState(
                NotificationState(
                    notifications = persistentListOf(
                        PreviewComposeNotice.copy(unread = false),
                        PreviewComposeNotice.copy(unread = true)
                    )
                )
            ),
            onUiEvent = { },
            onActionEvent = {}
        )
    }
}
