package top.xihale.bangumi.mini.features.main.tab.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_edit
import top.xihale.bangumi.mini.core_resource.resources.global_image
import top.xihale.bangumi.mini.core_resource.resources.global_message
import top.xihale.bangumi.mini.core_resource.resources.global_more
import top.xihale.bangumi.mini.core_resource.resources.global_notification
import top.xihale.bangumi.mini.core_resource.resources.global_settings
import top.xihale.bangumi.mini.core_resource.resources.ic_section_edit
import top.xihale.bangumi.mini.core_resource.resources.ic_section_mail
import top.xihale.bangumi.mini.core_resource.resources.ic_section_menu
import top.xihale.bangumi.mini.core_resource.resources.ic_section_notification
import top.xihale.bangumi.mini.core_resource.resources.ic_section_settings
import top.xihale.bangumi.mini.core_resource.resources.login_first_tip
import top.xihale.bangumi.mini.features.main.tab.profile.business.ProfileEvent
import top.xihale.bangumi.mini.features.main.tab.profile.business.ProfileState
import top.xihale.bangumi.mini.features.main.tab.profile.business.ProfileViewModel
import top.xihale.bangumi.mini.features.main.tab.profile.page.ProfileCollectionScreen
import top.xihale.bangumi.mini.features.main.tab.profile.page.ProfileFriendScreen
import top.xihale.bangumi.mini.features.main.tab.profile.page.ProfileIndexScreen
import top.xihale.bangumi.mini.features.main.tab.profile.page.ProfileMonoScreen
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.ProfileTab
import top.xihale.bangumi.mini.shared.core.utils.clickWithoutRipped
import top.xihale.bangumi.mini.shared.data.manager.shared.LocalSharedState
import top.xihale.bangumi.mini.shared.data.manager.shared.currentUser
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.chip.DropMenuActionButton
import top.xihale.bangumi.mini.shared.ui.component.image.ImageColorState
import top.xihale.bangumi.mini.shared.ui.component.image.StateImage
import top.xihale.bangumi.mini.shared.ui.component.image.rememberImageColorState
import top.xihale.bangumi.mini.shared.ui.component.layout.BgmCollapsingScaffold
import top.xihale.bangumi.mini.shared.ui.component.layout.BgmRequireLogin
import top.xihale.bangumi.mini.shared.ui.component.divider.BgmHorizontalDivider
import top.xihale.bangumi.mini.shared.ui.component.layout.rememberCollapsingScaffoldState
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonBox
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonChipRow
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonSubjectGrid
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.pager.BgmTabHorizontalPager
import top.xihale.bangumi.mini.shared.ui.component.pager.rememberPagerState
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.platform.component.image.BlurImage
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.orbitmvi.orbit.compose.collectAsState
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpScrollState as rememberScrollState

@Composable
fun ProfileRoute(
    viewModel: ProfileViewModel,
    onNavUp: () -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    val baseState by viewModel.collectAsState()

    viewModel.collectBaseSideEffect {

    }

    ProfileScreen(
        uiState = baseState,
        onActionEvent = viewModel::onEvent,
        onUiEvent = {
            when (it) {
                is ProfileEvent.UI.OnNavUp -> onNavUp()
                is ProfileEvent.UI.OnNavScreen -> onNavScreen(it.screen)
            }
        }
    )
}

@Composable
private fun ProfileScreen(
    uiState: UiState<ProfileState>,
    onUiEvent: (ProfileEvent.UI) -> Unit,
    onActionEvent: (ProfileEvent.Action) -> Unit,
) {
    val scrollState = rememberScrollState()
    val user = currentUser()
    val sharedState = LocalSharedState.current
    val imageColorState = rememberImageColorState()
    val collapsingState = rememberCollapsingScaffoldState()
    val pagerState = rememberPagerState { uiState.data.tabs.size }

    LaunchedEffect(pagerState, collapsingState) {
        snapshotFlow { pagerState.currentPage }
            .drop(1)
            .collect { page ->
                if (page != 0) {
                    collapsingState.collapse()
                }
            }
    }

    BgmCollapsingScaffold(
        modifier = Modifier.fillMaxSize(),
        state = scrollState,
        collapsingState = collapsingState,
        topBar = { progressProvider ->
            val surfaceColor = MaterialTheme.colorScheme.surface
            val onSurfaceColor = MaterialTheme.colorScheme.onSurface
            val isCollapsed by remember(progressProvider) {
                derivedStateOf { progressProvider() > 0.5f }
            }
            val iconColor = if (isCollapsed) onSurfaceColor else imageColorState.contentColor
            BgmTopAppBar(
                modifier = Modifier.drawBehind {
                    val alpha = progressProvider().coerceIn(0f, 1f)
                    if (alpha > 0f) {
                        drawRect(color = surfaceColor, alpha = alpha)
                    }
                },
                titleContent = {
                    Text(
                        modifier = Modifier.graphicsLayer {
                            alpha = progressProvider().coerceIn(0f, 1f)
                        },
                        text = user.nickname,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = onSurfaceColor,
                    navigationIconContentColor = iconColor,
                    actionIconContentColor = iconColor.copy(alpha = 0.75f)
                ),
                navigationIcon = {
                    DropMenuActionButton(
                        iconPainter = painterResource(Res.drawable.ic_section_menu),
                        iconContentDescription = stringResource(Res.string.global_more),
                        options = uiState.data.topBarMenu
                    ) { item ->
                        val target = if (sharedState.isLogin) {
                            Screen.UserDetail(user.username, tab = item.type)
                        } else {
                            Screen.SignIn
                        }
                        onUiEvent(ProfileEvent.UI.OnNavScreen(target))
                    }
                },
                actions = {
                    BadgedBox(
                        badge = {
                            if (sharedState.unread.notifyCount > 0) {
                                Badge { Text(text = sharedState.unread.notifyCount.toString()) }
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
                    Spacer(Modifier.width(ContentMarginHalf))
                    BadgedBox(
                        badge = {
                            if (sharedState.unread.pmCount > 0) {
                                Badge { Text(text = sharedState.unread.pmCount.toString()) }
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
                    Spacer(Modifier.width(ContentMarginHalf))
                    IconButton(onClick = { onUiEvent(ProfileEvent.UI.OnNavScreen(Screen.SettingsMain)) }) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_section_settings),
                            contentDescription = stringResource(Res.string.global_settings)
                        )
                    }
                },
            )
        },
        collapse = {
            uiState.data.run {
                ProfileScreenHeader(state = this, it, imageColorState, onUiEvent, onActionEvent)
            }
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
            ProfileScreenContent(state, pagerState, onUiEvent, onActionEvent) {
                scope.launch { scrollState.animateScrollTo(scrollState.maxValue) }
            }
        }
    }
}

@Composable
private fun ProfileScreenHeader(
    state: ProfileState,
    padding: PaddingValues,
    imageColorState: ImageColorState,
    onUiEvent: (ProfileEvent.UI) -> Unit,
    onActionEvent: (ProfileEvent.Action) -> Unit,
) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(300.dp)
            .background(MaterialTheme.colorScheme.primaryContainer)
    ) {
        val currentUser = currentUser()
        val avatar = currentUser.avatar.displayMediumImage

        BlurImage(
            modifier = Modifier.fillMaxSize(),
            model = avatar,
            contentDescription = stringResource(Res.string.global_image),
            androidSampling = if (avatar.isBlank()) 20f else 5f,
            onState = imageColorState.onImageState
        )

        CompositionLocalProvider(
            LocalContentColor provides imageColorState.contentColor
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(ContentMarginHalf, Alignment.CenterVertically)
            ) {
                Box(modifier = Modifier.clickWithoutRipped { onUiEvent(ProfileEvent.UI.OnNavScreen(Screen.SettingsAccount)) }) {
                    StateImage(
                        modifier = Modifier
                            .size(80.dp)
                            .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                        model = avatar,
                        shape = CircleShape,
                    )
                    Icon(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(24.dp)
                            .background(MaterialTheme.colorScheme.surface, CircleShape)
                            .padding(4.dp),
                        painter = painterResource(Res.drawable.ic_section_edit),
                        tint = MaterialTheme.colorScheme.onSurface,
                        contentDescription = stringResource(Res.string.global_edit)
                    )
                }
                Text(
                    modifier = Modifier.padding(top = ContentMarginHalf),
                    text = currentUser.nickname.ifBlank { stringResource(Res.string.login_first_tip) },
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "@" + currentUser.username.ifBlank { "bangumi" },
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
private fun ProfileScreenContent(
    state: ProfileState,
    pagerState: androidx.compose.foundation.pager.PagerState,
    onUiEvent: (ProfileEvent.UI) -> Unit,
    onActionEvent: (ProfileEvent.Action) -> Unit,
    onTabSelected: (Int) -> Unit,
) {
    BgmRequireLogin(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        BgmTabHorizontalPager(
            modifier = Modifier.fillMaxSize(),
            pagerState = pagerState,
            onTabSelected = onTabSelected,
            tabs = state.tabs,
        ) {
            when (state.tabs[it].type) {
                ProfileTab.COLLECTION -> ProfileCollectionScreen(state, onUiEvent, onActionEvent)
                ProfileTab.MONO -> ProfileMonoScreen(state, onUiEvent, onActionEvent)
                ProfileTab.INDEX -> ProfileIndexScreen(state, onUiEvent, onActionEvent)
                ProfileTab.FRIEND -> ProfileFriendScreen(state, onUiEvent, onActionEvent)
            }
        }
    }
}

/**
 * 个人页内容区的静态骨架兜底，匹配标签栏、筛选条及收藏网格排布。
 *
 * @param tabCount 顶部标签占位数量
 */
@Composable
private fun ProfileScreenSkeleton(
    tabCount: Int,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = ContentMargin),
            horizontalArrangement = Arrangement.spacedBy(ContentMargin * 2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(tabCount) { index ->
                SkeletonBox(
                    modifier = Modifier
                        .width(if (index == 0) 44.dp else 36.dp)
                        .height(16.dp),
                )
            }
        }
        BgmHorizontalDivider()
        SkeletonChipRow(count = 3)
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
            onUiEvent = {},
            onActionEvent = {}
        )
    }
}
