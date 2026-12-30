package top.xihale.bangumi.mini.features.settings.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.settings_appearance
import top.xihale.bangumi.mini.core_resource.resources.settings_behavior
import top.xihale.bangumi.mini.core_resource.resources.settings_cache_state
import top.xihale.bangumi.mini.core_resource.resources.settings_cache_state_desc
import top.xihale.bangumi.mini.core_resource.resources.settings_deeplink
import top.xihale.bangumi.mini.core_resource.resources.settings_indication
import top.xihale.bangumi.mini.core_resource.resources.settings_navigation_animation
import top.xihale.bangumi.mini.core_resource.resources.settings_theme
import top.xihale.bangumi.mini.core_resource.resources.settings_time_machine_grid_limit
import top.xihale.bangumi.mini.core_resource.resources.settings_top_app_bar_scroll_up
import top.xihale.bangumi.mini.core_resource.resources.settings_top_app_bar_scroll_up_desc
import top.xihale.bangumi.mini.core_resource.resources.settings_hide_status_bar
import top.xihale.bangumi.mini.core_resource.resources.settings_hide_status_bar_desc
import top.xihale.bangumi.mini.core_resource.resources.settings_zen_mode
import top.xihale.bangumi.mini.core_resource.resources.settings_zen_mode_desc
import top.xihale.bangumi.mini.core_resource.resources.settings_tracking_desc
import top.xihale.bangumi.mini.core_resource.resources.settings_tracking_desc_desc
import top.xihale.bangumi.mini.core_resource.resources.settings_tracking_show_game
import top.xihale.bangumi.mini.core_resource.resources.settings_tracking_show_game_desc
import top.xihale.bangumi.mini.core_resource.resources.settings_tracking_sort_mode
import top.xihale.bangumi.mini.core_resource.resources.settings_ui
import top.xihale.bangumi.mini.features.settings.ui.business.SettingsUiEvent
import top.xihale.bangumi.mini.features.settings.ui.business.SettingsUiState
import top.xihale.bangumi.mini.features.settings.ui.business.SettingsUiViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.settings.SettingIndication
import top.xihale.bangumi.mini.shared.core.types.settings.SettingNavigationAnimation
import top.xihale.bangumi.mini.shared.core.types.settings.SettingTheme
import top.xihale.bangumi.mini.shared.core.types.settings.SettingTrackingSortMode
import top.xihale.bangumi.mini.shared.data.manager.shared.currentSettings
import top.xihale.bangumi.mini.shared.libnative.System
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmLargeTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.settings.SettingContainer
import top.xihale.bangumi.mini.shared.ui.component.settings.SettingItem
import top.xihale.bangumi.mini.shared.ui.component.settings.SettingOptionItem
import top.xihale.bangumi.mini.shared.ui.component.settings.SettingSwitchItem
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens.settingIndicationItems
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens.settingNavigationAnimationItems
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import org.jetbrains.compose.resources.stringResource
import org.orbitmvi.orbit.compose.collectAsState
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpScrollState as rememberScrollState

@Composable
fun SettingsUiRoute(
    viewModel: SettingsUiViewModel,
    onNavUp: () -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    val baseState by viewModel.collectAsState()

    viewModel.collectBaseSideEffect {

    }

    SettingsUiScreen(
        uiState = baseState,
        onActionEvent = viewModel::onEvent,
        onUiEvent = {
            when (it) {
                is SettingsUiEvent.UI.OnNavUp -> onNavUp()
                is SettingsUiEvent.UI.OnNavScreen -> onNavScreen(it.screen)
            }
        },
    )
}

@Composable
private fun SettingsUiScreen(
    uiState: UiState<SettingsUiState>,
    onUiEvent: (SettingsUiEvent.UI) -> Unit,
    onActionEvent: (SettingsUiEvent.Action) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            BgmLargeTopAppBar(
                title = stringResource(Res.string.settings_ui),
                scrollBehavior = scrollBehavior,
                onNavigationClick = { onUiEvent(SettingsUiEvent.UI.OnNavUp) }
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
            SettingsUiScreenContent(state, onUiEvent, onActionEvent)
        }
    }
}


@Composable
private fun SettingsUiScreenContent(
    state: SettingsUiState,
    onUiEvent: (SettingsUiEvent.UI) -> Unit,
    onActionEvent: (SettingsUiEvent.Action) -> Unit,
) {
    val settings = currentSettings()

    Column(
        modifier = Modifier.padding(
            top = ContentMargin,
            bottom = zenContentBottomPadding(),
        )
    ) {
        SettingContainer(label = { Text(text = stringResource(Res.string.settings_appearance)) }) {
            SettingOptionItem(
                title = stringResource(Res.string.settings_theme),
                shape = ListItemDefaults.segmentedShapes(0, 6),
                value = stringResource(SettingTheme.string(settings.ui.theme)),
                items = TabTokens.settingThemeItems,
                onClick = {
                    onActionEvent(SettingsUiEvent.Action.OnUpdate(settings.ui.copy(theme = it)))
                }
            )

            SettingOptionItem(
                title = stringResource(Res.string.settings_indication),
                shape = ListItemDefaults.segmentedShapes(1, 6),
                items = settingIndicationItems,
                value = stringResource(SettingIndication.string(settings.ui.indication)),
                onClick = {
                    onActionEvent(SettingsUiEvent.Action.OnUpdate(settings.ui.copy(indication = it)))
                }
            )

            SettingOptionItem(
                title = stringResource(Res.string.settings_navigation_animation),
                shape = ListItemDefaults.segmentedShapes(2, 6),
                value = stringResource(SettingNavigationAnimation.string(settings.ui.navigationAnimation)),
                items = settingNavigationAnimationItems,
                onClick = {
                    onActionEvent(SettingsUiEvent.Action.OnUpdate(settings.ui.copy(navigationAnimation = it)))
                }
            )

            SettingSwitchItem(
                title = stringResource(Res.string.settings_zen_mode),
                shape = ListItemDefaults.segmentedShapes(3, 6),
                description = stringResource(Res.string.settings_zen_mode_desc),
                value = settings.ui.zenMode,
                onValueChange = {
                    onActionEvent(SettingsUiEvent.Action.OnUpdate(settings.ui.copy(zenMode = it)))
                },
            )

            SettingSwitchItem(
                title = stringResource(Res.string.settings_hide_status_bar),
                shape = ListItemDefaults.segmentedShapes(4, 6),
                description = stringResource(Res.string.settings_hide_status_bar_desc),
                value = settings.ui.hideStatusBar,
                onValueChange = {
                    onActionEvent(SettingsUiEvent.Action.OnUpdate(settings.ui.copy(hideStatusBar = it)))
                },
            )

            SettingOptionItem(
                title = stringResource(Res.string.settings_time_machine_grid_limit),
                shape = ListItemDefaults.segmentedShapes(5, 6),
                value = settings.ui.timeMachineGridLimit.toString(),
                items = TabTokens.settingTimeMachineGridLimitItems,
                onClick = {
                    onActionEvent(SettingsUiEvent.Action.OnUpdate(settings.ui.copy(timeMachineGridLimit = it)))
                }
            )
        }

        SettingContainer(label = { Text(text = stringResource(Res.string.settings_behavior)) }) {
            SettingSwitchItem(
                title = stringResource(Res.string.settings_top_app_bar_scroll_up),
                shape = ListItemDefaults.segmentedShapes(0, 6),
                description = stringResource(Res.string.settings_top_app_bar_scroll_up_desc),
                value = settings.ui.topAppBarScrollUp,
                onValueChange = {
                    onActionEvent(SettingsUiEvent.Action.OnUpdate(settings.ui.copy(topAppBarScrollUp = it)))
                },
            )

            SettingOptionItem(
                title = stringResource(Res.string.settings_tracking_sort_mode),
                shape = ListItemDefaults.segmentedShapes(1, 6),
                value = stringResource(SettingTrackingSortMode.string(settings.ui.trackingSortMode)),
                items = TabTokens.settingTrackingSortModeItems,
                onClick = {
                    onActionEvent(SettingsUiEvent.Action.OnUpdate(settings.ui.copy(trackingSortMode = it)))
                },
            )

            SettingSwitchItem(
                title = stringResource(Res.string.settings_tracking_desc),
                description = stringResource(Res.string.settings_tracking_desc_desc),
                shape = ListItemDefaults.segmentedShapes(2, 6),
                value = settings.ui.trackingDesc,
                onValueChange = {
                    onActionEvent(SettingsUiEvent.Action.OnUpdate(settings.ui.copy(trackingDesc = it)))
                },
            )

            SettingSwitchItem(
                title = stringResource(Res.string.settings_tracking_show_game),
                description = stringResource(Res.string.settings_tracking_show_game_desc),
                shape = ListItemDefaults.segmentedShapes(3, 6),
                value = settings.ui.trackingShowGameInAll,
                onValueChange = {
                    onActionEvent(SettingsUiEvent.Action.OnUpdate(settings.ui.copy(trackingShowGameInAll = it)))
                },
            )

            SettingSwitchItem(
                title = stringResource(Res.string.settings_cache_state),
                shape = ListItemDefaults.segmentedShapes(4, 6),
                description = stringResource(Res.string.settings_cache_state_desc),
                value = settings.ui.cacheState,
                onValueChange = {
                    onActionEvent(SettingsUiEvent.Action.OnUpdate(settings.ui.copy(cacheState = it)))
                },
            )

            SettingItem(
                title = stringResource(Res.string.settings_deeplink),
                shape = ListItemDefaults.segmentedShapes(5, 6),
                onClick = {
                    System.launchDeeplinkSettings()
                }
            )
        }
    }
}


@Preview
@Composable
private fun SettingsUiScreenPreview() {
    PreviewColumn {
        SettingsUiScreen(
            uiState = UiState(data = SettingsUiState()),
            onUiEvent = {},
            onActionEvent = {}
        )
    }
}
