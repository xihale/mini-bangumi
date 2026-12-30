package top.xihale.bangumi.mini.features.message.chat

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.ic_action_create
import top.xihale.bangumi.mini.core_resource.resources.img_background
import top.xihale.bangumi.mini.core_resource.resources.message_topic_hint
import top.xihale.bangumi.mini.core_resource.resources.reply_comment_send
import top.xihale.bangumi.mini.core_resource.resources.reply_message_hint_normal
import top.xihale.bangumi.mini.core_resource.resources.reply_message_warn
import top.xihale.bangumi.mini.features.message.chat.business.MessageChatEvent
import top.xihale.bangumi.mini.features.message.chat.business.MessageChatState
import top.xihale.bangumi.mini.features.message.chat.business.MessageChatViewModel
import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.LoadingState
import top.xihale.bangumi.mini.shared.core.utils.resetSize
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.manager.shared.currentUser
import top.xihale.bangumi.mini.shared.data.model.response.bgm.pm.ComposePmMessage
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.rememberUnsavedChangesBackGuard
import top.xihale.bangumi.mini.shared.ui.component.image.StateImage
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonMessageBubbleList
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.text.BgmLinkedText
import top.xihale.bangumi.mini.shared.ui.component.text.BmgTextField
import top.xihale.bangumi.mini.shared.ui.component.text.textFieldTransparentColors
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginGrid
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenEditorialCard
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenPillHeight
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSegmentedBar
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSegmentedDivider
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSegmentedItem
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.orbitmvi.orbit.compose.collectAsState

private const val CONTENT_TYPE_MESSAGE_ITEM = "CONTENT_TYPE_MESSAGE_ITEM"
private const val CONTENT_TYPE_SUBJECT_TIP = "CONTENT_TYPE_SUBJECT_TIP"
private const val CONTENT_TYPE_WARNING_CARD = "CONTENT_TYPE_WARNING_CARD"
private const val CONTENT_TYPE_THREAD_CHIP = "CONTENT_TYPE_THREAD_CHIP"
private const val KEY_WARNING_CARD = "KEY_WARNING_CARD"
private const val KEY_PREFIX_SUBJECT_TIP = "KEY_PREFIX_SUBJECT_TIP"
private const val KEY_TOPIC_INPUT = "KEY_TOPIC_INPUT"
private const val KEY_MESSAGE_INPUT = "KEY_MESSAGE_INPUT"
private val MessageChatAvatarSize = 40.dp

@Composable
fun MessageChatRoute(
    viewModel: MessageChatViewModel,
    onNavUp: () -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    val baseState by viewModel.collectAsState()
    val requestExit = rememberUnsavedChangesBackGuard(
        hasUnsavedChanges = baseState.data.hasUnsavedDraft,
        onDiscard = onNavUp,
    )

    viewModel.collectBaseSideEffect {

    }

    LifecycleResumeEffect(viewModel) {
        viewModel.setPollingActive(true)
        onPauseOrDispose {
            viewModel.setPollingActive(false)
        }
    }

    MessageChatScreen(
        uiState = baseState,
        onActionEvent = viewModel::onEvent,
        onUiEvent = {
            when (it) {
                is MessageChatEvent.UI.OnNavUp -> requestExit()
                is MessageChatEvent.UI.OnNavScreen -> onNavScreen(it.screen)
            }
        },
    )
}

@Composable
private fun MessageChatScreen(
    uiState: UiState<MessageChatState>,
    onUiEvent: (MessageChatEvent.UI) -> Unit,
    onActionEvent: (MessageChatEvent.Action) -> Unit,
) {

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            BgmTopAppBar(
                titleContent = {
                    if (uiState.status != PageStatus.Loading) Column(
                        modifier = Modifier.padding(vertical = ContentMarginHalf),
                        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf / 2)
                    ) {
                        Text(
                            text = uiState.data.nickname,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        MessageChatThreadBar(
                            state = uiState.data,
                            onActionEvent = onActionEvent,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
                ),
                actions = {
                    IconButton(
                        onClick = {
                            onActionEvent(
                                MessageChatEvent.Action.OnEnableTopicInput(!uiState.data.topicEnable)
                            )
                        },
                    ) {
                        Icon(
                            imageVector = vectorResource(Res.drawable.ic_action_create),
                            contentDescription = stringResource(Res.string.message_topic_hint),
                            tint = if (uiState.data.topicEnable) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                },
                onNavigationClick = { onUiEvent(MessageChatEvent.UI.OnNavUp) }
            )
        }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = it.calculateBottomPadding())
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                                MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                            )
                        )
                    )
                    .padding(it)
                    .alpha(0.4f),
                painter = painterResource(Res.drawable.img_background),
                contentDescription = null,
                contentScale = ContentScale.Crop,
            )

            StateLayout(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = it.calculateTopPadding()),
                onRefresh = { loading -> onActionEvent(MessageChatEvent.Action.OnRefresh(loading)) },
                containerColor = Color.Transparent,
                uiState = uiState,
                loadingContent = {
                    SkeletonMessageBubbleList(
                        modifier = Modifier.fillMaxSize(),
                        count = 7,
                        contentPadding = PaddingValues(ContentMargin),
                    )
                },
            ) { state ->
                MessageChatScreenContent(state, onUiEvent, onActionEvent)
            }
        }
    }
}


@Composable
private fun MessageChatScreenContent(
    state: MessageChatState,
    onUiEvent: (MessageChatEvent.UI) -> Unit,
    onActionEvent: (MessageChatEvent.Action) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding()
    ) {
        val messages = state.message.messages
        val listState = rememberLazyListState(
            initialFirstVisibleItemIndex = messages.lastIndex.coerceAtLeast(0)
        )

        LaunchedEffect(messages.size) {
            listState.animateScrollToItem(messages.lastIndex.coerceAtLeast(0))
        }

        val onAvatarClick = remember(onUiEvent) {
            { username: String ->
                onUiEvent(MessageChatEvent.UI.OnNavScreen(Screen.UserDetail(username)))
            }
        }

        MessageChatList(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            listState = listState,
            messages = messages,
            onAvatarClick = onAvatarClick,
        )

        MessageChatImeScrollEffect(
            listState = listState,
            lastIndex = messages.lastIndex.coerceAtLeast(0),
        )

        MessageChatBottomBar(
            state = state,
            onUiEvent = onUiEvent,
            onActionEvent = onActionEvent
        )
    }
}

/**
 * 独立的消息列表组件，隔离输入框状态变更引起的整页重组。
 *
 * @param modifier 修饰符
 * @param listState 列表滚动状态
 * @param messages 消息列表数据
 * @param onAvatarClick 头像点击回调
 */
@Composable
private fun MessageChatList(
    modifier: Modifier,
    listState: LazyListState,
    messages: SerializeList<ComposePmMessage>,
    onAvatarClick: (String) -> Unit,
) {
    val currentUsername = currentUser().username

    LazyColumn(
        modifier = modifier,
        state = top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyListState(listState),
        verticalArrangement = Arrangement.spacedBy(ContentMarginGrid),
        contentPadding = PaddingValues(ContentMarginGrid)
    ) {
        item(
            key = KEY_WARNING_CARD,
            contentType = CONTENT_TYPE_WARNING_CARD,
        ) {
            ZenEditorialCard(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
            ) {
                Text(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
                    text = stringResource(Res.string.reply_message_warn),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        messages.forEachIndexed { index, item ->
            if (item.isSubjectTip) {
                stickyHeader(
                    key = "${KEY_PREFIX_SUBJECT_TIP}_${item.title}_$index",
                    contentType = CONTENT_TYPE_SUBJECT_TIP,
                ) {
                    MessageChatSubjectTip(item = item)
                }
            } else if (item.isContent) {
                item(
                    key = if (item.msgId != 0L) item.msgId else "msg_$index",
                    contentType = CONTENT_TYPE_MESSAGE_ITEM,
                ) {
                    MessageChatScreenPageItem(
                        item = item,
                        isSelf = item.user.username == currentUsername,
                        onAvatarClick = { onAvatarClick(item.user.username) },
                    )
                }
            }
        }
    }
}

/**
 * 监听软键盘弹出并滚动到底部，避免动画期间触发消息列表重组。
 *
 * @param listState 列表滚动状态
 * @param lastIndex 列表最后一项索引
 */
@Composable
private fun MessageChatImeScrollEffect(
    listState: LazyListState,
    lastIndex: Int,
) {
    val ime = WindowInsets.ime
    val density = LocalDensity.current

    LaunchedEffect(ime, density, listState, lastIndex) {
        snapshotFlow { ime.getBottom(density) }
            .collect { bottom ->
                if (bottom > 0) {
                    listState.animateScrollToItem(lastIndex)
                }
            }
    }
}

@Composable
private fun MessageChatThreadBar(
    state: MessageChatState,
    onActionEvent: (MessageChatEvent.Action) -> Unit,
) {
    if (state.message.threads.isEmpty()) return

    ZenSegmentedBar(
        height = ZenPillHeight,
        scrollable = true,
    ) {
        state.message.threads.forEachIndexed { index, thread ->
            if (index > 0) {
                ZenSegmentedDivider()
            }
            ZenSegmentedItem(
                label = thread.name,
                selected = state.thread.id == thread.id,
                onClick = { onActionEvent(MessageChatEvent.Action.OnThreadChange(thread)) },
            )
        }
    }
}


@Composable
private fun MessageChatScreenPageItem(
    item: ComposePmMessage,
    isSelf: Boolean,
    onAvatarClick: () -> Unit,
) {
    val bubbleColor = MaterialTheme.colorScheme.surfaceContainer
    val contentColor = MaterialTheme.colorScheme.onSurface

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val maxBubbleWidth = maxWidth - MessageChatAvatarSize * 2 - ContentMargin - ContentMarginHalf * 2

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf / 2, if (isSelf) Alignment.End else Alignment.Start),
            verticalAlignment = Alignment.Top,
        ) {
            if (!isSelf) {
                MessageChatAvatar(item = item, onClick = onAvatarClick)
            }

            MessageChatBubble(
                modifier = Modifier
                    .padding(start = if (isSelf) 0.dp else ContentMarginHalf)
                    .padding(end = if (isSelf) ContentMarginHalf else 0.dp)
                    .width(IntrinsicSize.Max)
                    .widthIn(max = maxBubbleWidth),
                isSelf = isSelf,
                color = bubbleColor,
            ) {
                Column(
                    modifier = Modifier.padding(
                        start = ContentMargin,
                        top = ContentMarginHalf,
                        end = ContentMargin,
                        bottom = ContentMarginHalf,
                    ),
                    verticalArrangement = Arrangement.spacedBy(ContentMarginHalf / 2),
                ) {
                    if (!isSelf) {
                        Text(
                            text = item.user.nickname,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.Medium,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    BgmLinkedText(
                        text = item.content,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = contentColor),
                    )

                    Text(
                        modifier = Modifier.align(Alignment.End),
                        text = item.time,
                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                        color = contentColor.copy(alpha = 0.7f),
                    )
                }
            }

            if (isSelf) {
                MessageChatAvatar(item = item, onClick = onAvatarClick)
            }
        }
    }
}

@Composable
private fun MessageChatAvatar(
    item: ComposePmMessage,
    onClick: () -> Unit,
) {
    StateImage(
        modifier = Modifier
            .size(MessageChatAvatarSize)
            .clickable(onClick = onClick),
        model = item.user.avatar.displayMediumImage,
        shape = MaterialTheme.shapes.medium,
    )
}

@Composable
private fun MessageChatBubble(
    modifier: Modifier,
    isSelf: Boolean,
    color: Color,
    content: @Composable () -> Unit,
) {
    val baseShape = MaterialTheme.shapes.large
    Box(modifier = modifier) {
        Surface(
            shape = baseShape.copy(
                topStart = if (isSelf) baseShape.topStart else CornerSize(0.dp),
                topEnd = if (isSelf) CornerSize(0.dp) else baseShape.topEnd,
            ),
            color = color,
            content = content,
        )
        Canvas(
            modifier = Modifier
                .align(if (isSelf) Alignment.TopEnd else Alignment.TopStart)
                .offset(
                    x = if (isSelf) 8.dp else (-8).dp,
                    y = 0.dp,
                )
                .size(12.dp),
        ) {
            val tail = Path().apply {
                if (isSelf) {
                    moveTo(0f, 0f)
                    lineTo(size.width, 0f)
                    lineTo(0f, size.height)
                } else {
                    moveTo(size.width, 0f)
                    lineTo(0f, 0f)
                    lineTo(size.width, size.height)
                }
                close()
            }
            drawPath(path = tail, color = color)
        }

    }
}

@Composable
private fun MessageChatSubjectTip(item: ComposePmMessage) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        ZenEditorialCard(
            modifier = Modifier.padding(vertical = ContentMarginHalf),
            shape = MaterialTheme.shapes.small,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
        ) {
            Text(
                modifier = Modifier.padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
                text = item.title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MessageChatBottomBar(
    state: MessageChatState,
    onUiEvent: (MessageChatEvent.UI) -> Unit,
    onActionEvent: (MessageChatEvent.Action) -> Unit,
) {
    val messageFocusRequester = remember { FocusRequester() }

    Column(
        modifier = Modifier
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(ContentMarginHalf)
            .background(MaterialTheme.colorScheme.surfaceBright, MaterialTheme.shapes.large),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        if (state.topicEnable) {
            key(KEY_TOPIC_INPUT) {
                BmgTextField(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(ContentMarginHalf),
                    value = state.topic,
                    onValueChange = { onActionEvent(MessageChatEvent.Action.OnTopicInputChange(it)) },
                    shape = MaterialTheme.shapes.small,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(
                        onNext = { messageFocusRequester.requestFocus() },
                    ),
                    placeholder = { Text(text = stringResource(Res.string.message_topic_hint)) },
                    colors = textFieldTransparentColors(),
                    textStyle = MaterialTheme.typography.bodyLarge,
                )
            }
        }

        key(KEY_MESSAGE_INPUT) {
            Row(horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf)) {
                BmgTextField(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(ContentMarginHalf),
                    value = state.input,
                    onValueChange = { onActionEvent(MessageChatEvent.Action.OnTextChange(it)) },
                    focusRequester = messageFocusRequester,
                    shape = MaterialTheme.shapes.small,
                    maxLines = 5,
                    minLines = 2,
                    placeholder = { Text(text = stringResource(Res.string.reply_message_hint_normal)) },
                    colors = textFieldTransparentColors(),
                    textStyle = MaterialTheme.typography.bodyLarge,
                )

                Button(
                    modifier = Modifier
                        .align(Alignment.Bottom)
                        .padding(bottom = ContentMarginHalf, end = ContentMarginHalf)
                        .resetSize(),
                    enabled = state.input.text.isNotBlank()
                            && (!state.topicEnable || state.topic.text.isNotBlank())
                            && state.sending != LoadingState.Loading,
                    onClick = { onActionEvent(MessageChatEvent.Action.OnSendReply(state.input.text)) },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    shape = MaterialTheme.shapes.small
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            modifier = Modifier.alpha(if (state.sending == LoadingState.Loading) 0f else 1f),
                            text = stringResource(Res.string.reply_comment_send),
                            style = MaterialTheme.typography.labelLarge
                        )

                        if (state.sending == LoadingState.Loading) CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    }
                }
            }
        }
    }
}
