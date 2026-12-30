package top.xihale.bangumi.mini.features.main.tab.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import top.xihale.bangumi.mini.shared.ui.platform.component.dialog.HideDialogStatusBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.orbitmvi.orbit.compose.collectAsState
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_cancel
import top.xihale.bangumi.mini.core_resource.resources.global_confirm
import top.xihale.bangumi.mini.core_resource.resources.global_edit
import top.xihale.bangumi.mini.core_resource.resources.global_message
import top.xihale.bangumi.mini.core_resource.resources.global_more
import top.xihale.bangumi.mini.core_resource.resources.global_notification
import top.xihale.bangumi.mini.core_resource.resources.global_settings
import top.xihale.bangumi.mini.core_resource.resources.ic_action_create
import top.xihale.bangumi.mini.core_resource.resources.ic_action_manage_accounts
import top.xihale.bangumi.mini.core_resource.resources.ic_history
import top.xihale.bangumi.mini.core_resource.resources.ic_person
import top.xihale.bangumi.mini.core_resource.resources.ic_process
import top.xihale.bangumi.mini.core_resource.resources.ic_section_appearance
import top.xihale.bangumi.mini.core_resource.resources.ic_section_edit
import top.xihale.bangumi.mini.core_resource.resources.ic_section_mail
import top.xihale.bangumi.mini.core_resource.resources.ic_section_menu
import top.xihale.bangumi.mini.core_resource.resources.ic_section_notification
import top.xihale.bangumi.mini.core_resource.resources.ic_section_settings
import top.xihale.bangumi.mini.core_resource.resources.ic_time
import top.xihale.bangumi.mini.core_resource.resources.login_first_tip
import top.xihale.bangumi.mini.core_resource.resources.profile_default_username
import top.xihale.bangumi.mini.core_resource.resources.publish_title_blog
import top.xihale.bangumi.mini.core_resource.resources.settings_logout
import top.xihale.bangumi.mini.core_resource.resources.settings_logout_desc
import top.xihale.bangumi.mini.core_resource.resources.settings_theme
import top.xihale.bangumi.mini.features.main.tab.profile.business.ProfileEvent
import top.xihale.bangumi.mini.features.main.tab.profile.business.ProfileSideEffect
import top.xihale.bangumi.mini.features.main.tab.profile.business.ProfileState
import top.xihale.bangumi.mini.features.main.tab.profile.business.ProfileViewModel
import top.xihale.bangumi.mini.features.main.tab.profile.page.ProfileBlogScreen
import top.xihale.bangumi.mini.features.main.tab.profile.page.ProfileCollectionScreen
import top.xihale.bangumi.mini.features.main.tab.profile.page.ProfileFriendScreen
import top.xihale.bangumi.mini.features.main.tab.profile.page.ProfileGroupScreen
import top.xihale.bangumi.mini.features.main.tab.profile.page.ProfileIndexScreen
import top.xihale.bangumi.mini.features.main.tab.profile.page.ProfileMonoScreen
import top.xihale.bangumi.mini.features.user.collection.ComposeZenCollectionState
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.ProfileMenu
import top.xihale.bangumi.mini.shared.core.types.ProfileTab
import top.xihale.bangumi.mini.shared.core.types.PublishPostType
import top.xihale.bangumi.mini.shared.data.manager.shared.currentIsLogin
import top.xihale.bangumi.mini.shared.data.manager.shared.currentUnread
import top.xihale.bangumi.mini.shared.data.manager.shared.currentUser
import top.xihale.bangumi.mini.shared.ui.component.divider.BgmHorizontalDivider
import top.xihale.bangumi.mini.shared.ui.component.layout.BgmCollapsingScaffold
import top.xihale.bangumi.mini.shared.ui.component.layout.BgmCollapsingTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.layout.BgmRequireLogin
import top.xihale.bangumi.mini.shared.ui.component.layout.CollapseOnNonInitialPageEffect
import top.xihale.bangumi.mini.shared.ui.component.layout.rememberCollapsingScaffoldState
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonBox
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonChipRow
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonSubjectGrid
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.pager.BgmTabHorizontalPager
import top.xihale.bangumi.mini.shared.ui.component.pager.rememberPagerState
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpScrollState as rememberScrollState
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import top.xihale.bangumi.mini.shared.ui.view.subject.LocalSubjectQuickCollectWithType
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenProfileHeroHeader

/**
 * 个人中心“我的”主路由入口，绑定 [ProfileViewModel] 状态与副作用。
 *
 * @param viewModel 个人中心 ViewModel。
 * @param onNavUp 返回上一页回调。
 * @param onNavScreen 跳转目标页面回调。
 */
@Composable
fun ProfileRoute(
    viewModel: ProfileViewModel,
    onNavUp: () -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    val baseState by viewModel.collectAsState()
    val quickCollectWithType = LocalSubjectQuickCollectWithType.current

    viewModel.collectBaseSideEffect { sideEffect ->
        when (sideEffect) {
            is ProfileSideEffect.OpenCompletionDialog -> {
                quickCollectWithType(sideEffect.subject, CollectionType.DONE)
            }
        }
    }

    ProfileScreen(
        uiState = baseState,
        collectionStateFlow = viewModel.collectionState,
        onActionEvent = viewModel::onEvent,
        onUiEvent = {
            when (it) {
                is ProfileEvent.UI.OnNavUp -> onNavUp()
                is ProfileEvent.UI.OnNavScreen -> onNavScreen(it.screen)
            }
        }
    )
}

/**
 * 个人中心主界面，采用紧凑 [ZenProfileHeroHeader] 折叠头部与统一胶囊标签分页容器。
 *
 * @param uiState 页面状态包装器。
 * @param collectionStateFlow 个人收藏 Tab 独立状态流，仅透传至收藏页本地订阅。
 * @param onUiEvent UI 导航事件回调。
 * @param onActionEvent 业务动作事件回调。
 */
@Composable
private fun ProfileScreen(
    uiState: UiState<ProfileState>,
    collectionStateFlow: StateFlow<ComposeZenCollectionState>,
    onUiEvent: (ProfileEvent.UI) -> Unit,
    onActionEvent: (ProfileEvent.Action) -> Unit,
) {
    val scrollState = rememberScrollState()
    val user = currentUser()
    val isLogin = currentIsLogin()
    val collapsingState = rememberCollapsingScaffoldState()
    val pagerState = rememberPagerState { uiState.data.tabs.size }
    var showLogoutDialog by remember { mutableStateOf(false) }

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
                title = user.nickname,
                progressProvider = progressProvider,
                expandedHeight = 48.dp,
                navigationIcon = {
                    ProfileTopMenuButton(
                        menuItems = uiState.data.topBarMenu,
                        isLogin = isLogin,
                        onSelectUserSpace = { menuType ->
                            val target = if (isLogin) {
                                Screen.UserDetail(user.username, tab = menuType)
                            } else {
                                Screen.SignIn
                            }
                            onUiEvent(ProfileEvent.UI.OnNavScreen(target))
                        },
                        onOpenTheme = { onUiEvent(ProfileEvent.UI.OnNavScreen(Screen.SettingsUi)) },
                        onOpenSettings = { onUiEvent(ProfileEvent.UI.OnNavScreen(Screen.SettingsMain)) },
                        onRequestLogout = { showLogoutDialog = true },
                    )
                },
                actions = {
                    if (isLogin) {
                        val unread = currentUnread()
                        IconButton(
                            onClick = {
                                onUiEvent(
                                    ProfileEvent.UI.OnNavScreen(
                                        Screen.PublishMain(type = PublishPostType.BLOG)
                                    )
                                )
                            }
                        ) {
                            Icon(
                                imageVector = vectorResource(Res.drawable.ic_action_create),
                                contentDescription = stringResource(Res.string.publish_title_blog)
                            )
                        }
                        BadgedBox(
                            badge = {
                                if (unread.notifyCount > 0) {
                                    Badge { Text(text = unread.notifyCount.toString()) }
                                }
                            },
                            content = {
                                IconButton(onClick = { onUiEvent(ProfileEvent.UI.OnNavScreen(Screen.Notification)) }) {
                                    Icon(
                                        painter = painterResource(Res.drawable.ic_section_notification),
                                        contentDescription = stringResource(Res.string.global_notification)
                                    )
                                }
                            }
                        )
                        BadgedBox(
                            badge = {
                                if (unread.pmCount > 0) {
                                    Badge { Text(text = unread.pmCount.toString()) }
                                }
                            },
                            content = {
                                IconButton(onClick = { onUiEvent(ProfileEvent.UI.OnNavScreen(Screen.MessageMain)) }) {
                                    Icon(
                                        painter = painterResource(Res.drawable.ic_section_mail),
                                        contentDescription = stringResource(Res.string.global_message)
                                    )
                                }
                            }
                        )
                    }
                    IconButton(onClick = { onUiEvent(ProfileEvent.UI.OnNavScreen(Screen.SettingsMain)) }) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_section_settings),
                            contentDescription = stringResource(Res.string.global_settings)
                        )
                    }
                },
            )
        },
        collapse = { padding ->
            ProfileScreenHeader(
                padding = padding,
                onUiEvent = onUiEvent,
            )
        }
    ) { _ ->
        StateLayout(
            modifier = Modifier.fillMaxSize(),
            uiState = uiState,
            loadingContent = {
                ProfileScreenSkeleton(tabCount = uiState.data.tabs.size.coerceAtLeast(4))
            },
        ) { state ->
            val scope = rememberCoroutineScope()
            ProfileScreenContent(
                state = state,
                collectionStateFlow = collectionStateFlow,
                pagerState = pagerState,
                onUiEvent = onUiEvent,
                onActionEvent = onActionEvent,
            ) {
                scope.launch { scrollState.animateScrollTo(scrollState.maxValue) }
            }
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = {
                HideDialogStatusBar()
                Text(
                    text = stringResource(Res.string.settings_logout),
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Text(
                    text = stringResource(Res.string.settings_logout_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                Button(
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    onClick = {
                        showLogoutDialog = false
                        onActionEvent(ProfileEvent.Action.OnLogout)
                    },
                ) {
                    Text(text = stringResource(Res.string.global_confirm))
                }
            },
            dismissButton = {
                TextButton(
                    shape = MaterialTheme.shapes.small,
                    onClick = { showLogoutDialog = false },
                ) {
                    Text(text = stringResource(Res.string.global_cancel))
                }
            },
        )
    }
}

/**
 * 个人中心顶栏精简菜单按钮，移除与 Tab 重复的收藏/好友项，集中提供用户空间、外观、设置与退出登录入口。
 *
 * @param menuItems 精简后的用户空间菜单项列表。
 * @param isLogin 当前是否已登录。
 * @param onSelectUserSpace 选择用户空间子页回调。
 * @param onOpenTheme 打开外观主题设置回调。
 * @param onOpenSettings 打开设置中心回调。
 * @param onRequestLogout 点击退出登录回调。
 */
@Composable
private fun ProfileTopMenuButton(
    menuItems: List<ComposeTextTab<Int>>,
    isLogin: Boolean,
    onSelectUserSpace: (Int) -> Unit,
    onOpenTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onRequestLogout: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                painter = painterResource(Res.drawable.ic_section_menu),
                contentDescription = stringResource(Res.string.global_more),
            )
        }
        DropdownMenu(
            expanded = expanded,
            shape = MaterialTheme.shapes.medium,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            onDismissRequest = { expanded = false },
        ) {
            menuItems.forEach { item ->
                DropdownMenuItem(
                    leadingIcon = {
                        Icon(
                            modifier = Modifier.size(20.dp),
                            imageVector = vectorResource(profileMenuIcon(item.type)),
                            contentDescription = null,
                        )
                    },
                    text = { Text(text = item.displayText()) },
                    onClick = {
                        expanded = false
                        onSelectUserSpace(item.type)
                    },
                )
            }
            if (menuItems.isNotEmpty()) {
                BgmHorizontalDivider(modifier = Modifier.padding(vertical = ContentMarginHalf / 2))
            }
            DropdownMenuItem(
                leadingIcon = {
                    Icon(
                        modifier = Modifier.size(20.dp),
                        imageVector = vectorResource(Res.drawable.ic_section_appearance),
                        contentDescription = null,
                    )
                },
                text = { Text(text = stringResource(Res.string.settings_theme)) },
                onClick = {
                    expanded = false
                    onOpenTheme()
                },
            )
            DropdownMenuItem(
                leadingIcon = {
                    Icon(
                        modifier = Modifier.size(20.dp),
                        imageVector = vectorResource(Res.drawable.ic_section_settings),
                        contentDescription = null,
                    )
                },
                text = { Text(text = stringResource(Res.string.global_settings)) },
                onClick = {
                    expanded = false
                    onOpenSettings()
                },
            )
            if (isLogin) {
                BgmHorizontalDivider(modifier = Modifier.padding(vertical = ContentMarginHalf / 2))
                DropdownMenuItem(
                    colors = MenuDefaults.itemColors(
                        textColor = MaterialTheme.colorScheme.error,
                        leadingIconColor = MaterialTheme.colorScheme.error,
                    ),
                    leadingIcon = {
                        Icon(
                            modifier = Modifier.size(20.dp),
                            imageVector = vectorResource(Res.drawable.ic_action_manage_accounts),
                            contentDescription = null,
                        )
                    },
                    text = { Text(text = stringResource(Res.string.settings_logout)) },
                    onClick = {
                        expanded = false
                        onRequestLogout()
                    },
                )
            }
        }
    }
}

private fun profileMenuIcon(@ProfileMenu menuType: Int): DrawableResource = when (menuType) {
    ProfileMenu.TIME_MACHINE -> Res.drawable.ic_history
    ProfileMenu.BIO -> Res.drawable.ic_person
    ProfileMenu.TIMELINE -> Res.drawable.ic_time
    else -> Res.drawable.ic_process
}

/**
 * 个人中心紧凑型折叠头部，复用统一的 [ZenProfileHeroHeader] 并提供编辑账号入口。
 *
 * @param padding 折叠脚手架提供的顶部安全区内边距。
 * @param onUiEvent UI 导航事件回调。
 */
@Composable
private fun ProfileScreenHeader(
    padding: PaddingValues,
    onUiEvent: (ProfileEvent.UI) -> Unit,
) {
    val currentUser = currentUser()
    val isLogin = currentIsLogin()
    val avatar = currentUser.avatar.displayMediumImage
    val defaultUsername = stringResource(Res.string.profile_default_username)

    val compactPadding = PaddingValues(
        top = (padding.calculateTopPadding() - ContentMarginHalf).coerceAtLeast(0.dp),
    )

    ZenProfileHeroHeader(
        bannerModel = avatar,
        avatarModel = avatar,
        title = currentUser.nickname.ifBlank { stringResource(Res.string.login_first_tip) },
        subtitle = "@${currentUser.username.ifBlank { defaultUsername }}",
        contentPadding = compactPadding,
        minHeight = 136.dp,
        avatarSize = 52.dp,
        onAvatarClick = {
            val target = if (isLogin) Screen.SettingsAccount else Screen.SignIn
            onUiEvent(ProfileEvent.UI.OnNavScreen(target))
        },
        avatarOverlay = if (isLogin) {
            {
                Icon(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(20.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                        .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                        .padding(3.5.dp),
                    painter = painterResource(Res.drawable.ic_section_edit),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    contentDescription = stringResource(Res.string.global_edit),
                )
            }
        } else {
            null
        },
    )
}

/**
 * 个人中心登录守卫与分页主体容器。
 *
 * @param state 当前个人中心状态。
 * @param collectionStateFlow 个人收藏 Tab 独立状态流，仅由 [ProfileCollectionScreen] 本地订阅。
 * @param pagerState 标签页分页状态。
 * @param onUiEvent UI 导航事件回调。
 * @param onActionEvent 业务动作事件回调。
 * @param onTabSelected 切换标签回调。
 */
@Composable
private fun ProfileScreenContent(
    state: ProfileState,
    collectionStateFlow: StateFlow<ComposeZenCollectionState>,
    pagerState: PagerState,
    onUiEvent: (ProfileEvent.UI) -> Unit,
    onActionEvent: (ProfileEvent.Action) -> Unit,
    onTabSelected: (Int) -> Unit,
) {
    // 移除外层 verticalScroll，避免与 HorizontalPager 及内部 LazyColumn/LazyVerticalGrid 产生嵌套滚动冲突
    BgmRequireLogin(
        modifier = Modifier.fillMaxSize(),
    ) {
        BgmTabHorizontalPager(
            modifier = Modifier.fillMaxSize(),
            pagerState = pagerState,
            onTabSelected = onTabSelected,
            tabs = state.tabs,
            collapseTabBar = true,
        ) {
            when (state.tabs[it].type) {
                ProfileTab.COLLECTION -> ProfileCollectionScreen(collectionStateFlow, onUiEvent, onActionEvent)
                ProfileTab.MONO -> ProfileMonoScreen(state, onUiEvent, onActionEvent)
                ProfileTab.INDEX -> ProfileIndexScreen(state, onUiEvent, onActionEvent)
                ProfileTab.GROUP -> ProfileGroupScreen(onUiEvent, onActionEvent)
                ProfileTab.BLOG -> ProfileBlogScreen(onUiEvent, onActionEvent)
                ProfileTab.FRIEND -> ProfileFriendScreen(onUiEvent, onActionEvent)
            }
        }
    }
}

/**
 * 个人页内容区的静态骨架兜底，匹配胶囊标签栏、筛选条及收藏网格排布。
 *
 * @param tabCount 顶部标签占位数量。
 */
@Composable
private fun ProfileScreenSkeleton(
    tabCount: Int,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(tabCount) { index ->
                SkeletonBox(
                    modifier = Modifier
                        .width(if (index == 0) 64.dp else 56.dp)
                        .height(34.dp),
                    shape = MaterialTheme.shapes.extraSmall,
                )
            }
        }
        SkeletonChipRow(count = 4)
        SkeletonSubjectGrid(columns = 3, rows = 3)
    }
}

@Preview
@Composable
private fun PreviewProfileScreen() {
    PreviewColumn(modifier = Modifier.fillMaxSize()) {
        ProfileScreen(
            uiState = UiState(
                ProfileState()
            ),
            collectionStateFlow = remember { MutableStateFlow(ComposeZenCollectionState()) },
            onUiEvent = {},
            onActionEvent = {}
        )
    }
}
