package top.xihale.bangumi.mini.features.friend

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.vectorResource
import org.orbitmvi.orbit.compose.collectAsState
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.empty_blocklist_subtitle
import top.xihale.bangumi.mini.core_resource.resources.empty_blocklist_title
import top.xihale.bangumi.mini.core_resource.resources.empty_collectors_subtitle
import top.xihale.bangumi.mini.core_resource.resources.empty_collectors_title
import top.xihale.bangumi.mini.core_resource.resources.empty_friend_subtitle
import top.xihale.bangumi.mini.core_resource.resources.empty_friend_title
import top.xihale.bangumi.mini.core_resource.resources.ic_person
import top.xihale.bangumi.mini.core_resource.resources.ic_section_block
import top.xihale.bangumi.mini.features.friend.business.FriendEvent
import top.xihale.bangumi.mini.features.friend.business.FriendItem
import top.xihale.bangumi.mini.features.friend.business.FriendState
import top.xihale.bangumi.mini.features.friend.business.FriendViewModel
import top.xihale.bangumi.mini.features.friend.business.koinFriendViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.list.ListUserType
import top.xihale.bangumi.mini.shared.data.constant.userImage
import top.xihale.bangumi.mini.shared.data.model.request.list.user.ListUserParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUserDisplay
import top.xihale.bangumi.mini.shared.ui.component.image.StateImage
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonList
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLazyColumn
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptyAction
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptySpec
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyListState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.kts.HideInPreview
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenEditorialCard

private const val CONTENT_TYPE_FRIEND_HEADER = "CONTENT_TYPE_FRIEND_HEADER"
private const val CONTENT_TYPE_FRIEND_ITEM = "CONTENT_TYPE_FRIEND_ITEM"
private val FriendAvatarSize = 44.dp
private val FriendIndexBarWidth = 28.dp
private val FriendIndexBarEndPadding = 8.dp
private val FriendIndexListEndInset = FriendIndexBarWidth + FriendIndexBarEndPadding + 12.dp

/**
 * 好友/用户列表路由入口。
 *
 * @param param 用户列表请求参数。
 * @param onNavScreen 路由跳转回调。
 */
@Composable
fun FriendRoute(
    param: ListUserParam,
    onNavScreen: (Screen) -> Unit,
) = HideInPreview {
    val viewModel: FriendViewModel = koinFriendViewModel(param)
    val baseState by viewModel.collectAsState()
    val pagingItems = viewModel.users.collectAsLazyPagingItems()

    viewModel.collectBaseSideEffect {

    }

    FriendScreen(
        uiState = baseState,
        pagingItems = pagingItems,
        onActionEvent = viewModel::onEvent,
        onUiEvent = {
            when (it) {
                is FriendEvent.UI.OnNavScreen -> onNavScreen(it.screen)
            }
        },
    )
}

/**
 * 好友/用户列表主视图，支持分页模式与字母索引分组模式。
 *
 * @param uiState 页面 UI 状态。
 * @param pagingItems 分页用户数据流。
 * @param onUiEvent UI 导航事件回调。
 * @param onActionEvent 业务动作事件回调。
 */
@Composable
private fun FriendScreen(
    uiState: UiState<FriendState>,
    pagingItems: LazyPagingItems<ComposeUserDisplay>,
    onUiEvent: (FriendEvent.UI) -> Unit,
    onActionEvent: (FriendEvent.Action) -> Unit,
) {
    StateLayout(
        modifier = Modifier.fillMaxSize(),
        onRefresh = { onActionEvent(FriendEvent.Action.OnRefresh(it)) },
        enablePullRefresh = true,
        uiState = uiState,
        loadingContent = {
            SkeletonList(
                count = 10,
                showDivider = false,
                mediaSize = FriendAvatarSize,
                lineCount = 2,
            )
        },
    ) { state ->
        if (state.param.ui.pageMode) {
            FriendScreenPage(
                pagingItems = pagingItems,
                userType = state.param.type,
                onUiEvent = onUiEvent,
            )
        } else {
            FriendScreenContent(state, onUiEvent)
        }
    }
}

/**
 * 分页模式下的用户卡片列表。
 *
 * @param pagingItems 分页用户数据流。
 * @param userType 用户列表类型，用于匹配语义化空态规格。
 * @param onUiEvent UI 导航事件回调。
 */
@Composable
private fun FriendScreenPage(
    pagingItems: LazyPagingItems<ComposeUserDisplay>,
    @ListUserType userType: Int,
    onUiEvent: (FriendEvent.UI) -> Unit,
) {
    val emptySpec = remember(userType) {
        when (userType) {
            ListUserType.USER_BLOCKLIST -> ZenEmptySpec(
                icon = Res.drawable.ic_section_block,
                titleRes = Res.string.empty_blocklist_title,
                subtitleRes = Res.string.empty_blocklist_subtitle,
                primaryAction = null,
            )

            ListUserType.CHARACTER_COLLECT,
            ListUserType.PERSON_COLLECT,
            ListUserType.SUBJECT_COLLECT,
            -> ZenEmptySpec(
                icon = Res.drawable.ic_person,
                titleRes = Res.string.empty_collectors_title,
                subtitleRes = Res.string.empty_collectors_subtitle,
                primaryAction = ZenEmptyAction.refresh(),
            )

            else -> ZenEmptySpec(
                icon = Res.drawable.ic_person,
                titleRes = Res.string.empty_friend_title,
                subtitleRes = Res.string.empty_friend_subtitle,
                primaryAction = null,
            )
        }
    }

    StateLazyColumn(
        state = rememberScrollUpLazyListState(),
        modifier = Modifier.fillMaxSize(),
        pagingItems = pagingItems,
        contentPadding = PaddingValues(
            start = ContentMargin,
            end = ContentMargin,
            top = ContentMarginHalf,
            bottom = zenContentBottomPadding(),
        ),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        key = { item, index -> item.user.username.ifBlank { "uid_${item.user.id}_$index" } },
        contentType = { CONTENT_TYPE_FRIEND_ITEM },
        emptySpec = emptySpec,
        loadLayout = {
            SkeletonList(
                count = 10,
                showDivider = false,
                mediaSize = FriendAvatarSize,
                lineCount = 2,
            )
        },
    ) { item, _ ->
        FriendScreenItem(
            item = item,
            onUiEvent = onUiEvent,
        )
    }
}

/**
 * 分组模式下的好友列表，右侧悬浮字母索引栏与列表卡片预留充足安全间距避免文字重叠。
 *
 * @param state 好友分组状态数据。
 * @param onUiEvent UI 导航事件回调。
 */
@Composable
private fun FriendScreenContent(
    state: FriendState,
    onUiEvent: (FriendEvent.UI) -> Unit,
) {
    val listState = rememberScrollUpLazyListState()
    var selectedKey by remember { mutableStateOf<String?>(null) }
    var lastSelectedKey by remember { mutableStateOf("") }
    if (selectedKey != null) {
        lastSelectedKey = selectedKey.orEmpty()
    }
    val hasIndexBar = state.keys.isNotEmpty()
    val endInset: Dp = if (hasIndexBar) FriendIndexListEndInset else ContentMargin

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(
                start = ContentMargin,
                end = endInset,
                top = ContentMarginHalf,
                bottom = zenContentBottomPadding(),
            ),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            state.friends.fastForEach { item ->
                when (item) {
                    is FriendItem.Header -> {
                        stickyHeader(key = item.title, contentType = CONTENT_TYPE_FRIEND_HEADER) {
                            Text(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surface)
                                    .padding(
                                        start = ContentMarginHalf,
                                        end = ContentMarginHalf,
                                        top = ContentMarginHalf,
                                        bottom = ContentMarginHalf / 2,
                                    ),
                                text = item.title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    is FriendItem.Friend -> {
                        item(key = item.friend.user.username, contentType = CONTENT_TYPE_FRIEND_ITEM) {
                            FriendScreenItem(
                                item = item.friend,
                                onUiEvent = onUiEvent,
                            )
                        }
                    }
                }
            }
        }

        if (hasIndexBar) {
            FriendAlphabetIndexBar(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(
                        top = ContentMarginHalf,
                        end = FriendIndexBarEndPadding,
                        bottom = zenContentBottomPadding(),
                    ),
                keys = state.keys,
                listState = listState,
                state = state,
                selectedKey = selectedKey,
                onSelectedKeyChange = { selectedKey = it },
            )
        }

        AnimatedVisibility(
            visible = selectedKey != null,
            modifier = Modifier.align(Alignment.Center),
            enter = fadeIn(tween(durationMillis = 120)) + scaleIn(
                initialScale = 0.85f,
                animationSpec = tween(durationMillis = 120),
            ),
            exit = fadeOut(tween(durationMillis = 100)) + scaleOut(
                targetScale = 0.85f,
                animationSpec = tween(durationMillis = 100),
            ),
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = lastSelectedKey,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

/**
 * 保存索引栏当前活动的滚动协程任务，避免频繁取消与重启触发额外重组。
 */
private class IndexBarScrollJobHolder {
    var job: Job? = null
}

/**
 * 根据纵坐标计算命中的字母索引键。
 *
 * @param keys 索引字母列表。
 * @param containerHeightPx 索引栏容器高度（px）。
 * @param offsetY 指针相对索引栏顶部的纵坐标（px）。
 */
internal fun resolveAlphabetIndexKey(
    keys: List<String>,
    containerHeightPx: Int,
    offsetY: Float,
): String? {
    if (keys.isEmpty() || containerHeightPx <= 0) return null
    val index = (offsetY / (containerHeightPx.toFloat() / keys.size))
        .toInt()
        .coerceIn(0, keys.lastIndex)
    return keys[index]
}

/**
 * 字母索引栏纵向拖拽去重器，仅在命中的字母键发生变化时发射新键。
 */
internal class AlphabetScrubDeduplicator {
    var lastKey: String? = null
        private set

    /**
     * 处理一次拖拽纵坐标采样，若命中的字母键与上次不同则返回新键，否则返回 `null`。
     *
     * @param keys 索引字母列表。
     * @param containerHeightPx 索引栏容器高度（px）。
     * @param offsetY 指针相对索引栏顶部的纵坐标（px）。
     */
    fun onPosition(
        keys: List<String>,
        containerHeightPx: Int,
        offsetY: Float,
    ): String? {
        val key = resolveAlphabetIndexKey(keys, containerHeightPx, offsetY) ?: return null
        if (key == lastKey) return null
        lastKey = key
        return key
    }

    /**
     * 重置去重状态，供拖拽结束或取消时调用。
     */
    fun reset() {
        lastKey = null
    }
}

/**
 * 右侧悬浮字母索引胶囊栏。
 *
 * @param keys 索引字母列表。
 * @param listState 关联的列表滚动状态。
 * @param state 好友分组状态数据。
 * @param selectedKey 当前拖拽选中的字母。
 * @param onSelectedKeyChange 选中字母变更回调。
 * @param modifier 外部修饰符。
 */
@Composable
private fun FriendAlphabetIndexBar(
    keys: List<String>,
    listState: LazyListState,
    state: FriendState,
    selectedKey: String?,
    onSelectedKeyChange: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val currentState by rememberUpdatedState(state)
    val currentOnSelectedKeyChange by rememberUpdatedState(onSelectedKeyChange)
    val currentFeedback by rememberUpdatedState(LocalHapticFeedback.current)
    val scrollJobHolder = remember { IndexBarScrollJobHolder() }

    Column(
        modifier = modifier
            .width(FriendIndexBarWidth)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape)
            .pointerInput(keys) {
                detectTapGestures(onTap = { offset ->
                    val key = resolveAlphabetIndexKey(
                        keys = keys,
                        containerHeightPx = size.height,
                        offsetY = offset.y,
                    ) ?: return@detectTapGestures
                    currentFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scrollJobHolder.job?.cancel()
                    scrollJobHolder.job = scope.launch {
                        scrollToKey(listState, currentState, key)
                    }
                })
            }
            .pointerInput(keys) {
                val deduplicator = AlphabetScrubDeduplicator()
                detectVerticalDragGestures(
                    onDragStart = { offset ->
                        val key = deduplicator.onPosition(
                            keys = keys,
                            containerHeightPx = size.height,
                            offsetY = offset.y,
                        )
                        if (key != null) {
                            currentFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentOnSelectedKeyChange(key)
                            scrollJobHolder.job?.cancel()
                            scrollJobHolder.job = scope.launch {
                                scrollToKey(listState, currentState, key)
                            }
                        }
                    },
                    onVerticalDrag = { change, _ ->
                        val key = deduplicator.onPosition(
                            keys = keys,
                            containerHeightPx = size.height,
                            offsetY = change.position.y,
                        )
                        if (key != null) {
                            currentFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentOnSelectedKeyChange(key)
                            scrollJobHolder.job?.cancel()
                            scrollJobHolder.job = scope.launch {
                                scrollToKey(listState, currentState, key)
                            }
                        }
                    },
                    onDragEnd = {
                        deduplicator.reset()
                        currentOnSelectedKeyChange(null)
                    },
                    onDragCancel = {
                        deduplicator.reset()
                        currentOnSelectedKeyChange(null)
                    },
                )
            }
            .padding(vertical = ContentMarginHalf / 2),
    ) {
        keys.fastForEach { letter ->
            val isSelected = selectedKey == letter
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    modifier = Modifier.padding(vertical = 1.dp),
                    text = letter,
                    maxLines = 1,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        textAlign = TextAlign.Center,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    ),
                )
            }
        }
    }
}

/**
 * 单个好友/用户无边框色阶卡片项。
 *
 * @param item 用户展示模型。
 * @param onUiEvent UI 导航事件回调。
 */
@Composable
private fun FriendScreenItem(
    item: ComposeUserDisplay,
    onUiEvent: (FriendEvent.UI) -> Unit,
) {
    ZenEditorialCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = { onUiEvent(FriendEvent.UI.OnNavScreen(Screen.UserDetail(item.user.username))) },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ContentMargin, vertical = ContentMarginHalf + 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf + 4.dp),
        ) {
            FriendAvatar(
                url = item.user.avatar.displaySmallImage.ifBlank { userImage(item.user.username, type = "medium") },
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = item.user.nickname,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Medium,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (item.user.sign.isNotBlank()) {
                    Text(
                        text = item.user.sign,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (item.user.id != 0L) {
                Text(
                    text = "UID: ${item.user.id}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * 带柔和色调人物图标占位的好友头像。
 *
 * @param url 头像图片地址。
 * @param modifier 外部修饰符。
 */
@Composable
private fun FriendAvatar(
    url: String,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialTheme.shapes.small
    Box(
        modifier = modifier
            .size(FriendAvatarSize)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            modifier = Modifier.size(22.dp),
            imageVector = vectorResource(Res.drawable.ic_person),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
        )
        if (url.isNotBlank()) {
            StateImage(
                modifier = Modifier.fillMaxSize(),
                model = url,
                shape = shape,
                containerColor = Color.Transparent,
            )
        }
    }
}

/**
 * 将列表滚动至指定字母分组标题位置。
 *
 * @param listState 列表滚动状态。
 * @param state 好友分组状态数据。
 * @param key 目标字母标题。
 */
private suspend fun scrollToKey(
    listState: LazyListState,
    state: FriendState,
    key: String,
) {
    val index = state.friends.indexOfFirst {
        it is FriendItem.Header && it.title == key
    }
    if (index != -1) {
        listState.scrollToItem(index)
    }
}
