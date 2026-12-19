package com.xiaoyv.bangumi.features.settings.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.xiaoyv.bangumi.core_resource.resources.Res
import com.xiaoyv.bangumi.core_resource.resources.settings_appearance
import com.xiaoyv.bangumi.core_resource.resources.settings_cache_state
import com.xiaoyv.bangumi.core_resource.resources.settings_cache_state_desc
import com.xiaoyv.bangumi.core_resource.resources.settings_content
import com.xiaoyv.bangumi.core_resource.resources.settings_deeplink
import com.xiaoyv.bangumi.core_resource.resources.settings_indication
import com.xiaoyv.bangumi.core_resource.resources.settings_navigation_animation
import com.xiaoyv.bangumi.core_resource.resources.settings_performance
import com.xiaoyv.bangumi.core_resource.resources.settings_theme
import com.xiaoyv.bangumi.core_resource.resources.settings_time_machine_grid_limit
import com.xiaoyv.bangumi.core_resource.resources.settings_top_app_bar_scroll_up
import com.xiaoyv.bangumi.core_resource.resources.settings_top_app_bar_scroll_up_desc
import com.xiaoyv.bangumi.core_resource.resources.settings_tracking_desc
import com.xiaoyv.bangumi.core_resource.resources.settings_tracking_desc_desc
import com.xiaoyv.bangumi.core_resource.resources.settings_ui
import com.xiaoyv.bangumi.features.settings.ui.business.SettingsUiEvent
import com.xiaoyv.bangumi.features.settings.ui.business.SettingsUiState
import com.xiaoyv.bangumi.features.settings.ui.business.SettingsUiViewModel
import com.xiaoyv.bangumi.shared.core.mvi.UiState
import com.xiaoyv.bangumi.shared.core.types.settings.SettingIndication
import com.xiaoyv.bangumi.shared.core.types.settings.SettingNavigationAnimation
import com.xiaoyv.bangumi.shared.core.types.settings.SettingTheme
import com.xiaoyv.bangumi.shared.core.utils.serialization.SerializeList
import com.xiaoyv.bangumi.shared.data.manager.shared.currentSettings
import com.xiaoyv.bangumi.shared.libnative.System
import com.xiaoyv.bangumi.shared.ui.component.bar.BgmLargeTopAppBar
import com.xiaoyv.bangumi.shared.ui.component.dialog.alert.AlertOptionDialog
import com.xiaoyv.bangumi.shared.ui.component.dialog.alert.rememberAlertDialogState
import com.xiaoyv.bangumi.shared.ui.component.layout.state.StateLayout
import com.xiaoyv.bangumi.shared.ui.component.navigation.Screen
import com.xiaoyv.bangumi.shared.ui.component.settings.SettingItemTrailing
import com.xiaoyv.bangumi.shared.ui.component.tab.ComposeTextTab
import com.xiaoyv.bangumi.shared.ui.composition.TabTokens
import com.xiaoyv.bangumi.shared.ui.composition.TabTokens.settingIndicationItems
import com.xiaoyv.bangumi.shared.ui.composition.TabTokens.settingNavigationAnimationItems
import com.xiaoyv.bangumi.shared.ui.kts.collectBaseSideEffect
import com.xiaoyv.bangumi.shared.ui.theme.ContentMargin
import com.xiaoyv.bangumi.shared.ui.theme.ContentMarginGrid
import com.xiaoyv.bangumi.shared.ui.theme.ContentMarginHalf
import com.xiaoyv.bangumi.shared.ui.theme.PreviewColumn
import com.xiaoyv.bangumi.shared.ui.theme.bgmColors
import org.jetbrains.compose.resources.stringResource
import org.orbitmvi.orbit.compose.collectAsState
import com.xiaoyv.bangumi.shared.ui.component.scroll.rememberScrollUpScrollState as rememberScrollState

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
        containerColor = MaterialTheme.colorScheme.background,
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
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ContentMargin, vertical = ContentMargin),
        verticalArrangement = Arrangement.spacedBy(ContentMarginGrid),
    ) {
        SettingsUiGroup(title = stringResource(Res.string.settings_appearance)) {
            SettingsUiOptionRow(
                title = stringResource(Res.string.settings_theme),
                value = stringResource(SettingTheme.string(settings.ui.theme)),
                items = TabTokens.settingThemeItems,
                onClick = {
                    onActionEvent(SettingsUiEvent.Action.OnUpdate(settings.ui.copy(theme = it)))
                }
            )
            SettingsUiHairline()
            SettingsUiOptionRow(
                title = stringResource(Res.string.settings_indication),
                items = settingIndicationItems,
                value = stringResource(SettingIndication.string(settings.ui.indication)),
                onClick = {
                    onActionEvent(SettingsUiEvent.Action.OnUpdate(settings.ui.copy(indication = it)))
                }
            )
            SettingsUiHairline()
            SettingsUiSwitchRow(
                title = stringResource(Res.string.settings_top_app_bar_scroll_up),
                description = stringResource(Res.string.settings_top_app_bar_scroll_up_desc),
                value = settings.ui.topAppBarScrollUp,
                onValueChange = {
                    onActionEvent(SettingsUiEvent.Action.OnUpdate(settings.ui.copy(topAppBarScrollUp = it)))
                },
            )
        }

        SettingsUiGroup(title = stringResource(Res.string.settings_performance)) {
            SettingsUiOptionRow(
                title = stringResource(Res.string.settings_time_machine_grid_limit),
                value = settings.ui.timeMachineGridLimit.toString(),
                items = TabTokens.settingTimeMachineGridLimitItems,
                onClick = {
                    onActionEvent(SettingsUiEvent.Action.OnUpdate(settings.ui.copy(timeMachineGridLimit = it)))
                }
            )
            SettingsUiHairline()
            SettingsUiOptionRow(
                title = stringResource(Res.string.settings_navigation_animation),
                value = stringResource(SettingNavigationAnimation.string(settings.ui.navigationAnimation)),
                items = settingNavigationAnimationItems,
                onClick = {
                    onActionEvent(SettingsUiEvent.Action.OnUpdate(settings.ui.copy(navigationAnimation = it)))
                }
            )
            SettingsUiHairline()
            SettingsUiSwitchRow(
                title = stringResource(Res.string.settings_cache_state),
                description = stringResource(Res.string.settings_cache_state_desc),
                value = settings.ui.cacheState,
                onValueChange = {
                    onActionEvent(SettingsUiEvent.Action.OnUpdate(settings.ui.copy(cacheState = it)))
                },
            )
        }

        SettingsUiGroup(title = stringResource(Res.string.settings_content)) {
            SettingsUiSwitchRow(
                title = stringResource(Res.string.settings_tracking_desc),
                description = stringResource(Res.string.settings_tracking_desc_desc),
                value = settings.ui.trackingDesc,
                onValueChange = {
                    onActionEvent(SettingsUiEvent.Action.OnUpdate(settings.ui.copy(trackingDesc = it)))
                },
            )
            SettingsUiHairline()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clickable { System.launchDeeplinkSettings() }
                    .padding(horizontal = ContentMargin, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ContentMarginGrid),
            ) {
                Text(
                    modifier = Modifier.weight(1f),
                    text = stringResource(Res.string.settings_deeplink),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                SettingItemTrailing()
            }
        }
    }
}

/**
 * 遵循 DESIGN.md 的界面设置分组卡片容器。
 *
 * @param title 分组眉标文字。
 * @param content 分组内部行内容。
 */
@Composable
private fun SettingsUiGroup(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        Text(
            modifier = Modifier.padding(horizontal = 4.dp),
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = bgmColors.cardSurface,
            border = BorderStroke(0.5.dp, bgmColors.cardBorder),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                content = content,
            )
        }
    }
}

/**
 * 界面设置单选选项行。
 *
 * @param title 行标题文本。
 * @param value 当前选中值显示文本。
 * @param items 可选项目列表。
 * @param onClick 选中回调。
 */
@Composable
private fun <T : Any> SettingsUiOptionRow(
    title: String,
    value: String,
    items: SerializeList<ComposeTextTab<T>>,
    onClick: (T) -> Unit,
) {
    val dialogState = rememberAlertDialogState()

    AlertOptionDialog(
        title = title,
        state = dialogState,
        items = items,
        onClick = { tab, _ -> onClick(tab.type) }
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable { dialogState.show() }
            .padding(horizontal = ContentMargin, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ContentMarginGrid),
    ) {
        Text(
            modifier = Modifier.weight(1f),
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        SettingItemTrailing(text = value)
    }
}

/**
 * 界面设置开关行。
 *
 * @param title 行标题文本。
 * @param description 行副标题说明。
 * @param value 当前开关状态。
 * @param onValueChange 状态变更回调。
 */
@Composable
private fun SettingsUiSwitchRow(
    title: String,
    description: String? = null,
    value: Boolean,
    onValueChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable { onValueChange(!value) }
            .padding(horizontal = ContentMargin, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ContentMarginGrid),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!description.isNullOrBlank()) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(
            checked = value,
            onCheckedChange = onValueChange,
        )
    }
}

/**
 * 界面设置分组内部极细内缩分割线。
 */
@Composable
private fun SettingsUiHairline() {
    HorizontalDivider(
        modifier = Modifier.padding(start = ContentMargin),
        thickness = 0.5.dp,
        color = bgmColors.hairline,
    )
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
