package top.xihale.bangumi.mini.features.community.group

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.orbitmvi.orbit.compose.collectAsState
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.community_group_description_empty
import top.xihale.bangumi.mini.core_resource.resources.community_group_exit
import top.xihale.bangumi.mini.core_resource.resources.community_group_topic_empty
import top.xihale.bangumi.mini.core_resource.resources.community_group_topics
import top.xihale.bangumi.mini.core_resource.resources.community_open_in_browser
import top.xihale.bangumi.mini.core_resource.resources.global_cancel
import top.xihale.bangumi.mini.core_resource.resources.global_confirm
import top.xihale.bangumi.mini.core_resource.resources.global_more
import top.xihale.bangumi.mini.core_resource.resources.group_join
import top.xihale.bangumi.mini.core_resource.resources.group_joined
import top.xihale.bangumi.mini.core_resource.resources.group_member_count_fmt
import top.xihale.bangumi.mini.core_resource.resources.group_topics_suffix
import top.xihale.bangumi.mini.core_resource.resources.ic_action_create
import top.xihale.bangumi.mini.core_resource.resources.ic_action_more_horiz
import top.xihale.bangumi.mini.core_resource.resources.publish_title_group
import top.xihale.bangumi.mini.features.community.group.business.GroupDetailEvent
import top.xihale.bangumi.mini.features.community.group.business.GroupDetailSideEffect
import top.xihale.bangumi.mini.features.community.group.business.GroupDetailState
import top.xihale.bangumi.mini.features.community.group.business.GroupDetailViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.PublishPostType
import top.xihale.bangumi.mini.shared.core.types.TopicType
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeGroup
import top.xihale.bangumi.mini.shared.data.model.response.bgm.topic.ComposeTopicDetail
import top.xihale.bangumi.mini.shared.ui.component.action.LocalActionHandler
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.divider.BgmHorizontalDivider
import top.xihale.bangumi.mini.shared.ui.component.image.StateImage
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonList
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonListItem
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonSectionHeader
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyListState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.component.text.BgmLinkedText
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.ThinBorderStrokeVariant
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import top.xihale.bangumi.mini.shared.ui.view.topic.TopicPageItem
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenHeaderScaffold

private const val CONTENT_TYPE_GROUP_HEADER = "group_header"
private const val CONTENT_TYPE_GROUP_DESCRIPTION = "group_description"
private const val CONTENT_TYPE_TOPIC_HEADER = "topic_header"
private const val CONTENT_TYPE_TOPIC_ITEM = "topic_item"
private const val CONTENT_TYPE_TOPIC_STATE = "topic_state"

private const val KEY_GROUP_HEADER = "group_header"
private const val KEY_GROUP_DESCRIPTION = "group_description"
private const val KEY_TOPIC_HEADER = "topic_header"
private const val KEY_TOPIC_STATE = "topic_state"

/**
 * 解析小组发表讨论目标路由，仅在小组标识非空时返回 [Screen.PublishMain]。
 *
 * @param groupName 小组唯一标识名。
 */
internal fun groupDetailTopicComposeDestination(groupName: String): Screen.PublishMain? {
    return groupName.takeIf { it.isNotBlank() }?.let {
        Screen.PublishMain(
            type = PublishPostType.TOPIC_GROUP,
            publishAttachId = it,
        )
    }
}

/**
 * 小组详情页路由入口，绑定 [GroupDetailViewModel] 并收集话题分页列表。
 *
 * @param viewModel 小组详情状态控制器。
 * @param onNavUp 返回上一级页面回调。
 * @param onNavScreen 跳转目标页面回调。
 */
@Composable
fun GroupDetailRoute(
    viewModel: GroupDetailViewModel,
    onNavUp: () -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    val uiState by viewModel.collectAsState()
    val topics = viewModel.topics.collectAsLazyPagingItems()

    viewModel.collectBaseSideEffect { sideEffect ->
        when (sideEffect) {
            GroupDetailSideEffect.OnNavUp -> onNavUp()
        }
    }

    GroupDetailScreen(
        uiState = uiState,
        topics = topics,
        onActionEvent = viewModel::onEvent,
        onUiEvent = { event ->
            when (event) {
                GroupDetailEvent.UI.OnNavUp -> onNavUp()
                is GroupDetailEvent.UI.OnNavScreen -> onNavScreen(event.screen)
            }
        },
    )
}

@Composable
private fun GroupDetailScreen(
    uiState: UiState<GroupDetailState>,
    topics: LazyPagingItems<ComposeTopicDetail>,
    onUiEvent: (GroupDetailEvent.UI) -> Unit,
    onActionEvent: (GroupDetailEvent.Action) -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }
    val actionHandler = LocalActionHandler.current
    val group = uiState.data.group

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            title = { Text(text = stringResource(Res.string.community_group_exit)) },
            text = { Text(text = group.title.ifBlank { group.name }) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitConfirm = false
                        onActionEvent(GroupDetailEvent.Action.OnToggleMembership)
                    },
                ) {
                    Text(text = stringResource(Res.string.global_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }) {
                    Text(text = stringResource(Res.string.global_cancel))
                }
            },
        )
    }

    ZenHeaderScaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            BgmTopAppBar(
                title = group.title.ifBlank { group.name },
                onNavigationClick = { onUiEvent(GroupDetailEvent.UI.OnNavUp) },
                actions = {
                    groupDetailTopicComposeDestination(group.name)?.let { destination ->
                        IconButton(
                            onClick = { onUiEvent(GroupDetailEvent.UI.OnNavScreen(destination)) },
                        ) {
                            Icon(
                                imageVector = vectorResource(Res.drawable.ic_action_create),
                                contentDescription = stringResource(Res.string.publish_title_group),
                            )
                        }
                        Box {
                            IconButton(onClick = { menuExpanded = true }) {
                                Icon(
                                    imageVector = vectorResource(Res.drawable.ic_action_more_horiz),
                                    contentDescription = stringResource(Res.string.global_more),
                                )
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text(text = stringResource(Res.string.community_open_in_browser)) },
                                    onClick = {
                                        menuExpanded = false
                                        actionHandler.openInBrowser(group.shareUrl)
                                    },
                                )
                            }
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        StateLayout(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            enablePullRefresh = true,
            onRefresh = { loading -> onActionEvent(GroupDetailEvent.Action.OnRefresh(loading)) },
            uiState = uiState,
            loadingContent = { GroupDetailSkeleton() },
        ) { state ->
            GroupDetailContent(
                state = state,
                topics = topics,
                onUiEvent = onUiEvent,
                onJoinOrExitClick = {
                    if (state.group.isJoined) {
                        showExitConfirm = true
                    } else {
                        onActionEvent(GroupDetailEvent.Action.OnToggleMembership)
                    }
                },
            )
        }
    }
}

@Composable
private fun GroupDetailContent(
    state: GroupDetailState,
    topics: LazyPagingItems<ComposeTopicDetail>,
    onUiEvent: (GroupDetailEvent.UI) -> Unit,
    onJoinOrExitClick: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = rememberScrollUpLazyListState(),
        contentPadding = PaddingValues(
            top = ContentMarginHalf,
            bottom = zenContentBottomPadding(),
        ),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        item(key = KEY_GROUP_HEADER, contentType = CONTENT_TYPE_GROUP_HEADER) {
            GroupHeaderSection(
                group = state.group,
                isMembershipUpdating = state.isMembershipUpdating,
                onJoinOrExitClick = onJoinOrExitClick,
            )
        }

        item(key = KEY_GROUP_DESCRIPTION, contentType = CONTENT_TYPE_GROUP_DESCRIPTION) {
            GroupDescriptionSection(descriptionHtml = state.descriptionHtml)
        }

        stickyHeader(key = KEY_TOPIC_HEADER, contentType = CONTENT_TYPE_TOPIC_HEADER) {
            Text(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
                text = stringResource(Res.string.community_group_topics),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        items(
            count = topics.itemCount,
            key = topics.itemKey { topic -> topic.id },
            contentType = { CONTENT_TYPE_TOPIC_ITEM },
        ) { index ->
            val topic = topics[index] ?: return@items
            TopicPageItem(
                modifier = Modifier.fillMaxWidth(),
                item = topic,
                showMenu = false,
                onClick = { item ->
                    onUiEvent(
                        GroupDetailEvent.UI.OnNavScreen(
                            Screen.TopicDetail(item.id, TopicType.TYPE_GROUP),
                        ),
                    )
                },
                onClickUser = { user ->
                    if (user.username.isNotBlank()) {
                        onUiEvent(GroupDetailEvent.UI.OnNavScreen(Screen.UserDetail(user.username)))
                    }
                },
            )
        }

        item(key = KEY_TOPIC_STATE, contentType = CONTENT_TYPE_TOPIC_STATE) {
            GroupTopicLoadFooter(topics = topics)
        }
    }
}

/**
 * 小组详情头部区域，包含图标、名称、成员与讨论统计及加入/退出按钮。
 *
 * @param group 小组基本信息。
 * @param isMembershipUpdating 是否正在提交加入或退出操作。
 * @param onJoinOrExitClick 点击加入或退出按钮回调。
 */
@Composable
private fun GroupHeaderSection(
    group: ComposeGroup,
    isMembershipUpdating: Boolean,
    onJoinOrExitClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
        horizontalArrangement = Arrangement.spacedBy(ContentMargin),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StateImage(
            modifier = Modifier.size(64.dp),
            shape = MaterialTheme.shapes.medium,
            border = ThinBorderStrokeVariant,
            model = group.images.displayMediumImage,
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf / 2),
        ) {
            Text(
                text = group.title.ifBlank { group.name },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            val memberCountText = stringResource(Res.string.group_member_count_fmt, group.members)
            val topicsSuffix = stringResource(Res.string.group_topics_suffix)
            Text(
                text = "$memberCountText · ${group.topics}$topicsSuffix",
                style = MaterialTheme.typography.bodySmall.tabularNums(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (group.isJoined) {
            OutlinedButton(
                enabled = !isMembershipUpdating,
                onClick = onJoinOrExitClick,
            ) {
                Text(text = stringResource(Res.string.group_joined))
            }
        } else {
            Button(
                enabled = !isMembershipUpdating,
                onClick = onJoinOrExitClick,
            ) {
                Text(text = stringResource(Res.string.group_join))
            }
        }
    }
}

/**
 * 小组简介区域，使用 [BgmLinkedText] 渲染经 BBCode 转换后的简介内容。
 *
 * @param descriptionHtml 已转换的小组简介 HTML 文本。
 */
@Composable
private fun GroupDescriptionSection(descriptionHtml: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ContentMargin),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        if (descriptionHtml.isNotBlank()) {
            BgmLinkedText(
                modifier = Modifier.fillMaxWidth(),
                text = descriptionHtml,
                textStyle = MaterialTheme.typography.bodyMedium,
            )
        } else {
            Text(
                text = stringResource(Res.string.community_group_description_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        BgmHorizontalDivider(modifier = Modifier.padding(top = ContentMarginHalf))
    }
}

/**
 * 小组话题分页底部状态提示，展示加载中或空列表占位文案。
 *
 * @param topics 小组话题分页列表状态。
 */
@Composable
private fun GroupTopicLoadFooter(topics: LazyPagingItems<ComposeTopicDetail>) {
    val isLoading = topics.loadState.refresh is LoadState.Loading ||
        topics.loadState.append is LoadState.Loading
    val isEmpty = !isLoading &&
        topics.loadState.refresh is LoadState.NotLoading &&
        topics.itemCount == 0

    when {
        isLoading -> Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = ContentMargin),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp))
        }

        isEmpty -> Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ContentMargin, vertical = ContentMargin * 2),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(Res.string.community_group_topic_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * 小组详情页静态骨架屏，包含小组头部、话题标题栏与话题列表占位。
 */
@Composable
private fun GroupDetailSkeleton() {
    Column(modifier = Modifier.fillMaxSize()) {
        SkeletonListItem(
            mediaSize = 64.dp,
            lineCount = 3,
            showTrailing = true,
            contentPadding = PaddingValues(horizontal = ContentMargin, vertical = ContentMargin),
        )
        SkeletonSectionHeader(
            titleWidth = 88.dp,
            titleHeight = 20.dp,
            showTrailing = false,
        )
        SkeletonList(
            count = 6,
            showDivider = false,
            mediaSize = 40.dp,
            lineCount = 2,
            showTrailing = false,
        )
    }
}
