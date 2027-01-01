package top.xihale.bangumi.mini.features.settings.main

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState as rememberSheetScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import top.xihale.bangumi.mini.shared.ui.platform.component.dialog.HideDialogStatusBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.SingletonImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.LocalPlatformContext
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.ic_section_account
import top.xihale.bangumi.mini.core_resource.resources.ic_section_app
import top.xihale.bangumi.mini.core_resource.resources.ic_section_appearance
import top.xihale.bangumi.mini.core_resource.resources.ic_section_author
import top.xihale.bangumi.mini.core_resource.resources.ic_section_block
import top.xihale.bangumi.mini.core_resource.resources.ic_section_cache
import top.xihale.bangumi.mini.core_resource.resources.ic_section_feedback
import top.xihale.bangumi.mini.core_resource.resources.ic_section_nav_bar
import top.xihale.bangumi.mini.core_resource.resources.ic_section_network
import top.xihale.bangumi.mini.core_resource.resources.ic_section_privacy
import top.xihale.bangumi.mini.core_resource.resources.ic_section_source
import top.xihale.bangumi.mini.core_resource.resources.settings_about_app
import top.xihale.bangumi.mini.core_resource.resources.settings_about_app_desc
import top.xihale.bangumi.mini.core_resource.resources.settings_about_author
import top.xihale.bangumi.mini.core_resource.resources.settings_about_author_desc
import top.xihale.bangumi.mini.core_resource.resources.settings_about_dialog_acknowledgment_body
import top.xihale.bangumi.mini.core_resource.resources.settings_about_dialog_acknowledgment_title
import top.xihale.bangumi.mini.core_resource.resources.settings_about_dialog_close
import top.xihale.bangumi.mini.core_resource.resources.settings_about_dialog_fork_notice
import top.xihale.bangumi.mini.core_resource.resources.settings_about_dialog_license_body
import top.xihale.bangumi.mini.core_resource.resources.settings_about_dialog_license_title
import top.xihale.bangumi.mini.core_resource.resources.settings_about_dialog_open_fork
import top.xihale.bangumi.mini.core_resource.resources.settings_about_dialog_open_upstream
import top.xihale.bangumi.mini.core_resource.resources.settings_about_dialog_title
import top.xihale.bangumi.mini.core_resource.resources.settings_about_upstream
import top.xihale.bangumi.mini.core_resource.resources.settings_about_upstream_desc
import top.xihale.bangumi.mini.core_resource.resources.settings_account
import top.xihale.bangumi.mini.core_resource.resources.settings_account_info
import top.xihale.bangumi.mini.core_resource.resources.settings_bar
import top.xihale.bangumi.mini.core_resource.resources.settings_block_user
import top.xihale.bangumi.mini.core_resource.resources.settings_cache_action_clean
import top.xihale.bangumi.mini.core_resource.resources.settings_cache_action_clean_all
import top.xihale.bangumi.mini.core_resource.resources.settings_cache_category_data
import top.xihale.bangumi.mini.core_resource.resources.settings_cache_category_data_desc
import top.xihale.bangumi.mini.core_resource.resources.settings_cache_category_database
import top.xihale.bangumi.mini.core_resource.resources.settings_cache_category_database_desc
import top.xihale.bangumi.mini.core_resource.resources.settings_cache_category_http
import top.xihale.bangumi.mini.core_resource.resources.settings_cache_category_http_desc
import top.xihale.bangumi.mini.core_resource.resources.settings_cache_category_image
import top.xihale.bangumi.mini.core_resource.resources.settings_cache_category_image_desc
import top.xihale.bangumi.mini.core_resource.resources.settings_cache_hit_rate
import top.xihale.bangumi.mini.core_resource.resources.settings_cache_namespace_api
import top.xihale.bangumi.mini.core_resource.resources.settings_cache_namespace_index
import top.xihale.bangumi.mini.core_resource.resources.settings_cache_namespace_browser
import top.xihale.bangumi.mini.core_resource.resources.settings_cache_namespace_calendar
import top.xihale.bangumi.mini.core_resource.resources.settings_cache_namespace_default
import top.xihale.bangumi.mini.core_resource.resources.settings_cache_namespace_douban
import top.xihale.bangumi.mini.core_resource.resources.settings_cache_namespace_empty
import top.xihale.bangumi.mini.core_resource.resources.settings_cache_namespace_gallery
import top.xihale.bangumi.mini.core_resource.resources.settings_cache_namespace_home
import top.xihale.bangumi.mini.core_resource.resources.settings_cache_namespace_item_desc
import top.xihale.bangumi.mini.core_resource.resources.settings_cache_namespace_mono
import top.xihale.bangumi.mini.core_resource.resources.settings_cache_namespace_subject
import top.xihale.bangumi.mini.core_resource.resources.settings_cache_namespace_title
import top.xihale.bangumi.mini.core_resource.resources.settings_cache_namespace_user
import top.xihale.bangumi.mini.core_resource.resources.settings_cache_note_keep_login
import top.xihale.bangumi.mini.core_resource.resources.settings_cache_sheet_title
import top.xihale.bangumi.mini.core_resource.resources.settings_cache_summary_with_count
import top.xihale.bangumi.mini.core_resource.resources.settings_cache_total_entries
import top.xihale.bangumi.mini.core_resource.resources.settings_clean_cache
import top.xihale.bangumi.mini.core_resource.resources.settings_common
import top.xihale.bangumi.mini.core_resource.resources.settings_feedback
import top.xihale.bangumi.mini.core_resource.resources.settings_feedback_desc
import top.xihale.bangumi.mini.core_resource.resources.settings_logout
import top.xihale.bangumi.mini.core_resource.resources.settings_logout_desc
import top.xihale.bangumi.mini.core_resource.resources.settings_network
import top.xihale.bangumi.mini.core_resource.resources.settings_network_desc
import top.xihale.bangumi.mini.core_resource.resources.settings_privacy
import top.xihale.bangumi.mini.core_resource.resources.settings_relate
import top.xihale.bangumi.mini.core_resource.resources.settings_sign_in_desc
import top.xihale.bangumi.mini.core_resource.resources.settings_sign_in_title
import top.xihale.bangumi.mini.core_resource.resources.settings_source
import top.xihale.bangumi.mini.core_resource.resources.settings_source_desc
import top.xihale.bangumi.mini.core_resource.resources.settings_title
import top.xihale.bangumi.mini.core_resource.resources.settings_ui
import top.xihale.bangumi.mini.core_resource.resources.settings_update_channel
import top.xihale.bangumi.mini.core_resource.resources.settings_update_check
import top.xihale.bangumi.mini.core_resource.resources.settings_update_check_desc
import top.xihale.bangumi.mini.core_resource.resources.settings_update_checking
import top.xihale.bangumi.mini.core_resource.resources.settings_update_notify
import top.xihale.bangumi.mini.core_resource.resources.settings_updates_and_about
import top.xihale.bangumi.mini.core_resource.resources.settings_version
import top.xihale.bangumi.mini.features.settings.main.business.ComposeCacheBreakdown
import top.xihale.bangumi.mini.features.settings.main.business.ComposeCacheNamespaceItem
import top.xihale.bangumi.mini.features.settings.main.business.SettingsMainEvent
import top.xihale.bangumi.mini.features.settings.main.business.SettingsMainState
import top.xihale.bangumi.mini.features.settings.main.business.SettingsMainViewModel
import top.xihale.bangumi.mini.features.settings.main.component.BangumiStatusTopBarAction
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.cache.CacheNamespace
import top.xihale.bangumi.mini.shared.core.types.settings.SettingUpdateChannel
import top.xihale.bangumi.mini.shared.data.constant.WebConstant
import top.xihale.bangumi.mini.shared.data.manager.shared.currentAppReleaseState
import top.xihale.bangumi.mini.shared.data.manager.shared.currentIsLogin
import top.xihale.bangumi.mini.shared.data.manager.shared.LocalSharedViewModel
import top.xihale.bangumi.mini.shared.data.manager.shared.currentSettings
import top.xihale.bangumi.mini.shared.libnative.AppVersion
import top.xihale.bangumi.mini.shared.ui.component.action.LocalActionHandler
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmLargeTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.BgmAlertDialog
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.rememberAlertDialogState
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.settings.SettingContainer
import top.xihale.bangumi.mini.shared.ui.component.settings.SettingItem
import top.xihale.bangumi.mini.shared.ui.component.settings.SettingItemTrailing
import top.xihale.bangumi.mini.shared.ui.component.settings.SettingOptionItem
import top.xihale.bangumi.mini.shared.ui.component.settings.SettingSwitchItem
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.orbitmvi.orbit.compose.collectAsState
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpScrollState as rememberScrollState

@Composable
fun SettingsMainRoute(
    viewModel: SettingsMainViewModel,
    onNavUp: () -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    val baseState by viewModel.collectAsState()
    val sharedViewModel = LocalSharedViewModel.current

    viewModel.collectBaseSideEffect {

    }

    SettingsMainScreen(
        uiState = baseState,
        onActionEvent = viewModel::onEvent,
        onCheckUpdate = { channel ->
            sharedViewModel.onCheckAppRelease(channel = channel)
        },
        onUiEvent = {
            when (it) {
                is SettingsMainEvent.UI.OnNavUp -> onNavUp()
                is SettingsMainEvent.UI.OnNavScreen -> onNavScreen(it.screen)
            }
        },
    )
}

@Composable
private fun SettingsMainScreen(
    uiState: UiState<SettingsMainState>,
    onUiEvent: (SettingsMainEvent.UI) -> Unit,
    onActionEvent: (SettingsMainEvent.Action) -> Unit,
    onCheckUpdate: (Int?) -> Unit = {},
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
        snapAnimationSpec = spring(stiffness = Spring.StiffnessHigh)
    )

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            BgmLargeTopAppBar(
                title = stringResource(Res.string.settings_title),
                scrollBehavior = scrollBehavior,
                actions = {
                    BangumiStatusTopBarAction(
                        state = uiState.data,
                        onActionEvent = onActionEvent
                    )
                },
                onNavigationClick = { onUiEvent(SettingsMainEvent.UI.OnNavUp) }
            )
        }
    ) {
        StateLayout(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(it),
            uiState = uiState,
        ) { state ->
            SettingsMainScreenContent(state, onUiEvent, onActionEvent, onCheckUpdate)
        }
    }
}


@OptIn(ExperimentalCoilApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun SettingsMainScreenContent(
    state: SettingsMainState,
    onUiEvent: (SettingsMainEvent.UI) -> Unit,
    onActionEvent: (SettingsMainEvent.Action) -> Unit,
    onCheckUpdate: (Int?) -> Unit,
) {
    val actionHandler = LocalActionHandler.current
    val platformContext = LocalPlatformContext.current
    val isCheckingAppRelease = currentAppReleaseState().isCheckingAppRelease
    val isLogin = currentIsLogin()
    val settings = currentSettings()
    val coroutineScope = rememberCoroutineScope()
    var showCacheSheet by remember { mutableStateOf(false) }
    var showAboutSheet by remember { mutableStateOf(false) }

    // 首帧即同步图片内存缓存占用，避免设置列表摘要与缓存明细弹窗数值不一致
    LaunchedEffect(platformContext) {
        val imageMemoryBytes = SingletonImageLoader.get(platformContext).memoryCache?.size ?: 0L
        onActionEvent(SettingsMainEvent.Action.OnRefreshCacheDetail(imageMemoryBytes))
    }

    if (showAboutSheet) {
        AboutAppBottomSheet(
            onDismiss = { showAboutSheet = false },
            onOpenForkRepo = {
                showAboutSheet = false
                actionHandler.openInBrowser(WebConstant.URL_FORK_REPO)
            },
            onOpenUpstreamRepo = {
                showAboutSheet = false
                actionHandler.openInBrowser(WebConstant.URL_UPSTREAM_REPO)
            },
        )
    }

    if (showCacheSheet) {
        CacheDetailBottomSheet(
            breakdown = state.cacheBreakdown,
            onDismiss = { showCacheSheet = false },
            onCleanDataCache = { onActionEvent(SettingsMainEvent.Action.OnCleanDataCache) },
            onCleanImageCache = {
                coroutineScope.launch {
                    withContext(Dispatchers.IO) {
                        val imageLoader = SingletonImageLoader.get(platformContext)
                        imageLoader.memoryCache?.clear()
                        imageLoader.diskCache?.clear()
                    }
                    onActionEvent(SettingsMainEvent.Action.OnRefreshCacheDetail(0L))
                }
            },
            onCleanHttpCache = { onActionEvent(SettingsMainEvent.Action.OnCleanHttpCache) },
            onCleanDatabaseCache = { onActionEvent(SettingsMainEvent.Action.OnCleanDatabaseCache) },
            onCleanNamespace = { namespace ->
                onActionEvent(SettingsMainEvent.Action.OnCleanNamespace(namespace))
            },
            onCleanAll = {
                coroutineScope.launch {
                    withContext(Dispatchers.IO) {
                        val imageLoader = SingletonImageLoader.get(platformContext)
                        imageLoader.memoryCache?.clear()
                        imageLoader.diskCache?.clear()
                    }
                    onActionEvent(SettingsMainEvent.Action.OnCleanCache)
                    showCacheSheet = false
                }
            },
        )
    }

    Column(modifier = Modifier.padding(vertical = 16.dp)) {
        if (isLogin) {
            SettingContainer(label = { Text(text = stringResource(Res.string.settings_account)) }) {
                SettingItem(
                    title = stringResource(Res.string.settings_account_info),
                    shape = ListItemDefaults.segmentedShapes(0, 3),
                    leadingContent = { SettingsMenuIcon(Res.drawable.ic_section_account) },
                    onClick = { onUiEvent(SettingsMainEvent.UI.OnNavScreen(Screen.SettingsAccount)) }
                )
                SettingItem(
                    title = stringResource(Res.string.settings_privacy),
                    shape = ListItemDefaults.segmentedShapes(1, 3),
                    leadingContent = { SettingsMenuIcon(Res.drawable.ic_section_privacy) },
                    onClick = { onUiEvent(SettingsMainEvent.UI.OnNavScreen(Screen.SettingsPrivacy)) }
                )
                SettingItem(
                    title = stringResource(Res.string.settings_block_user),
                    shape = ListItemDefaults.segmentedShapes(2, 3),
                    leadingContent = { SettingsMenuIcon(Res.drawable.ic_section_block) },
                    onClick = { onUiEvent(SettingsMainEvent.UI.OnNavScreen(Screen.SettingsBlock)) }
                )
            }
        } else {
            SettingContainer {
                SettingItem(
                    title = stringResource(Res.string.settings_sign_in_title),
                    supportingContent = { Text(text = stringResource(Res.string.settings_sign_in_desc)) },
                    shape = ListItemDefaults.segmentedShapes(0, 1),
                    onClick = { onUiEvent(SettingsMainEvent.UI.OnNavScreen(Screen.SignIn)) }
                )
            }
        }

        SettingContainer(label = { Text(text = stringResource(Res.string.settings_common)) }) {
            SettingItem(
                title = stringResource(Res.string.settings_ui),
                shape = ListItemDefaults.segmentedShapes(0, 4),
                leadingContent = { SettingsMenuIcon(Res.drawable.ic_section_appearance) },
                onClick = { onUiEvent(SettingsMainEvent.UI.OnNavScreen(Screen.SettingsUi)) }
            )
            SettingItem(
                title = stringResource(Res.string.settings_bar),
                shape = ListItemDefaults.segmentedShapes(1, 4),
                leadingContent = { SettingsMenuIcon(Res.drawable.ic_section_nav_bar) },
                onClick = { onUiEvent(SettingsMainEvent.UI.OnNavScreen(Screen.SettingsBar)) }
            )
            SettingItem(
                title = stringResource(Res.string.settings_network),
                shape = ListItemDefaults.segmentedShapes(2, 4),
                leadingContent = { SettingsMenuIcon(Res.drawable.ic_section_network) },
                supportingContent = { Text(text = stringResource(Res.string.settings_network_desc)) },
                onClick = { onUiEvent(SettingsMainEvent.UI.OnNavScreen(Screen.SettingsNetwork)) }
            )
            val cacheSummaryText = when {
                state.cacheSize.isBlank() -> ""
                state.cacheBreakdown.totalEntries > 0 -> stringResource(
                    Res.string.settings_cache_summary_with_count,
                    state.cacheSize,
                    state.cacheBreakdown.totalEntries,
                )
                else -> state.cacheSize
            }
            SettingItem(
                title = stringResource(Res.string.settings_clean_cache),
                shape = ListItemDefaults.segmentedShapes(3, 4),
                leadingContent = { SettingsMenuIcon(Res.drawable.ic_section_cache) },
                trailingContent = if (cacheSummaryText.isNotBlank()) {
                    {
                        Text(
                            text = cacheSummaryText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    null
                },
                onClick = {
                    val imageMemoryBytes = SingletonImageLoader.get(platformContext).memoryCache?.size ?: 0L
                    onActionEvent(SettingsMainEvent.Action.OnRefreshCacheDetail(imageMemoryBytes))
                    showCacheSheet = true
                }
            )
        }

        SettingContainer(label = { Text(text = stringResource(Res.string.settings_updates_and_about)) }) {
            SettingSwitchItem(
                title = stringResource(Res.string.settings_update_notify),
                shape = ListItemDefaults.segmentedShapes(0, 6),
                value = settings.network.updateNotify,
                onValueChange = {
                    onActionEvent(SettingsMainEvent.Action.OnUpdateNotify(it))
                },
            )
            SettingOptionItem(
                title = stringResource(Res.string.settings_update_channel),
                shape = ListItemDefaults.segmentedShapes(1, 6),
                value = SettingUpdateChannel.string(settings.network.updateChannel),
                items = TabTokens.settingUpdateChannels,
                enabled = !isCheckingAppRelease,
                onClick = { channel ->
                    onActionEvent(SettingsMainEvent.Action.OnUpdateChannel(channel))
                    onCheckUpdate(channel)
                },
            )
            SettingItem(
                title = stringResource(Res.string.settings_update_check),
                supportingContent = {
                    Text(
                        text = if (isCheckingAppRelease) {
                            stringResource(Res.string.settings_update_checking)
                        } else {
                            stringResource(Res.string.settings_update_check_desc)
                        }
                    )
                },
                shape = ListItemDefaults.segmentedShapes(2, 6),
                enabled = !isCheckingAppRelease,
                trailingContent = {
                    if (isCheckingAppRelease) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        SettingItemTrailing()
                    }
                },
                onClick = { onCheckUpdate(null) },
            )
            SettingItem(
                title = stringResource(Res.string.settings_about_app),
                shape = ListItemDefaults.segmentedShapes(3, 6),
                leadingContent = { SettingsMenuIcon(Res.drawable.ic_section_app) },
                supportingContent = { Text(text = stringResource(Res.string.settings_about_app_desc)) },
                trailingContent = AppVersion.versionName.takeIf { it.isNotBlank() }?.let { version ->
                    {
                        Text(
                            text = version,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                onClick = { showAboutSheet = true }
            )
            SettingItem(
                title = stringResource(Res.string.settings_about_upstream),
                shape = ListItemDefaults.segmentedShapes(4, 6),
                leadingContent = { SettingsMenuIcon(Res.drawable.ic_section_source) },
                supportingContent = { Text(text = stringResource(Res.string.settings_about_upstream_desc)) },
                trailingContent = null,
                onClick = { actionHandler.openInBrowser(WebConstant.URL_UPSTREAM_REPO) }
            )
            SettingItem(
                title = stringResource(Res.string.settings_about_author),
                shape = ListItemDefaults.segmentedShapes(5, 6),
                leadingContent = { SettingsMenuIcon(Res.drawable.ic_section_author) },
                supportingContent = { Text(text = stringResource(Res.string.settings_about_author_desc)) },
                trailingContent = null,
                onClick = { actionHandler.openInBrowser(WebConstant.URL_UPSTREAM_AUTHOR) }
            )
        }

        SettingContainer(label = { Text(text = stringResource(Res.string.settings_relate)) }) {
            SettingItem(
                title = stringResource(Res.string.settings_feedback),
                shape = ListItemDefaults.segmentedShapes(0, 2),
                leadingContent = { SettingsMenuIcon(Res.drawable.ic_section_feedback) },
                supportingContent = { Text(text = stringResource(Res.string.settings_feedback_desc)) },
                trailingContent = null,
                onClick = { actionHandler.openInBrowser(WebConstant.URL_FORK_ISSUES) }
            )
            SettingItem(
                title = stringResource(Res.string.settings_source),
                shape = ListItemDefaults.segmentedShapes(1, 2),
                leadingContent = { SettingsMenuIcon(Res.drawable.ic_section_source) },
                supportingContent = { Text(text = stringResource(Res.string.settings_source_desc)) },
                trailingContent = null,
                onClick = { actionHandler.openInBrowser(WebConstant.URL_FORK_REPO) }
            )
        }

        if (isLogin) {
            val confirmLogoutDialog = rememberAlertDialogState()
            BgmAlertDialog(
                state = confirmLogoutDialog,
                title = stringResource(Res.string.settings_logout),
                text = stringResource(Res.string.settings_logout_desc),
                onConfirm = {
                    onActionEvent(SettingsMainEvent.Action.OnLogout)
                }
            )

            Spacer(Modifier.height(zenContentBottomPadding()))
            SettingContainer {
                SettingItem(
                    title = stringResource(Res.string.settings_logout),
                    shape = ListItemDefaults.segmentedShapes(0, 1),
                    divider = false,
                    trailingContent = null,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    ),
                    onClick = { confirmLogoutDialog.show() }
                )
            }
        }
        Spacer(Modifier.height(zenContentBottomPadding()))
    }
}

@Composable
private fun SettingsMenuIcon(icon: DrawableResource) {
    Icon(
        painter = painterResource(icon),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/**
 * 关于应用底部弹窗。
 *
 * 展示 Fork 分支说明、对原作者与上游贡献者的致谢、GPL-3.0 协议声明，
 * 并提供访问 Fork 仓库与上游仓库的入口。
 *
 * @param onDismiss 关闭弹窗回调
 * @param onOpenForkRepo 打开 Fork 仓库回调
 * @param onOpenUpstreamRepo 打开上游原项目仓库回调
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AboutAppBottomSheet(
    onDismiss: () -> Unit,
    onOpenForkRepo: () -> Unit,
    onOpenUpstreamRepo: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val currentOnOpenForkRepo by rememberUpdatedState(onOpenForkRepo)
    val currentOnOpenUpstreamRepo by rememberUpdatedState(onOpenUpstreamRepo)
    val dismissController = remember(sheetState, scope) {
        AboutSheetDismissController(
            scope = scope,
            isVisible = { sheetState.isVisible },
            hideSheet = { sheetState.hide() },
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.extraLarge,
    ) {
        HideDialogStatusBar()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberSheetScrollState())
                .padding(horizontal = ContentMargin)
                .padding(bottom = ContentMargin),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            Text(
                text = stringResource(Res.string.settings_about_dialog_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            AppVersion.versionName.takeIf { it.isNotBlank() }?.let { version ->
                Text(
                    text = stringResource(Res.string.settings_version, version),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Column(
                    modifier = Modifier.padding(ContentMargin),
                ) {
                    Text(
                        text = stringResource(Res.string.settings_about_dialog_fork_notice),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(
                    modifier = Modifier.padding(ContentMargin),
                    verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                ) {
                    AboutSection(
                        title = stringResource(Res.string.settings_about_dialog_acknowledgment_title),
                        body = stringResource(Res.string.settings_about_dialog_acknowledgment_body),
                    )
                    AboutSection(
                        title = stringResource(Res.string.settings_about_dialog_license_title),
                        body = stringResource(Res.string.settings_about_dialog_license_body),
                    )
                }
            }

            Spacer(modifier = Modifier.height(ContentMarginHalf))
            Button(
                onClick = { dismissController.dismissThen { currentOnOpenForkRepo() } },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
            ) {
                Text(text = stringResource(Res.string.settings_about_dialog_open_fork))
            }
            FilledTonalButton(
                onClick = { dismissController.dismissThen { currentOnOpenUpstreamRepo() } },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
            ) {
                Text(text = stringResource(Res.string.settings_about_dialog_open_upstream))
            }
            TextButton(
                onClick = { dismissController.dismissThen { currentOnDismiss() } },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
            ) {
                Text(text = stringResource(Res.string.settings_about_dialog_close))
            }
        }
    }
}

/**
 * 关于弹窗按钮关闭动画协调器，防止连点重复触发退场协程，并在隐藏动画结束后执行后续动作。
 *
 * @param scope 执行隐藏动画的协程作用域。
 * @param isVisible 判断底部弹窗当前是否可见。
 * @param hideSheet 挂起执行底部弹窗隐藏动画的操作。
 */
internal class AboutSheetDismissController(
    private val scope: CoroutineScope,
    private val isVisible: () -> Boolean,
    private val hideSheet: suspend () -> Unit,
) {
    var isDismissing: Boolean = false
        private set

    /**
     * 先播放底部弹窗退场动画，完成后再执行 [onAfterHide]；退场进行中或作用域已取消时忽略重复触发。
     *
     * @param onAfterHide 弹窗隐藏完成后执行的回调。
     */
    fun dismissThen(onAfterHide: () -> Unit) {
        if (isDismissing || !scope.isActive) return
        isDismissing = true
        scope.launch {
            try {
                if (isVisible()) {
                    hideSheet()
                }
            } finally {
                isDismissing = false
                if (coroutineContext.isActive) {
                    onAfterHide()
                }
            }
        }
    }
}

/**
 * 关于弹窗中的标题与说明段落。
 *
 * @param title 段落标题
 * @param body 段落正文
 */
@Composable
private fun AboutSection(
    title: String,
    body: String,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * 存储与缓存明细底部弹窗。
 *
 * 展示总占用、命中率、分类占用及按模块分布，并提供单项与全部清理入口。
 *
 * @param breakdown 缓存分类与命名空间明细
 * @param onDismiss 关闭弹窗回调
 * @param onCleanDataCache 清理页面与数据缓存回调
 * @param onCleanImageCache 清理图片缓存回调
 * @param onCleanHttpCache 清理 HTTP 缓存回调
 * @param onCleanDatabaseCache 清理数据库临时缓存回调
 * @param onCleanNamespace 清理指定命名空间回调
 * @param onCleanAll 清空全部缓存回调
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CacheDetailBottomSheet(
    breakdown: ComposeCacheBreakdown,
    onDismiss: () -> Unit,
    onCleanDataCache: () -> Unit,
    onCleanImageCache: () -> Unit,
    onCleanHttpCache: () -> Unit,
    onCleanDatabaseCache: () -> Unit,
    onCleanNamespace: (String) -> Unit,
    onCleanAll: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.extraLarge,
    ) {
        HideDialogStatusBar()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberSheetScrollState())
                .padding(horizontal = ContentMargin)
                .padding(bottom = ContentMargin),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            Text(
                text = stringResource(Res.string.settings_cache_sheet_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )

            if (breakdown.isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            CacheSummaryCard(breakdown = breakdown)

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    CacheCategoryRow(
                        title = stringResource(Res.string.settings_cache_category_data),
                        description = stringResource(
                            Res.string.settings_cache_category_data_desc,
                            breakdown.dataMemorySize,
                            breakdown.dataMemoryEntries,
                            breakdown.dataDiskSize,
                            breakdown.dataDiskEntries,
                        ),
                        onClean = onCleanDataCache,
                    )
                    CacheCategoryRow(
                        title = stringResource(Res.string.settings_cache_category_image),
                        description = stringResource(
                            Res.string.settings_cache_category_image_desc,
                            breakdown.imageMemorySize,
                            breakdown.imageDiskSize,
                        ),
                        onClean = onCleanImageCache,
                    )
                    CacheCategoryRow(
                        title = stringResource(Res.string.settings_cache_category_http),
                        description = stringResource(
                            Res.string.settings_cache_category_http_desc,
                            breakdown.httpDiskSize,
                        ),
                        onClean = onCleanHttpCache,
                    )
                    CacheCategoryRow(
                        title = stringResource(Res.string.settings_cache_category_database),
                        description = stringResource(Res.string.settings_cache_category_database_desc),
                        onClean = onCleanDatabaseCache,
                    )
                }
            }

            Spacer(modifier = Modifier.height(ContentMarginHalf))
            Text(
                text = stringResource(Res.string.settings_cache_namespace_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (breakdown.namespaces.isEmpty()) {
                Text(
                    text = stringResource(Res.string.settings_cache_namespace_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = ContentMarginHalf),
                )
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        breakdown.namespaces.forEach { item ->
                            CacheNamespaceRow(
                                item = item,
                                onClean = { onCleanNamespace(item.namespace) },
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(ContentMarginHalf))
            Button(
                onClick = onCleanAll,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) {
                Text(text = stringResource(Res.string.settings_cache_action_clean_all))
            }

            Text(
                text = stringResource(Res.string.settings_cache_note_keep_login),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * 缓存总览卡片。
 *
 * @param breakdown 缓存分类与命名空间明细
 */
@Composable
private fun CacheSummaryCard(breakdown: ComposeCacheBreakdown) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.padding(ContentMargin),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            Text(
                text = breakdown.totalSize.ifBlank { "0 B" },
                style = MaterialTheme.typography.headlineMedium.tabularNums(),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(ContentMargin),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(
                        Res.string.settings_cache_total_entries,
                        breakdown.totalEntries,
                    ),
                    style = MaterialTheme.typography.bodySmall.tabularNums(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                breakdown.hitRatePercent?.let { rate ->
                    Text(
                        text = stringResource(Res.string.settings_cache_hit_rate, rate),
                        style = MaterialTheme.typography.bodySmall.tabularNums(),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

/**
 * 单个缓存分类行。
 *
 * @param title 分类名称
 * @param description 分类占用详情文案
 * @param onClean 点击清理该分类回调
 */
@Composable
private fun CacheCategoryRow(
    title: String,
    description: String,
    onClean: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = ContentMarginHalf),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = ContentMarginHalf),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall.tabularNums(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextButton(onClick = onClean) {
            Text(text = stringResource(Res.string.settings_cache_action_clean))
        }
    }
}

/**
 * 单个缓存命名空间分布行。
 *
 * @param item 命名空间统计项
 * @param onClean 点击清理该命名空间回调
 */
@Composable
private fun CacheNamespaceRow(
    item: ComposeCacheNamespaceItem,
    onClean: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = resolveCacheNamespaceLabel(item.namespace),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(
                    Res.string.settings_cache_namespace_item_desc,
                    item.entries,
                    item.formattedSize,
                ),
                style = MaterialTheme.typography.bodySmall.tabularNums(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextButton(onClick = onClean) {
            Text(text = stringResource(Res.string.settings_cache_action_clean))
        }
    }
}

/**
 * 将缓存命名空间标识映射为面向用户的本地化名称。
 *
 * @param namespace 缓存命名空间标识
 * @return 本地化显示名称
 */
@Composable
private fun resolveCacheNamespaceLabel(namespace: String): String {
    return when (namespace) {
        CacheNamespace.DEFAULT -> stringResource(Res.string.settings_cache_namespace_default)
        CacheNamespace.HOME -> stringResource(Res.string.settings_cache_namespace_home)
        CacheNamespace.SUBJECT -> stringResource(Res.string.settings_cache_namespace_subject)
        CacheNamespace.MONO -> stringResource(Res.string.settings_cache_namespace_mono)
        CacheNamespace.USER -> stringResource(Res.string.settings_cache_namespace_user)
        CacheNamespace.CALENDAR -> stringResource(Res.string.settings_cache_namespace_calendar)
        CacheNamespace.GALLERY -> stringResource(Res.string.settings_cache_namespace_gallery)
        CacheNamespace.BROWSER -> stringResource(Res.string.settings_cache_namespace_browser)
        CacheNamespace.DOUBAN -> stringResource(Res.string.settings_cache_namespace_douban)
        CacheNamespace.API -> stringResource(Res.string.settings_cache_namespace_api)
        CacheNamespace.INDEX -> stringResource(Res.string.settings_cache_namespace_index)
        else -> namespace
    }
}
