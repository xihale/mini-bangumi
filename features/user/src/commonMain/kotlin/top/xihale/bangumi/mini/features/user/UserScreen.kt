package top.xihale.bangumi.mini.features.user

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.orbitmvi.orbit.compose.collectAsState
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_blog
import top.xihale.bangumi.mini.core_resource.resources.global_collection
import top.xihale.bangumi.mini.core_resource.resources.global_friend
import top.xihale.bangumi.mini.core_resource.resources.global_group
import top.xihale.bangumi.mini.core_resource.resources.profile_joined_at
import top.xihale.bangumi.mini.core_resource.resources.profile_no_sign
import top.xihale.bangumi.mini.features.user.business.UserEvent
import top.xihale.bangumi.mini.features.user.business.UserState
import top.xihale.bangumi.mini.features.user.business.UserViewModel
import top.xihale.bangumi.mini.features.user.page.UserBioScreen
import top.xihale.bangumi.mini.features.user.page.UserCollectionScreen
import top.xihale.bangumi.mini.features.user.page.UserFriendScreen
import top.xihale.bangumi.mini.features.user.page.UserMainScreen
import top.xihale.bangumi.mini.features.user.page.UserStateScreen
import top.xihale.bangumi.mini.features.user.page.UserTimelineScreen
import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.ButtonType
import top.xihale.bangumi.mini.shared.core.types.ProfileMenu
import top.xihale.bangumi.mini.shared.core.utils.formatDate
import top.xihale.bangumi.mini.shared.ui.component.action.LocalActionHandler
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.chip.DropMenuActionButton
import top.xihale.bangumi.mini.shared.ui.component.layout.BgmCollapsingScaffold
import top.xihale.bangumi.mini.shared.ui.component.layout.rememberCollapsingScaffoldState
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

    viewModel.collectBaseSideEffect {

    }

    UserScreen(
        uiState = baseState,
        initialTab = args.tab,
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
 * @param initialTab 初始打开的用户空间标签类型，见 [ProfileMenu]。
 * @param onUiEvent UI 导航事件回调。
 * @param onActionEvent 业务动作事件回调。
 */
@Composable
private fun UserScreen(
    uiState: UiState<UserState>,
    @ProfileMenu initialTab: Int,
    onUiEvent: (UserEvent.UI) -> Unit,
    onActionEvent: (UserEvent.Action) -> Unit,
) {
    val scrollState = rememberScrollState()
    val collapsingState = rememberCollapsingScaffoldState()
    val tabs = uiState.data.rememberTabs()
    val initialPage = remember(initialTab, tabs) {
        val idx = tabs.indexOfFirst { it.type == initialTab }
        if (idx >= 0) idx else 0
    }
    val pagerState = rememberPagerState(
        initialPage = initialPage.coerceAtLeast(0),
        pageCount = { tabs.size }
    )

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
            BgmTopAppBar(
                modifier = Modifier.drawBehind {
                    val scrimAlpha = ((progressProvider() - 0.35f) / 0.65f).coerceIn(0f, 1f)
                    if (scrimAlpha > 0f) {
                        drawRect(color = surfaceColor, alpha = scrimAlpha)
                    }
                },
                titleContent = {
                    Text(
                        modifier = Modifier.graphicsLayer {
                            // 仅在头部滚出后再淡入顶栏昵称，避免与头部昵称叠影
                            alpha = ((progressProvider() - 0.65f) / 0.35f).coerceIn(0f, 1f)
                        },
                        text = uiState.data.user.nickname,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = onSurfaceColor,
                    navigationIconContentColor = onSurfaceColor,
                    actionIconContentColor = onSurfaceColor.copy(alpha = 0.8f),
                ),
                actions = {
                    uiState.data.run {
                        val actionHandler = LocalActionHandler.current

                        DropMenuActionButton(
                            options = rememberButtonTypeMenu {
                                add(ButtonType.Share)
                                add(ButtonType.CopyLink)
                                add(ButtonType.OpenInBrowser)
                            }
                        ) { item ->
                            when (item.type) {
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
                )
            }
        }
    ) { _ ->
        StateLayout(
            modifier = Modifier.fillMaxSize(),
            uiState = uiState,
            loadingContent = { UserScreenBodySkeleton() },
        ) { state ->
            UserScreenContent(state, initialTab, pagerState, onUiEvent, onActionEvent)
        }
    }
}

/**
 * 用户空间头部，使用统一的 [ZenProfileHeroHeader] 修复模糊横幅文字可读性并展示四项核心统计。
 *
 * @param state 当前用户主页状态。
 * @param padding 折叠脚手架提供的安全区内边距。
 * @param isLoading 是否处于首次加载无缓存态。
 */
@Composable
private fun UserScreenHeader(
    state: UserState,
    padding: PaddingValues,
    isLoading: Boolean = false,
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
        metricsSlot = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            ) {
                UserScreenHeaderMetric(
                    modifier = Modifier.weight(1f),
                    value = state.user.stats.subject.all.total.toString(),
                    label = stringResource(Res.string.global_collection),
                )
                UserScreenHeaderMetric(
                    modifier = Modifier.weight(1f),
                    value = state.user.stats.friend.toString(),
                    label = stringResource(Res.string.global_friend),
                )
                UserScreenHeaderMetric(
                    modifier = Modifier.weight(1f),
                    value = state.user.stats.group.toString(),
                    label = stringResource(Res.string.global_group),
                )
                UserScreenHeaderMetric(
                    modifier = Modifier.weight(1f),
                    value = state.user.stats.blog.toString(),
                    label = stringResource(Res.string.global_blog),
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
 */
@Composable
private fun UserScreenHeaderMetric(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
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
 * 用户空间分页主体容器，统一使用 [BgmTabHorizontalPager] 渲染无裁切胶囊标签栏。
 *
 * @param state 当前用户主页状态。
 * @param initialTab 初始页签类型。
 * @param pagerState 分页控制器状态。
 * @param onUiEvent UI 导航事件回调。
 * @param onActionEvent 业务动作事件回调。
 */
@Composable
private fun UserScreenContent(
    state: UserState,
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
            ProfileMenu.COLLECTION -> UserCollectionScreen(state, onUiEvent, onActionEvent)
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
            initialTab = ProfileMenu.TIME_MACHINE,
            onUiEvent = {},
            onActionEvent = {}
        )
    }
}
