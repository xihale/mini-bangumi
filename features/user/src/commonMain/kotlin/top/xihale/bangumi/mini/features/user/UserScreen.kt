package top.xihale.bangumi.mini.features.user

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.orbitmvi.orbit.compose.collectAsState
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_blog
import top.xihale.bangumi.mini.core_resource.resources.global_cancel
import top.xihale.bangumi.mini.core_resource.resources.global_collection
import top.xihale.bangumi.mini.core_resource.resources.global_friend
import top.xihale.bangumi.mini.core_resource.resources.global_group
import top.xihale.bangumi.mini.core_resource.resources.ic_refresh
import top.xihale.bangumi.mini.core_resource.resources.ic_section_mail
import top.xihale.bangumi.mini.core_resource.resources.profile_joined_at
import top.xihale.bangumi.mini.core_resource.resources.profile_no_sign
import top.xihale.bangumi.mini.core_resource.resources.user_action_add_friend
import top.xihale.bangumi.mini.core_resource.resources.user_action_block
import top.xihale.bangumi.mini.core_resource.resources.user_action_remove_friend
import top.xihale.bangumi.mini.core_resource.resources.user_action_send_pm
import top.xihale.bangumi.mini.core_resource.resources.user_action_unblock
import top.xihale.bangumi.mini.core_resource.resources.user_block_confirm
import top.xihale.bangumi.mini.core_resource.resources.user_block_title
import top.xihale.bangumi.mini.core_resource.resources.user_pm_body_hint
import top.xihale.bangumi.mini.core_resource.resources.user_pm_body_label
import top.xihale.bangumi.mini.core_resource.resources.user_pm_send_action
import top.xihale.bangumi.mini.core_resource.resources.user_pm_sheet_title
import top.xihale.bangumi.mini.core_resource.resources.user_pm_subject_hint
import top.xihale.bangumi.mini.core_resource.resources.user_pm_subject_label
import top.xihale.bangumi.mini.core_resource.resources.user_relationship_retry
import top.xihale.bangumi.mini.core_resource.resources.user_remove_friend_confirm
import top.xihale.bangumi.mini.core_resource.resources.user_remove_friend_title
import top.xihale.bangumi.mini.core_resource.resources.user_status_blocked
import top.xihale.bangumi.mini.features.user.business.RelationshipStatus
import top.xihale.bangumi.mini.features.user.business.UserEvent
import top.xihale.bangumi.mini.features.user.business.UserSideEffect
import top.xihale.bangumi.mini.features.user.business.UserState
import top.xihale.bangumi.mini.features.user.business.UserViewModel
import top.xihale.bangumi.mini.features.user.collection.ComposeZenCollectionState
import top.xihale.bangumi.mini.features.user.page.UserBioScreen
import top.xihale.bangumi.mini.features.user.page.UserBlogScreen
import top.xihale.bangumi.mini.features.user.page.UserCollectionScreen
import top.xihale.bangumi.mini.features.user.page.UserFriendScreen
import top.xihale.bangumi.mini.features.user.page.UserGroupScreen
import top.xihale.bangumi.mini.features.user.page.UserMainScreen
import top.xihale.bangumi.mini.features.user.page.UserStateScreen
import top.xihale.bangumi.mini.features.user.page.UserTimelineScreen
import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.ButtonType
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.ProfileMenu
import top.xihale.bangumi.mini.shared.core.utils.formatDate
import top.xihale.bangumi.mini.shared.ui.component.action.LocalActionHandler
import top.xihale.bangumi.mini.shared.ui.component.chip.DropMenuActionButton
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.BgmAlertDialog
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.rememberAlertDialogState
import top.xihale.bangumi.mini.shared.ui.component.dialog.sheet.BottomSheetDialog
import top.xihale.bangumi.mini.shared.ui.component.dialog.sheet.BottomSheetDialogState
import top.xihale.bangumi.mini.shared.ui.component.dialog.sheet.rememberSheetDialogState
import top.xihale.bangumi.mini.shared.ui.component.layout.BgmCollapsingScaffold
import top.xihale.bangumi.mini.shared.ui.component.layout.BgmCollapsingTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.layout.CollapseOnNonInitialPageEffect
import top.xihale.bangumi.mini.shared.ui.component.layout.rememberCollapsingScaffoldState
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonBox
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonChipRow
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonCircle
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonLine
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonList
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonSubjectGrid
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.pager.BgmTabHorizontalPager
import top.xihale.bangumi.mini.shared.ui.component.pager.rememberPagerState
import top.xihale.bangumi.mini.shared.ui.component.tab.rememberButtonTypeMenu
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import top.xihale.bangumi.mini.shared.ui.view.subject.LocalSubjectQuickCollectWithType
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenProfileHeroHeader

/**
 * 用户空间详情页路由入口，绑定 [UserViewModel] 状态与副作用。
 *
 * @param args 路由参数，包含目标用户名与默认标签页。
 * @param viewModel 用户主页 ViewModel。
 * @param onNavUp 返回上一页回调。
 * @param onNavScreen 跳转目标页面回调。
 */
@Composable
fun UserRoute(
    args: Screen.UserDetail,
    viewModel: UserViewModel,
    onNavUp: () -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    val baseState by viewModel.collectAsState()
    val pmSheetState = rememberSheetDialogState()
    val quickCollectWithType = LocalSubjectQuickCollectWithType.current

    viewModel.collectBaseSideEffect { sideEffect ->
        when (sideEffect) {
            UserSideEffect.OnPmSent -> pmSheetState.dismiss()
            is UserSideEffect.OpenCompletionDialog -> {
                quickCollectWithType(sideEffect.subject, CollectionType.DONE)
            }
        }
    }

    UserScreen(
        uiState = baseState,
        collectionStateFlow = viewModel.collectionState,
        initialTab = args.tab,
        pmSheetState = pmSheetState,
        onActionEvent = viewModel::onEvent,
        onUiEvent = {
            when (it) {
                is UserEvent.UI.OnNavUp -> onNavUp()
                is UserEvent.UI.OnNavScreen -> onNavScreen(it.screen)
            }
        },
    )
}

/**
 * 用户空间主界面，复用紧凑型 [ZenProfileHeroHeader]（内置 `.matchParentSize()` 遮罩保证对比度）
 * 与统一胶囊标签分页容器 [BgmTabHorizontalPager]。
 *
 * @param uiState 页面状态包装器。
 * @param collectionStateFlow 收藏 Tab 独立状态流，仅透传至收藏页本地订阅。
 * @param initialTab 初始打开的用户空间标签类型，见 [ProfileMenu]。
 * @param onUiEvent UI 导航事件回调。
 * @param onActionEvent 业务动作事件回调。
 */
@Composable
private fun UserScreen(
    uiState: UiState<UserState>,
    collectionStateFlow: StateFlow<ComposeZenCollectionState>,
    @ProfileMenu initialTab: Int,
    pmSheetState: BottomSheetDialogState = rememberSheetDialogState(),
    onUiEvent: (UserEvent.UI) -> Unit,
    onActionEvent: (UserEvent.Action) -> Unit,
) {
    val scrollState = rememberScrollState()
    val collapsingState = rememberCollapsingScaffoldState()
    val removeFriendDialogState = rememberAlertDialogState()
    val blockUserDialogState = rememberAlertDialogState()
    val displayName = uiState.data.user.nickname.ifBlank {
        uiState.data.user.username.ifBlank { uiState.data.username }
    }
    val tabs = uiState.data.rememberTabs()
    val initialPage = remember(initialTab, tabs) {
        val idx = tabs.indexOfFirst { it.type == initialTab }
        if (idx >= 0) idx else 0
    }
    val pagerState = rememberPagerState(
        initialPage = initialPage.coerceAtLeast(0),
        pageCount = { tabs.size }
    )
    val scope = rememberCoroutineScope()

    CollapseOnNonInitialPageEffect(
        pagerState = pagerState,
        collapsingState = collapsingState,
    )

    BgmCollapsingScaffold(
        modifier = Modifier.fillMaxSize(),
        state = scrollState,
        collapsingState = collapsingState,
        topBar = { progressProvider ->
            BgmCollapsingTopAppBar(
                title = uiState.data.user.nickname,
                progressProvider = progressProvider,
                actions = {
                    uiState.data.run {
                        val actionHandler = LocalActionHandler.current

                        DropMenuActionButton(
                            options = rememberButtonTypeMenu(
                                key = Pair(canShowSocialActions, relationshipStatus),
                            ) {
                                val loadedStatus = relationshipStatus as? RelationshipStatus.Loaded
                                if (canShowSocialActions && loadedStatus != null && !loadedStatus.isBlocked) {
                                    add(if (loadedStatus.isFriend) ButtonType.RemoveFriend else ButtonType.AddFriend)
                                    add(ButtonType.SendPm)
                                }
                                add(ButtonType.Share)
                                add(ButtonType.CopyLink)
                                add(ButtonType.OpenInBrowser)
                                if (canShowSocialActions && loadedStatus != null) {
                                    add(if (loadedStatus.isBlocked) ButtonType.UnblockUser else ButtonType.BlockUser)
                                }
                            },
                        ) { item ->
                            when (item.type) {
                                ButtonType.AddFriend -> if (!isRelationshipBusy) {
                                    onActionEvent(UserEvent.Action.OnAddFriend)
                                }
                                ButtonType.RemoveFriend -> if (!isRelationshipBusy) {
                                    removeFriendDialogState.show()
                                }
                                ButtonType.SendPm -> if (!isSendingPm) {
                                    pmSheetState.show()
                                }
                                ButtonType.BlockUser -> if (!isRelationshipBusy) {
                                    blockUserDialogState.show()
                                }
                                ButtonType.UnblockUser -> if (!isRelationshipBusy) {
                                    onActionEvent(UserEvent.Action.OnUnblockUser)
                                }
                                ButtonType.Share -> actionHandler.shareContent(user.shareUrl)
                                ButtonType.OpenInBrowser -> actionHandler.openInBrowser(user.shareUrl)
                                ButtonType.CopyLink -> actionHandler.copyContent(user.shareUrl)
                                else -> Unit
                            }
                        }
                    }
                },
                onNavigationClick = { onUiEvent(UserEvent.UI.OnNavUp) }
            )
        },
        collapse = { padding ->
            uiState.data.run {
                UserScreenHeader(
                    state = this,
                    padding = padding,
                    isLoading = uiState.status == PageStatus.Loading && user.nickname.isBlank() && user.sign.isBlank(),
                    onFriendClick = {
                        if (isFriend) {
                            removeFriendDialogState.show()
                        } else {
                            onActionEvent(UserEvent.Action.OnAddFriend)
                        }
                    },
                    onSendPmClick = { pmSheetState.show() },
                    onUnblockClick = { onActionEvent(UserEvent.Action.OnUnblockUser) },
                    onRetryRelationshipClick = { onActionEvent(UserEvent.Action.OnRetryRelationship) },
                    onSelectTab = { targetMenu ->
                        val targetIndex = tabs.indexOfFirst { it.type == targetMenu }
                        if (targetIndex >= 0) {
                            scope.launch { pagerState.animateScrollToPage(targetIndex) }
                        }
                    },
                )
            }
        }
    ) { _ ->
        StateLayout(
            modifier = Modifier.fillMaxSize(),
            uiState = uiState,
            loadingContent = { UserScreenBodySkeleton() },
        ) { state ->
            UserScreenContent(
                state = state,
                collectionStateFlow = collectionStateFlow,
                initialTab = initialTab,
                pagerState = pagerState,
                onUiEvent = onUiEvent,
                onActionEvent = onActionEvent,
            )
        }
    }

    BgmAlertDialog(
        state = removeFriendDialogState,
        title = stringResource(Res.string.user_remove_friend_title),
        text = stringResource(Res.string.user_remove_friend_confirm, displayName),
        confirm = stringResource(Res.string.user_action_remove_friend),
        onConfirm = { onActionEvent(UserEvent.Action.OnRemoveFriend) },
    )

    BgmAlertDialog(
        state = blockUserDialogState,
        title = stringResource(Res.string.user_block_title),
        text = stringResource(Res.string.user_block_confirm, displayName),
        confirm = stringResource(Res.string.user_action_block),
        onConfirm = { onActionEvent(UserEvent.Action.OnBlockUser) },
    )

    UserPmComposeSheet(
        state = pmSheetState,
        recipientName = displayName,
        isSending = uiState.data.isSendingPm,
        onSend = { title, body ->
            onActionEvent(UserEvent.Action.OnSendPrivateMessage(title = title, body = body))
        },
    )
}

/**
 * 用户空间头部，使用统一的 [ZenProfileHeroHeader] 修复模糊横幅文字可读性并展示四项核心统计。
 *
 * @param state 当前用户主页状态。
 * @param padding 折叠脚手架提供的安全区内边距。
 * @param isLoading 是否处于首次加载无缓存态。
 * @param onFriendClick 点击添加或解除好友按钮回调。
 * @param onSendPmClick 点击发送私信按钮回调。
 * @param onUnblockClick 点击内联取消绝交按钮回调。
 * @param onRetryRelationshipClick 点击社交关系加载失败重试按钮回调。
 * @param onSelectTab 点击头部统计指标跳转对应页签回调。
 */
@Composable
private fun UserScreenHeader(
    state: UserState,
    padding: PaddingValues,
    isLoading: Boolean = false,
    onFriendClick: () -> Unit = {},
    onSendPmClick: () -> Unit = {},
    onUnblockClick: () -> Unit = {},
    onRetryRelationshipClick: () -> Unit = {},
    onSelectTab: (Int) -> Unit = {},
) {
    if (isLoading) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 240.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            MaterialTheme.colorScheme.surface,
                        ),
                    ),
                ),
        ) {
            UserScreenHeaderSkeleton(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(padding)
                    .padding(horizontal = ContentMargin, vertical = ContentMarginHalf + 4.dp),
            )
        }
        return
    }

    val coverImage = state.user.roomPic.ifBlank { state.user.avatar.displayMediumImage }
    val footerText = listOfNotNull(
        state.user.location.takeIf { it.isNotBlank() },
        state.user.joinedAt.takeIf { it > 0 }?.let {
            stringResource(
                Res.string.profile_joined_at,
                it.formatDate("yyyy-MM-dd"),
            )
        },
    ).joinToString(" · ")

    ZenProfileHeroHeader(
        bannerModel = coverImage,
        avatarModel = state.user.avatar.displayMediumImage,
        title = state.user.nickname.ifBlank { state.username },
        subtitle = "@${state.user.username.ifBlank { state.username }}",
        bio = state.user.sign.ifBlank { stringResource(Res.string.profile_no_sign) },
        footerText = footerText.takeIf { it.isNotBlank() },
        contentPadding = padding,
        minHeight = 240.dp,
        avatarSize = 68.dp,
        actionSlot = if (state.canShowSocialActions) {
            {
                UserScreenHeaderActions(
                    relationshipStatus = state.relationshipStatus,
                    isRelationshipBusy = state.isRelationshipBusy,
                    isSendingPm = state.isSendingPm,
                    onFriendClick = onFriendClick,
                    onSendPmClick = onSendPmClick,
                    onUnblockClick = onUnblockClick,
                    onRetryRelationshipClick = onRetryRelationshipClick,
                )
            }
        } else {
            null
        },
        metricsSlot = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            ) {
                UserScreenHeaderMetric(
                    modifier = Modifier.weight(1f),
                    value = state.user.stats.subject.all.total.toString(),
                    label = stringResource(Res.string.global_collection),
                    onClick = { onSelectTab(ProfileMenu.COLLECTION) },
                )
                UserScreenHeaderMetric(
                    modifier = Modifier.weight(1f),
                    value = state.user.stats.friend.toString(),
                    label = stringResource(Res.string.global_friend),
                    onClick = { onSelectTab(ProfileMenu.FRIEND) },
                )
                UserScreenHeaderMetric(
                    modifier = Modifier.weight(1f),
                    value = state.user.stats.group.toString(),
                    label = stringResource(Res.string.global_group),
                    onClick = { onSelectTab(ProfileMenu.GROUP) },
                )
                UserScreenHeaderMetric(
                    modifier = Modifier.weight(1f),
                    value = state.user.stats.blog.toString(),
                    label = stringResource(Res.string.global_blog),
                    onClick = { onSelectTab(ProfileMenu.BLOG) },
                )
            }
        },
    )
}

/**
 * 用户头部统计指标项，启用等宽数字避免数值刷新抖动。
 *
 * @param value 指标数值文本。
 * @param label 指标名称。
 * @param modifier 外部修饰符。
 * @param onClick 点击指标回调，非空时支持点击跳转对应标签页。
 */
@Composable
private fun UserScreenHeaderMetric(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val clickableModifier = if (onClick != null) {
        Modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
    } else {
        Modifier
    }
    Column(modifier = modifier.then(clickableModifier)) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.tabularNums().copy(
                fontWeight = FontWeight.SemiBold,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * 他人主页头部社交快捷按钮组，按 [RelationshipStatus] 明确展示加载占位、重试芯片、已绝交状态与常规社交入口。
 *
 * @param relationshipStatus 目标用户的社交关系加载状态机。
 * @param isRelationshipBusy 是否正在执行关系变更请求。
 * @param isSendingPm 是否正在发送私信。
 * @param onFriendClick 点击好友切换按钮回调。
 * @param onSendPmClick 点击发私信图标按钮回调。
 * @param onUnblockClick 点击内联取消绝交按钮回调。
 * @param onRetryRelationshipClick 点击加载失败重试按钮回调。
 */
@Composable
private fun UserScreenHeaderActions(
    relationshipStatus: RelationshipStatus,
    isRelationshipBusy: Boolean,
    isSendingPm: Boolean,
    onFriendClick: () -> Unit,
    onSendPmClick: () -> Unit,
    onUnblockClick: () -> Unit,
    onRetryRelationshipClick: () -> Unit,
) {
    when (relationshipStatus) {
        RelationshipStatus.Loading -> {
            val placeholderColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f)
            SkeletonBox(
                modifier = Modifier
                    .width(76.dp)
                    .height(34.dp),
                shape = MaterialTheme.shapes.small,
                color = placeholderColor,
            )
            SkeletonCircle(
                size = 36.dp,
                color = placeholderColor,
            )
        }

        RelationshipStatus.Failed -> {
            OutlinedButton(
                modifier = Modifier.heightIn(min = 34.dp),
                shape = CircleShape,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                contentPadding = PaddingValues(horizontal = ContentMarginHalf + 4.dp, vertical = ContentMarginHalf / 2),
                onClick = onRetryRelationshipClick,
            ) {
                Icon(
                    modifier = Modifier.size(15.dp),
                    imageVector = vectorResource(Res.drawable.ic_refresh),
                    contentDescription = null,
                )
                Spacer(modifier = Modifier.width(ContentMarginHalf / 2))
                Text(
                    text = stringResource(Res.string.user_relationship_retry),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                )
            }
        }

        is RelationshipStatus.Loaded -> {
            if (relationshipStatus.isBlocked) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ) {
                    Text(
                        modifier = Modifier.padding(
                            horizontal = ContentMarginHalf + 2.dp,
                            vertical = ContentMarginHalf / 2,
                        ),
                        text = stringResource(Res.string.user_status_blocked),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                    )
                }
                OutlinedButton(
                    modifier = Modifier.heightIn(min = 32.dp),
                    enabled = !isRelationshipBusy,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    contentPadding = PaddingValues(
                        horizontal = ContentMarginHalf + 4.dp,
                        vertical = ContentMarginHalf / 2,
                    ),
                    onClick = onUnblockClick,
                ) {
                    Text(
                        text = stringResource(Res.string.user_action_unblock),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }
            } else {
                val buttonModifier = Modifier.heightIn(min = 34.dp)
                val buttonPadding = PaddingValues(horizontal = ContentMargin, vertical = ContentMarginHalf / 2)
                if (relationshipStatus.isFriend) {
                    OutlinedButton(
                        modifier = buttonModifier,
                        enabled = !isRelationshipBusy,
                        shape = MaterialTheme.shapes.small,
                        contentPadding = buttonPadding,
                        onClick = onFriendClick,
                    ) {
                        Text(
                            text = stringResource(Res.string.user_action_remove_friend),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                        )
                    }
                } else {
                    FilledTonalButton(
                        modifier = buttonModifier,
                        enabled = !isRelationshipBusy,
                        shape = MaterialTheme.shapes.small,
                        contentPadding = buttonPadding,
                        onClick = onFriendClick,
                    ) {
                        Text(
                            text = stringResource(Res.string.user_action_add_friend),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                        )
                    }
                }
                FilledTonalIconButton(
                    modifier = Modifier.size(36.dp),
                    enabled = !isSendingPm,
                    onClick = onSendPmClick,
                ) {
                    Icon(
                        modifier = Modifier.size(18.dp),
                        imageVector = vectorResource(Res.drawable.ic_section_mail),
                        contentDescription = stringResource(Res.string.user_action_send_pm),
                    )
                }
            }
        }
    }
}

/**
 * 他人主页新私信撰写底部弹窗，包含标题、正文输入校验与提交状态保护。
 *
 * @param state 底部弹窗显示状态。
 * @param recipientName 收件人展示名称。
 * @param isSending 是否正在提交私信请求。
 * @param onSend 提交标题与正文回调。
 */
@Composable
private fun UserPmComposeSheet(
    state: BottomSheetDialogState,
    recipientName: String,
    isSending: Boolean,
    onSend: (title: String, body: String) -> Unit,
) {
    var subject by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    val formScrollState = rememberScrollState()
    val bodyFocusRequester = remember { FocusRequester() }

    LaunchedEffect(state.showing) {
        if (!state.showing) {
            subject = ""
            body = ""
            formScrollState.scrollTo(0)
        }
    }

    BottomSheetDialog(
        state = state,
        sheetGesturesEnabled = !isSending,
        onDismissRequest = { if (!isSending) state.dismiss() },
    ) {
        val textFieldColors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = ContentMargin)
                .padding(bottom = ContentMargin),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            Text(
                text = stringResource(Res.string.user_pm_sheet_title, recipientName),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(formScrollState),
                verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            ) {
                TextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = subject,
                    onValueChange = { subject = it.take(80) },
                    enabled = !isSending,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(
                        onNext = { bodyFocusRequester.requestFocus() },
                    ),
                    label = { Text(stringResource(Res.string.user_pm_subject_label)) },
                    placeholder = { Text(stringResource(Res.string.user_pm_subject_hint)) },
                    shape = MaterialTheme.shapes.medium,
                    colors = textFieldColors,
                )

                TextField(
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(bodyFocusRequester),
                    value = body,
                    onValueChange = { body = it.take(1000) },
                    enabled = !isSending,
                    minLines = 4,
                    maxLines = 8,
                    label = { Text(stringResource(Res.string.user_pm_body_label)) },
                    placeholder = { Text(stringResource(Res.string.user_pm_body_hint)) },
                    shape = MaterialTheme.shapes.medium,
                    colors = textFieldColors,
                )
            }

            Spacer(modifier = Modifier.height(ContentMarginHalf / 2))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    enabled = !isSending,
                    shape = MaterialTheme.shapes.small,
                    onClick = { state.dismiss() },
                ) {
                    Text(stringResource(Res.string.global_cancel))
                }
                Button(
                    enabled = !isSending && subject.isNotBlank() && body.isNotBlank(),
                    shape = MaterialTheme.shapes.small,
                    onClick = { onSend(subject, body) },
                ) {
                    if (isSending) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Text(stringResource(Res.string.user_pm_send_action))
                    }
                }
            }
        }
    }
}

/**
 * 用户空间分页主体容器，统一使用 [BgmTabHorizontalPager] 渲染无裁切胶囊标签栏。
 *
 * @param state 当前用户主页状态。
 * @param collectionStateFlow 收藏 Tab 独立状态流，仅由 [UserCollectionScreen] 本地订阅。
 * @param initialTab 初始页签类型。
 * @param pagerState 分页控制器状态。
 * @param onUiEvent UI 导航事件回调。
 * @param onActionEvent 业务动作事件回调。
 */
@Composable
private fun UserScreenContent(
    state: UserState,
    collectionStateFlow: StateFlow<ComposeZenCollectionState>,
    @ProfileMenu initialTab: Int,
    pagerState: PagerState,
    onUiEvent: (UserEvent.UI) -> Unit,
    onActionEvent: (UserEvent.Action) -> Unit,
) {
    val tabs = state.rememberTabs()
    val initialPage = remember(initialTab, tabs) {
        val idx = tabs.indexOfFirst { it.type == initialTab }
        if (idx >= 0) idx else 0
    }
    val scope = rememberCoroutineScope()
    val collectionPageIndex = remember(tabs) { tabs.indexOfFirst { it.type == ProfileMenu.COLLECTION } }

    LaunchedEffect(pagerState.currentPage, tabs) {
        if (tabs.getOrNull(pagerState.currentPage)?.type == ProfileMenu.STATE) {
            onActionEvent(UserEvent.Action.OnLoadRatingStats)
        }
    }

    BgmTabHorizontalPager(
        modifier = Modifier.fillMaxSize(),
        tabs = tabs,
        initialPage = initialPage,
        pagerState = pagerState,
    ) {
        when (tabs[it].type) {
            ProfileMenu.TIME_MACHINE -> UserMainScreen(
                state = state,
                onUiEvent = onUiEvent,
                onActionEvent = onActionEvent,
                onOpenCollection = { subjectType ->
                    onActionEvent(UserEvent.Action.OnChangeSubjectTypeFilter(subjectType))
                    if (collectionPageIndex >= 0) {
                        scope.launch { pagerState.animateScrollToPage(collectionPageIndex) }
                    }
                }
            )

            ProfileMenu.BIO -> UserBioScreen(state, onUiEvent, onActionEvent)
            ProfileMenu.TIMELINE -> UserTimelineScreen(state, onUiEvent, onActionEvent)
            ProfileMenu.GROUP -> UserGroupScreen(state, onUiEvent, onActionEvent)
            ProfileMenu.BLOG -> UserBlogScreen(state, onUiEvent, onActionEvent)
            ProfileMenu.COLLECTION -> UserCollectionScreen(state, collectionStateFlow, onUiEvent, onActionEvent)
            ProfileMenu.STATE -> UserStateScreen(state, onUiEvent, onActionEvent)
            ProfileMenu.FRIEND -> UserFriendScreen(state, onUiEvent, onActionEvent)
            else -> Unit
        }
    }
}

/**
 * 用户详情页折叠头部静态骨架屏，匹配头像、昵称、签名与四项统计指标布局。
 *
 * @param modifier 外部修饰符。
 */
@Composable
private fun UserScreenHeaderSkeleton(modifier: Modifier = Modifier) {
    val blockColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f)
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ContentMargin),
        ) {
            SkeletonCircle(size = 68.dp, color = blockColor)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            ) {
                SkeletonLine(height = 22.dp, fraction = 0.56f, color = blockColor)
                SkeletonLine(height = 14.dp, fraction = 0.36f, color = blockColor)
            }
        }
        SkeletonLine(height = 14.dp, fraction = 0.85f, color = blockColor)
        Row(modifier = Modifier.fillMaxWidth()) {
            repeat(4) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(ContentMarginHalf / 2),
                ) {
                    SkeletonLine(height = 18.dp, fraction = 0.45f, color = blockColor)
                    SkeletonLine(height = 12.dp, fraction = 0.62f, color = blockColor)
                }
            }
        }
        SkeletonLine(
            modifier = Modifier.width(160.dp).height(12.dp),
            height = 12.dp,
            fraction = 1f,
            color = blockColor,
        )
    }
}

/**
 * 用户详情页内容区静态骨架屏，包含胶囊标签栏占位条、网格卡片区块与动态列表占位。
 */
@Composable
private fun UserScreenBodySkeleton() {
    Column(modifier = Modifier.fillMaxSize()) {
        SkeletonChipRow(
            count = 5,
            chipWidth = 60.dp,
            chipHeight = 34.dp,
            contentPadding = PaddingValues(horizontal = ContentMargin, vertical = ContentMarginHalf),
        )
        SkeletonSubjectGrid(
            columns = 3,
            rows = 1,
            contentPadding = PaddingValues(horizontal = ContentMargin, vertical = ContentMargin),
        )
        SkeletonList(
            count = 5,
            showDivider = false,
            mediaSize = 44.dp,
            lineCount = 2,
        )
    }
}

@Composable
@Preview
private fun PreviewUserScreen() {
    PreviewColumn(modifier = Modifier.fillMaxSize()) {
        UserScreen(
            uiState = UiState(UserState()),
            collectionStateFlow = remember { MutableStateFlow(ComposeZenCollectionState()) },
            initialTab = ProfileMenu.TIME_MACHINE,
            onUiEvent = {},
            onActionEvent = {}
        )
    }
}
