package com.xiaoyv.bangumi.features.settings.main

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.xiaoyv.bangumi.core_resource.resources.Res
import com.xiaoyv.bangumi.core_resource.resources.ic_section_account
import com.xiaoyv.bangumi.core_resource.resources.ic_section_app
import com.xiaoyv.bangumi.core_resource.resources.ic_section_appearance
import com.xiaoyv.bangumi.core_resource.resources.ic_section_author
import com.xiaoyv.bangumi.core_resource.resources.ic_section_block
import com.xiaoyv.bangumi.core_resource.resources.ic_section_cache
import com.xiaoyv.bangumi.core_resource.resources.ic_section_feedback
import com.xiaoyv.bangumi.core_resource.resources.ic_section_nav_bar
import com.xiaoyv.bangumi.core_resource.resources.ic_section_network
import com.xiaoyv.bangumi.core_resource.resources.ic_section_privacy
import com.xiaoyv.bangumi.core_resource.resources.ic_section_source
import com.xiaoyv.bangumi.core_resource.resources.settings_about
import com.xiaoyv.bangumi.core_resource.resources.settings_about_app
import com.xiaoyv.bangumi.core_resource.resources.settings_about_author
import com.xiaoyv.bangumi.core_resource.resources.settings_account
import com.xiaoyv.bangumi.core_resource.resources.settings_account_info
import com.xiaoyv.bangumi.core_resource.resources.settings_bar
import com.xiaoyv.bangumi.core_resource.resources.settings_block_user
import com.xiaoyv.bangumi.core_resource.resources.settings_clean_cache
import com.xiaoyv.bangumi.core_resource.resources.settings_common
import com.xiaoyv.bangumi.core_resource.resources.settings_feedback
import com.xiaoyv.bangumi.core_resource.resources.settings_logout
import com.xiaoyv.bangumi.core_resource.resources.settings_logout_desc
import com.xiaoyv.bangumi.core_resource.resources.settings_network
import com.xiaoyv.bangumi.core_resource.resources.settings_privacy
import com.xiaoyv.bangumi.core_resource.resources.settings_relate
import com.xiaoyv.bangumi.core_resource.resources.settings_source
import com.xiaoyv.bangumi.core_resource.resources.settings_title
import com.xiaoyv.bangumi.core_resource.resources.settings_ui
import com.xiaoyv.bangumi.features.settings.main.business.SettingsMainEvent
import com.xiaoyv.bangumi.features.settings.main.business.SettingsMainState
import com.xiaoyv.bangumi.features.settings.main.business.SettingsMainViewModel
import com.xiaoyv.bangumi.features.settings.main.component.BangumiStatusTopBarAction
import com.xiaoyv.bangumi.shared.core.mvi.UiState
import com.xiaoyv.bangumi.shared.data.manager.shared.LocalSharedState
import com.xiaoyv.bangumi.shared.ui.component.action.LocalActionHandler
import com.xiaoyv.bangumi.shared.ui.component.bar.BgmLargeTopAppBar
import com.xiaoyv.bangumi.shared.ui.component.dialog.alert.BgmAlertDialog
import com.xiaoyv.bangumi.shared.ui.component.dialog.alert.rememberAlertDialogState
import com.xiaoyv.bangumi.shared.ui.component.layout.state.StateLayout
import com.xiaoyv.bangumi.shared.ui.component.navigation.Screen
import com.xiaoyv.bangumi.shared.ui.component.settings.SettingItemTrailing
import com.xiaoyv.bangumi.shared.ui.kts.collectBaseSideEffect
import com.xiaoyv.bangumi.shared.ui.theme.ContentMargin
import com.xiaoyv.bangumi.shared.ui.theme.ContentMarginGrid
import com.xiaoyv.bangumi.shared.ui.theme.ContentMarginHalf
import com.xiaoyv.bangumi.shared.ui.theme.bgmColors
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.orbitmvi.orbit.compose.collectAsState
import com.xiaoyv.bangumi.shared.ui.component.scroll.rememberScrollUpScrollState as rememberScrollState

@Composable
fun SettingsMainRoute(
    viewModel: SettingsMainViewModel,
    onNavUp: () -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    val baseState by viewModel.collectAsState()

    viewModel.collectBaseSideEffect {

    }

    SettingsMainScreen(
        uiState = baseState,
        onActionEvent = viewModel::onEvent,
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
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
        snapAnimationSpec = spring(stiffness = Spring.StiffnessHigh)
    )

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.background,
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
            SettingsMainScreenContent(state, onUiEvent, onActionEvent)
        }
    }
}

@Composable
private fun SettingsMainScreenContent(
    state: SettingsMainState,
    onUiEvent: (SettingsMainEvent.UI) -> Unit,
    onActionEvent: (SettingsMainEvent.Action) -> Unit,
) {
    val actionHandler = LocalActionHandler.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ContentMargin, vertical = ContentMargin),
        verticalArrangement = Arrangement.spacedBy(ContentMarginGrid),
    ) {
        SettingsMainGroup(title = stringResource(Res.string.settings_account)) {
            SettingsMainRow(
                title = stringResource(Res.string.settings_account_info),
                leadingIcon = Res.drawable.ic_section_account,
                onClick = { onUiEvent(SettingsMainEvent.UI.OnNavScreen(Screen.SettingsAccount)) }
            )
            SettingsMainHairline()
            SettingsMainRow(
                title = stringResource(Res.string.settings_privacy),
                leadingIcon = Res.drawable.ic_section_privacy,
                onClick = { onUiEvent(SettingsMainEvent.UI.OnNavScreen(Screen.SettingsPrivacy)) }
            )
            SettingsMainHairline()
            SettingsMainRow(
                title = stringResource(Res.string.settings_block_user),
                leadingIcon = Res.drawable.ic_section_block,
                onClick = { onUiEvent(SettingsMainEvent.UI.OnNavScreen(Screen.SettingsBlock)) }
            )
        }

        SettingsMainGroup(title = stringResource(Res.string.settings_common)) {
            SettingsMainRow(
                title = stringResource(Res.string.settings_ui),
                leadingIcon = Res.drawable.ic_section_appearance,
                onClick = { onUiEvent(SettingsMainEvent.UI.OnNavScreen(Screen.SettingsUi)) }
            )
            SettingsMainHairline()
            SettingsMainRow(
                title = stringResource(Res.string.settings_bar),
                leadingIcon = Res.drawable.ic_section_nav_bar,
                onClick = { onUiEvent(SettingsMainEvent.UI.OnNavScreen(Screen.SettingsBar)) }
            )
            SettingsMainHairline()
            SettingsMainRow(
                title = stringResource(Res.string.settings_network),
                leadingIcon = Res.drawable.ic_section_network,
                onClick = { onUiEvent(SettingsMainEvent.UI.OnNavScreen(Screen.SettingsNetwork)) }
            )
            SettingsMainHairline()
            SettingsMainRow(
                title = stringResource(Res.string.settings_clean_cache),
                leadingIcon = Res.drawable.ic_section_cache,
                showTrailing = false,
                onClick = { onActionEvent(SettingsMainEvent.Action.OnCleanCache) }
            )
        }

        SettingsMainGroup(title = stringResource(Res.string.settings_relate)) {
            SettingsMainRow(
                title = stringResource(Res.string.settings_feedback),
                leadingIcon = Res.drawable.ic_section_feedback,
                showTrailing = false,
                onClick = { actionHandler.openInBrowser("https://github.com/xihale/mini-bangumi/issues") }
            )
            SettingsMainHairline()
            SettingsMainRow(
                title = stringResource(Res.string.settings_source),
                leadingIcon = Res.drawable.ic_section_source,
                showTrailing = false,
                onClick = { actionHandler.openInBrowser("https://github.com/xihale/mini-bangumi") }
            )
        }

        SettingsMainGroup(title = stringResource(Res.string.settings_about)) {
            SettingsMainRow(
                title = stringResource(Res.string.settings_about_author),
                leadingIcon = Res.drawable.ic_section_author,
                showTrailing = false,
                onClick = { actionHandler.openInBrowser("https://github.com/xiaoyvyv") }
            )
            SettingsMainHairline()
            SettingsMainRow(
                title = stringResource(Res.string.settings_about_app),
                leadingIcon = Res.drawable.ic_section_app,
                showTrailing = false,
                onClick = { actionHandler.openInBrowser("https://github.com/xihale/mini-bangumi") }
            )
        }

        if (LocalSharedState.current.isLogin) {
            val confirmLogoutDialog = rememberAlertDialogState()
            BgmAlertDialog(
                state = confirmLogoutDialog,
                title = stringResource(Res.string.settings_logout),
                text = stringResource(Res.string.settings_logout_desc),
                onConfirm = {
                    onActionEvent(SettingsMainEvent.Action.OnLogout)
                }
            )

            Spacer(Modifier.height(ContentMarginHalf))
            SettingsMainGroup {
                Text(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clickable { confirmLogoutDialog.show() }
                        .padding(horizontal = ContentMargin, vertical = 14.dp),
                    text = stringResource(Res.string.settings_logout),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                )
            }
            Spacer(Modifier.height(ContentMargin))
        }
    }
}

/**
 * 遵循 DESIGN.md 的设置分组卡片容器。
 *
 * @param title 分组眉标文字，为空时不显示标题。
 * @param content 分组内部行内容。
 */
@Composable
private fun SettingsMainGroup(
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        if (!title.isNullOrBlank()) {
            Text(
                modifier = Modifier.padding(horizontal = 4.dp),
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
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
 * 设置分组卡片内的单行导航/操作项。
 *
 * @param title 行标题文本。
 * @param leadingIcon 左侧图标资源。
 * @param showTrailing 是否显示右侧箭头。
 * @param onClick 点击回调。
 */
@Composable
private fun SettingsMainRow(
    title: String,
    leadingIcon: DrawableResource,
    showTrailing: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = ContentMargin, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ContentMarginGrid),
    ) {
        SettingsMenuIcon(leadingIcon)
        Text(
            modifier = Modifier.weight(1f),
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (showTrailing) {
            SettingItemTrailing()
        }
    }
}

/**
 * 设置分组内部极细内缩分割线。
 */
@Composable
private fun SettingsMainHairline() {
    HorizontalDivider(
        modifier = Modifier.padding(start = ContentMargin + 24.dp + ContentMarginGrid),
        thickness = 0.5.dp,
        color = bgmColors.hairline,
    )
}

@Composable
private fun SettingsMenuIcon(icon: DrawableResource) {
    Icon(
        painter = painterResource(icon),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
