package top.xihale.bangumi.mini.features.settings.network

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_domain
import top.xihale.bangumi.mini.core_resource.resources.global_proxy
import top.xihale.bangumi.mini.core_resource.resources.global_req_timeout
import top.xihale.bangumi.mini.core_resource.resources.global_update
import top.xihale.bangumi.mini.core_resource.resources.settings_domain_bgm
import top.xihale.bangumi.mini.core_resource.resources.settings_domain_bgm_change_desc
import top.xihale.bangumi.mini.core_resource.resources.settings_domain_bgm_change_title
import top.xihale.bangumi.mini.core_resource.resources.settings_domain_resolver
import top.xihale.bangumi.mini.core_resource.resources.settings_domain_resolver_desc
import top.xihale.bangumi.mini.core_resource.resources.settings_dou_ban
import top.xihale.bangumi.mini.core_resource.resources.settings_dou_ban_key
import top.xihale.bangumi.mini.core_resource.resources.settings_dou_ban_key_desc
import top.xihale.bangumi.mini.core_resource.resources.settings_dou_ban_ua
import top.xihale.bangumi.mini.core_resource.resources.settings_dou_ban_ua_desc
import top.xihale.bangumi.mini.core_resource.resources.settings_network
import top.xihale.bangumi.mini.core_resource.resources.settings_proxy_bypass_tip
import top.xihale.bangumi.mini.core_resource.resources.settings_timeout_request
import top.xihale.bangumi.mini.core_resource.resources.settings_timeout_socket
import top.xihale.bangumi.mini.core_resource.resources.settings_tls_fragment
import top.xihale.bangumi.mini.core_resource.resources.settings_update_channel
import top.xihale.bangumi.mini.core_resource.resources.settings_update_check
import top.xihale.bangumi.mini.core_resource.resources.settings_update_check_desc
import top.xihale.bangumi.mini.core_resource.resources.settings_update_checking
import top.xihale.bangumi.mini.core_resource.resources.settings_update_notify
import top.xihale.bangumi.mini.features.settings.network.business.SettingsNetworkEvent
import top.xihale.bangumi.mini.features.settings.network.business.SettingsNetworkState
import top.xihale.bangumi.mini.features.settings.network.business.SettingsNetworkViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.settings.SettingUpdateChannel
import top.xihale.bangumi.mini.shared.data.manager.shared.LocalSharedState
import top.xihale.bangumi.mini.shared.data.manager.shared.LocalSharedViewModel
import top.xihale.bangumi.mini.shared.data.manager.shared.currentSettings
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmLargeTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.BgmAlertDialog
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.rememberAlertDialogState
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.settings.SettingContainer
import top.xihale.bangumi.mini.shared.ui.component.settings.SettingInputItem
import top.xihale.bangumi.mini.shared.ui.component.settings.SettingItem
import top.xihale.bangumi.mini.shared.ui.component.settings.SettingItemTrailing
import top.xihale.bangumi.mini.shared.ui.component.settings.SettingOptionItem
import top.xihale.bangumi.mini.shared.ui.component.settings.SettingSwitchItem
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import org.jetbrains.compose.resources.stringResource
import org.orbitmvi.orbit.compose.collectAsState
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpScrollState as rememberScrollState

@Composable
fun SettingsNetworkRoute(
    viewModel: SettingsNetworkViewModel,
    onNavUp: () -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    val baseState by viewModel.collectAsState()
    val sharedViewModel = LocalSharedViewModel.current

    viewModel.collectBaseSideEffect { }

    SettingsNetworkScreen(
        uiState = baseState,
        onActionEvent = viewModel::onEvent,
        onCheckUpdate = { channel ->
            sharedViewModel.onCheckAppRelease(channel = channel)
        },
        onUiEvent = {
            when (it) {
                is SettingsNetworkEvent.UI.OnNavUp -> onNavUp()
                is SettingsNetworkEvent.UI.OnNavScreen -> onNavScreen(it.screen)
            }
        },
    )
}

@Composable
private fun SettingsNetworkScreen(
    uiState: UiState<SettingsNetworkState>,
    onUiEvent: (SettingsNetworkEvent.UI) -> Unit,
    onActionEvent: (SettingsNetworkEvent.Action) -> Unit,
    onCheckUpdate: (Int?) -> Unit = {},
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            BgmLargeTopAppBar(
                title = stringResource(Res.string.settings_network),
                scrollBehavior = scrollBehavior,
                onNavigationClick = { onUiEvent(SettingsNetworkEvent.UI.OnNavUp) }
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
            SettingsNetworkScreenContent(state, onUiEvent, onActionEvent, onCheckUpdate)
        }
    }
}


@Composable
private fun SettingsNetworkScreenContent(
    state: SettingsNetworkState,
    onUiEvent: (SettingsNetworkEvent.UI) -> Unit,
    onActionEvent: (SettingsNetworkEvent.Action) -> Unit,
    onCheckUpdate: (Int?) -> Unit,
) {
    val settings = currentSettings()
    val isCheckingAppRelease = LocalSharedState.current.isCheckingAppRelease

    Column(
        modifier = Modifier.padding(
            top = ContentMargin,
            bottom = zenContentBottomPadding(),
        )
    ) {
        SettingContainer(label = { Text(text = stringResource(Res.string.global_domain)) }) {
            val sharedState = LocalSharedState.current
            val changeBgmHostDialog = rememberAlertDialogState()
            var pendingBgmHost by remember { mutableStateOf("") }

            BgmAlertDialog(
                state = changeBgmHostDialog,
                title = stringResource(Res.string.settings_domain_bgm_change_title),
                text = stringResource(Res.string.settings_domain_bgm_change_desc),
                onConfirm = {
                    onActionEvent(SettingsNetworkEvent.Action.OnUpdateBgmHost(pendingBgmHost))
                }
            )

            SettingOptionItem(
                title = stringResource(Res.string.settings_domain_bgm),
                shape = ListItemDefaults.segmentedShapes(0, 1),
                value = settings.network.bgmHost,
                items = TabTokens.settingBangumiHosts,
                onClick = {
                    pendingBgmHost = it

                    if (it != settings.network.bgmHost && sharedState.isLogin) {
                        changeBgmHostDialog.show()
                    } else {
                        onActionEvent(SettingsNetworkEvent.Action.OnUpdateBgmHost(it))
                    }
                }
            )
        }

        SettingContainer(label = { Text(text = stringResource(Res.string.global_proxy)) }) {
            SettingSwitchItem(
                title = stringResource(Res.string.settings_tls_fragment),
                description = stringResource(Res.string.settings_proxy_bypass_tip),
                shape = ListItemDefaults.segmentedShapes(0, 2),
                value = settings.network.customResolve,
                onValueChange = {
                    onActionEvent(SettingsNetworkEvent.Action.OnUpdate(settings.network.copy(customResolve = it)))
                },
            )
            SettingItem(
                title = stringResource(Res.string.settings_domain_resolver),
                supportingContent = {
                    Text(text = stringResource(Res.string.settings_domain_resolver_desc))
                },
                enabled = settings.network.customResolve,
                shape = ListItemDefaults.segmentedShapes(1, 2),
                onClick = {
                    onUiEvent(SettingsNetworkEvent.UI.OnNavScreen(Screen.DnsResolver))
                }
            )
        }

        SettingContainer(label = { Text(text = stringResource(Res.string.global_req_timeout)) }) {
            SettingOptionItem(
                title = stringResource(Res.string.settings_timeout_request),
                shape = ListItemDefaults.segmentedShapes(0, 2),
                value = (settings.network.connectTimeoutMillis / 1000).toString() + "s",
                items = TabTokens.settingTimeoutItems,
                onClick = {
                    onActionEvent(SettingsNetworkEvent.Action.OnUpdate(settings.network.copy(connectTimeoutMillis = it)))
                }
            )
            SettingOptionItem(
                title = stringResource(Res.string.settings_timeout_socket),
                shape = ListItemDefaults.segmentedShapes(1, 2),
                value = (settings.network.socketTimeoutMillis / 1000).toString() + "s",
                items = TabTokens.settingTimeoutItems,
                onClick = {
                    onActionEvent(SettingsNetworkEvent.Action.OnUpdate(settings.network.copy(socketTimeoutMillis = it)))
                }
            )
        }

        SettingContainer(label = { Text(text = stringResource(Res.string.settings_dou_ban)) }) {
            SettingInputItem(
                title = stringResource(Res.string.settings_dou_ban_key),
                description = stringResource(Res.string.settings_dou_ban_key_desc),
                shape = ListItemDefaults.segmentedShapes(0, 2),
                value = settings.network.douBanKey,
                displayValue = maskSecretValue(settings.network.douBanKey),
                onClick = {
                    onActionEvent(SettingsNetworkEvent.Action.OnUpdate(settings.network.copy(douBanKey = it)))
                }
            )

            SettingInputItem(
                title = stringResource(Res.string.settings_dou_ban_ua),
                description = stringResource(Res.string.settings_dou_ban_ua_desc),
                shape = ListItemDefaults.segmentedShapes(1, 2),
                value = settings.network.douBanUA,
                onClick = {
                    onActionEvent(SettingsNetworkEvent.Action.OnUpdate(settings.network.copy(douBanUA = it)))
                }
            )
        }

        SettingContainer(label = { Text(text = stringResource(Res.string.global_update)) }) {
            SettingSwitchItem(
                title = stringResource(Res.string.settings_update_notify),
                shape = ListItemDefaults.segmentedShapes(0, 3),
                value = settings.network.updateNotify,
                onValueChange = {
                    onActionEvent(SettingsNetworkEvent.Action.OnUpdateNotify(it))
                },
            )

            SettingOptionItem(
                title = stringResource(Res.string.settings_update_channel),
                shape = ListItemDefaults.segmentedShapes(1, 3),
                value = SettingUpdateChannel.string(settings.network.updateChannel),
                items = TabTokens.settingUpdateChannels,
                enabled = !isCheckingAppRelease,
                onClick = { channel ->
                    onActionEvent(SettingsNetworkEvent.Action.OnUpdateChannel(channel))
                    onCheckUpdate(channel)
                }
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
                shape = ListItemDefaults.segmentedShapes(2, 3),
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
                onClick = {
                    onCheckUpdate(null)
                }
            )
        }
    }
}


/**
 * 将敏感密钥字符串脱敏为掩码文本，避免在设置列表中明文展示。
 *
 * @param secret 原始密钥文本。
 * @return 脱敏后的展示文本；空字符串原样返回，长度大于 4 时保留末尾 4 位。
 */
private fun maskSecretValue(secret: String): String {
    if (secret.isBlank()) return ""
    return if (secret.length > 4) {
        "••••${secret.takeLast(4)}"
    } else {
        "•".repeat(secret.length)
    }
}

@Preview
@Composable
private fun PreviewScreen() {
    PreviewColumn(modifier = Modifier.fillMaxSize()) {
        SettingsNetworkScreen(
            uiState = UiState(SettingsNetworkState()),
            onUiEvent = {},
            onActionEvent = {}
        )
    }
}
