package top.xihale.bangumi.mini.features.settings.privacy

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.settings_privacy
import top.xihale.bangumi.mini.core_resource.resources.settings_privacy_comment_notify
import top.xihale.bangumi.mini.core_resource.resources.settings_privacy_follow
import top.xihale.bangumi.mini.core_resource.resources.settings_privacy_friend_notify
import top.xihale.bangumi.mini.core_resource.resources.settings_privacy_interactive
import top.xihale.bangumi.mini.core_resource.resources.settings_privacy_mention_notify
import top.xihale.bangumi.mini.core_resource.resources.settings_privacy_notification
import top.xihale.bangumi.mini.core_resource.resources.settings_privacy_nsfw_show
import top.xihale.bangumi.mini.core_resource.resources.settings_privacy_nsfw_show_desc
import top.xihale.bangumi.mini.core_resource.resources.settings_privacy_nsfw_unavailable
import top.xihale.bangumi.mini.core_resource.resources.settings_privacy_pm
import top.xihale.bangumi.mini.core_resource.resources.settings_privacy_preference
import top.xihale.bangumi.mini.core_resource.resources.settings_privacy_timeline_collect_reply
import top.xihale.bangumi.mini.core_resource.resources.settings_privacy_timeline_reply
import top.xihale.bangumi.mini.features.settings.privacy.business.SettingsPrivacyEvent
import top.xihale.bangumi.mini.features.settings.privacy.business.SettingsPrivacyState
import top.xihale.bangumi.mini.features.settings.privacy.business.SettingsPrivacyViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUserPrivacy
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmLargeTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonBox
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonLine
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.settings.SettingContainer
import top.xihale.bangumi.mini.shared.ui.component.settings.SettingOptionItem
import top.xihale.bangumi.mini.shared.ui.component.settings.SettingSwitchItem
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import org.jetbrains.compose.resources.stringResource
import org.orbitmvi.orbit.compose.collectAsState
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpScrollState as rememberScrollState

@Composable
fun SettingsPrivacyRoute(
    viewModel: SettingsPrivacyViewModel,
    onNavUp: () -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    val baseState by viewModel.collectAsState()

    viewModel.collectBaseSideEffect {

    }

    SettingsPrivacyScreen(
        uiState = baseState,
        onActionEvent = viewModel::onEvent,
        onUiEvent = {
            when (it) {
                is SettingsPrivacyEvent.UI.OnNavUp -> onNavUp()
                is SettingsPrivacyEvent.UI.OnNavScreen -> onNavScreen(it.screen)
            }
        },
    )
}

@Composable
private fun SettingsPrivacyScreen(
    uiState: UiState<SettingsPrivacyState>,
    onUiEvent: (SettingsPrivacyEvent.UI) -> Unit,
    onActionEvent: (SettingsPrivacyEvent.Action) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            BgmLargeTopAppBar(
                title = stringResource(Res.string.settings_privacy),
                scrollBehavior = scrollBehavior,
                onNavigationClick = { onUiEvent(SettingsPrivacyEvent.UI.OnNavUp) }
            )
        }
    ) {
        StateLayout(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(it),
            onRefresh = { loading -> onActionEvent(SettingsPrivacyEvent.Action.OnRefresh(loading)) },
            uiState = uiState,
            loadingContent = { SettingsPrivacySkeletonContent() },
        ) { state ->
            SettingsPrivacyScreenContent(state, onUiEvent, onActionEvent)
        }
    }
}

@Composable
private fun SettingsPrivacyScreenContent(
    state: SettingsPrivacyState,
    onUiEvent: (SettingsPrivacyEvent.UI) -> Unit,
    onActionEvent: (SettingsPrivacyEvent.Action) -> Unit,
) {
    val privacy = state.privacy
    val settings = privacy.settings
    val preferences = privacy.preferences

    Column(
        modifier = Modifier.padding(
            top = ContentMargin,
            bottom = zenContentBottomPadding(),
        )
    ) {
        // 内容偏好
        SettingContainer(label = { Text(text = stringResource(Res.string.settings_privacy_preference)) }) {
            SettingSwitchItem(
                title = stringResource(Res.string.settings_privacy_nsfw_show),
                description = stringResource(if (preferences.canSetNsfwSubject) Res.string.settings_privacy_nsfw_show_desc else Res.string.settings_privacy_nsfw_unavailable),
                shape = ListItemDefaults.segmentedShapes(0, 1),
                value = preferences.showNsfwSubject,
                enabled = preferences.canSetNsfwSubject && !state.loading,
                onValueChange = { checked ->
                    val updated = privacy.copy(
                        preferences = preferences.copy(showNsfwSubject = checked)
                    )
                    onActionEvent(SettingsPrivacyEvent.Action.OnUpdatePrivacy(updated))
                }
            )
        }

        // 互动与隐私
        SettingContainer(label = { Text(text = stringResource(Res.string.settings_privacy_interactive)) }) {
            // 接收站内私信
            SettingOptionItem(
                title = stringResource(Res.string.settings_privacy_pm),
                shape = ListItemDefaults.segmentedShapes(0, 4),
                value = TabTokens.privacyScope3Tabs.find { it.type == settings.privateMessage.value }?.displayText().orEmpty(),
                items = TabTokens.privacyScope3Tabs,
                enabled = !state.loading,
                onClick = { value ->
                    val enumVal = ComposeUserPrivacy.ComposeUserPrivacySettings.PrivacyPrivateMessage.entries.find { it.value == value }
                        ?: ComposeUserPrivacy.ComposeUserPrivacySettings.PrivacyPrivateMessage.ALL
                    val updated = privacy.copy(
                        settings = settings.copy(privateMessage = enumVal)
                    )
                    onActionEvent(SettingsPrivacyEvent.Action.OnUpdatePrivacy(updated))
                }
            )

            // 吐槽动向回复
            SettingOptionItem(
                title = stringResource(Res.string.settings_privacy_timeline_reply),
                shape = ListItemDefaults.segmentedShapes(1, 4),
                value = TabTokens.privacyScope3Tabs.find { it.type == settings.timelineReply.value }?.displayText().orEmpty(),
                items = TabTokens.privacyScope3Tabs,
                enabled = !state.loading,
                onClick = { value ->
                    val enumVal = ComposeUserPrivacy.ComposeUserPrivacySettings.PrivacyTimelineReply.entries.find { it.value == value }
                        ?: ComposeUserPrivacy.ComposeUserPrivacySettings.PrivacyTimelineReply.ALL
                    val updated = privacy.copy(
                        settings = settings.copy(timelineReply = enumVal)
                    )
                    onActionEvent(SettingsPrivacyEvent.Action.OnUpdatePrivacy(updated))
                }
            )

            // 收藏动向回复
            SettingOptionItem(
                title = stringResource(Res.string.settings_privacy_timeline_collect_reply),
                shape = ListItemDefaults.segmentedShapes(2, 4),
                value = TabTokens.privacyScope3Tabs.find { it.type == settings.timelineCollectReply.value }?.displayText().orEmpty(),
                items = TabTokens.privacyScope3Tabs,
                enabled = !state.loading,
                onClick = { value ->
                    val enumVal = ComposeUserPrivacy.ComposeUserPrivacySettings.PrivacyTimelineCollectReply.entries.find { it.value == value }
                        ?: ComposeUserPrivacy.ComposeUserPrivacySettings.PrivacyTimelineCollectReply.ALL
                    val updated = privacy.copy(
                        settings = settings.copy(timelineCollectReply = enumVal)
                    )
                    onActionEvent(SettingsPrivacyEvent.Action.OnUpdatePrivacy(updated))
                }
            )

            // 允许关注
            SettingOptionItem(
                title = stringResource(Res.string.settings_privacy_follow),
                shape = ListItemDefaults.segmentedShapes(3, 4),
                value = TabTokens.privacyScope2Tabs.find { it.type == settings.follow.value }?.displayText().orEmpty(),
                items = TabTokens.privacyScope2Tabs,
                enabled = !state.loading,
                onClick = { value ->
                    val enumVal = ComposeUserPrivacy.ComposeUserPrivacySettings.PrivacyFollow.entries.find { it.value == value }
                        ?: ComposeUserPrivacy.ComposeUserPrivacySettings.PrivacyFollow.ALL
                    val updated = privacy.copy(
                        settings = settings.copy(follow = enumVal)
                    )
                    onActionEvent(SettingsPrivacyEvent.Action.OnUpdatePrivacy(updated))
                }
            )
        }

        // 通知与提醒
        SettingContainer(label = { Text(text = stringResource(Res.string.settings_privacy_notification)) }) {
            // @ 提醒通知
            SettingOptionItem(
                title = stringResource(Res.string.settings_privacy_mention_notify),
                shape = ListItemDefaults.segmentedShapes(0, 3),
                value = TabTokens.privacyScope3Tabs.find { it.type == settings.mentionNotification.value }?.displayText().orEmpty(),
                items = TabTokens.privacyScope3Tabs,
                enabled = !state.loading,
                onClick = { value ->
                    val enumVal = ComposeUserPrivacy.ComposeUserPrivacySettings.PrivacyMentionNotification.entries.find { it.value == value }
                        ?: ComposeUserPrivacy.ComposeUserPrivacySettings.PrivacyMentionNotification.ALL
                    val updated = privacy.copy(
                        settings = settings.copy(mentionNotification = enumVal)
                    )
                    onActionEvent(SettingsPrivacyEvent.Action.OnUpdatePrivacy(updated))
                }
            )

            // 评论回复通知
            SettingOptionItem(
                title = stringResource(Res.string.settings_privacy_comment_notify),
                shape = ListItemDefaults.segmentedShapes(1, 3),
                value = TabTokens.privacyScope3Tabs.find { it.type == settings.commentNotification.value }?.displayText().orEmpty(),
                items = TabTokens.privacyScope3Tabs,
                enabled = !state.loading,
                onClick = { value ->
                    val enumVal = ComposeUserPrivacy.ComposeUserPrivacySettings.PrivacyCommentNotification.entries.find { it.value == value }
                        ?: ComposeUserPrivacy.ComposeUserPrivacySettings.PrivacyCommentNotification.ALL
                    val updated = privacy.copy(
                        settings = settings.copy(commentNotification = enumVal)
                    )
                    onActionEvent(SettingsPrivacyEvent.Action.OnUpdatePrivacy(updated))
                }
            )

            // 接收好友申请
            SettingOptionItem(
                title = stringResource(Res.string.settings_privacy_friend_notify),
                shape = ListItemDefaults.segmentedShapes(2, 3),
                value = TabTokens.privacyScope2Tabs.find { it.type == settings.friendNotification.value }?.displayText().orEmpty(),
                items = TabTokens.privacyScope2Tabs,
                enabled = !state.loading,
                onClick = { value ->
                    val enumVal = ComposeUserPrivacy.ComposeUserPrivacySettings.PrivacyFriendNotification.entries.find { it.value == value }
                        ?: ComposeUserPrivacy.ComposeUserPrivacySettings.PrivacyFriendNotification.ALL
                    val updated = privacy.copy(
                        settings = settings.copy(friendNotification = enumVal)
                    )
                    onActionEvent(SettingsPrivacyEvent.Action.OnUpdatePrivacy(updated))
                }
            )
        }
    }
}

/**
 * 隐私设置页初始加载骨架，按内容偏好、互动与隐私、通知与提醒三个分段卡片占位。
 */
@Composable
private fun SettingsPrivacySkeletonContent() {
    Column(modifier = Modifier.padding(vertical = ContentMargin)) {
        // 内容偏好（单条开关项）
        SettingContainer(
            label = {
                SkeletonBox(
                    modifier = Modifier
                        .width(64.dp)
                        .height(14.dp),
                )
            }
        ) {
            SegmentedListItem(
                modifier = Modifier
                    .padding(vertical = 1.dp)
                    .fillMaxWidth(),
                onClick = {},
                enabled = false,
                shapes = ListItemDefaults.segmentedShapes(0, 1),
                colors = ListItemDefaults.segmentedColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
                supportingContent = {
                    SkeletonLine(
                        modifier = Modifier.padding(top = ContentMarginHalf / 2),
                        height = 12.dp,
                        fraction = 0.72f,
                    )
                },
                trailingContent = {
                    SkeletonBox(
                        modifier = Modifier
                            .width(52.dp)
                            .height(30.dp),
                        shape = MaterialTheme.shapes.large,
                    )
                },
                content = {
                    SkeletonLine(
                        height = 15.dp,
                        fraction = 0.44f,
                    )
                },
            )
        }

        // 互动与隐私（4 条选项行）
        SettingsPrivacySkeletonSection(
            labelWidth = 76.dp,
            itemCount = 4,
        )

        // 通知与提醒（3 条选项行）
        SettingsPrivacySkeletonSection(
            labelWidth = 76.dp,
            itemCount = 3,
        )
    }
}

/**
 * 隐私设置页单个分段选项卡片骨架。
 *
 * @param labelWidth 分段标题占位宽度
 * @param itemCount 分段内条目数量
 */
@Composable
private fun SettingsPrivacySkeletonSection(
    labelWidth: Dp,
    itemCount: Int,
) {
    SettingContainer(
        label = {
            SkeletonBox(
                modifier = Modifier
                    .width(labelWidth)
                    .height(14.dp),
            )
        }
    ) {
        repeat(itemCount) { index ->
            val titleFraction = if (index % 2 == 0) 0.46f else 0.38f
            SegmentedListItem(
                modifier = Modifier
                    .padding(vertical = 1.dp)
                    .fillMaxWidth(),
                onClick = {},
                enabled = false,
                shapes = ListItemDefaults.segmentedShapes(index, itemCount),
                colors = ListItemDefaults.segmentedColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
                trailingContent = {
                    SkeletonBox(
                        modifier = Modifier
                            .width(56.dp)
                            .height(14.dp),
                    )
                },
                content = {
                    SkeletonLine(
                        height = 15.dp,
                        fraction = titleFraction,
                    )
                },
            )
        }
    }
}

@Composable
@Preview
private fun PreviewSettingsPrivacyScreen() {
    PreviewColumn(modifier = Modifier.fillMaxSize()) {
        SettingsPrivacyScreen(
            uiState = UiState(
                SettingsPrivacyState()
            ),
            onUiEvent = {},
            onActionEvent = {}
        )
    }
}
