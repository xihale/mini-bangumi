package com.xiaoyv.bangumi.features.settings.bar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp
import com.xiaoyv.bangumi.core_resource.resources.Res
import com.xiaoyv.bangumi.core_resource.resources.ic_action_undo
import com.xiaoyv.bangumi.core_resource.resources.settings_bar
import com.xiaoyv.bangumi.core_resource.resources.settings_bar_editor_reset
import com.xiaoyv.bangumi.features.settings.bar.business.SettingsBarEvent
import com.xiaoyv.bangumi.features.settings.bar.business.SettingsBarState
import com.xiaoyv.bangumi.features.settings.bar.business.SettingsBarViewModel
import com.xiaoyv.bangumi.features.settings.bar.editor.CanvasDragOverlay
import com.xiaoyv.bangumi.features.settings.bar.editor.LayoutCanvasController
import com.xiaoyv.bangumi.features.settings.bar.editor.UnifiedLayoutCanvas
import com.xiaoyv.bangumi.features.settings.bar.editor.rememberLayoutCanvasController
import com.xiaoyv.bangumi.shared.core.mvi.UiState
import com.xiaoyv.bangumi.shared.data.manager.shared.currentSettings
import com.xiaoyv.bangumi.shared.data.model.response.bgm.ComposeSetting
import com.xiaoyv.bangumi.shared.ui.component.bar.BgmTopAppBar
import com.xiaoyv.bangumi.shared.ui.component.layout.state.StateLayout
import com.xiaoyv.bangumi.shared.ui.component.navigation.Screen
import com.xiaoyv.bangumi.shared.ui.kts.collectBaseSideEffect
import com.xiaoyv.bangumi.shared.ui.theme.ContentMargin
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.orbitmvi.orbit.compose.collectAsState
import com.xiaoyv.bangumi.shared.ui.component.scroll.rememberScrollUpScrollState as rememberScrollState

@Composable
fun SettingsBarRoute(
    viewModel: SettingsBarViewModel,
    onNavUp: () -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    val baseState by viewModel.collectAsState()

    viewModel.collectBaseSideEffect {

    }

    SettingsBarScreen(
        uiState = baseState,
        onActionEvent = viewModel::onEvent,
        onUiEvent = {
            when (it) {
                is SettingsBarEvent.UI.OnNavUp -> onNavUp()
                is SettingsBarEvent.UI.OnNavScreen -> onNavScreen(it.screen)
            }
        },
    )
}

@Composable
private fun SettingsBarScreen(
    uiState: UiState<SettingsBarState>,
    onUiEvent: (SettingsBarEvent.UI) -> Unit,
    onActionEvent: (SettingsBarEvent.Action) -> Unit,
) {
    val controller = rememberLayoutCanvasController()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                controller.containerRootOffset = coords.positionInRoot()
            }
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                BgmTopAppBar(
                    title = stringResource(Res.string.settings_bar),
                    onNavigationClick = { onUiEvent(SettingsBarEvent.UI.OnNavUp) },
                    actions = {
                        IconButton(
                            onClick = {
                                onActionEvent(
                                    SettingsBarEvent.Action.OnUpdate(ComposeSetting.HomeTabConfig.Default)
                                )
                            }
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_action_undo),
                                contentDescription = stringResource(Res.string.settings_bar_editor_reset),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    },
                )
            }
        ) { paddingValues ->
            StateLayout(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(
                        state = rememberScrollState(),
                        enabled = !controller.isDragging,
                    )
                    .padding(paddingValues),
                uiState = uiState,
            ) {
                SettingsBarScreenContent(
                    controller = controller,
                    onActionEvent = onActionEvent,
                )
            }
        }

        // 顶层跨区域拖拽浮层，避免被画布或滚动容器裁剪
        CanvasDragOverlay(controller = controller)
    }
}

@Composable
private fun SettingsBarScreenContent(
    controller: LayoutCanvasController,
    onActionEvent: (SettingsBarEvent.Action) -> Unit,
) {
    val settings = currentSettings()

    UnifiedLayoutCanvas(
        modifier = Modifier.padding(vertical = ContentMargin),
        config = settings.homeTab,
        controller = controller,
        onUpdate = { updated ->
            onActionEvent(SettingsBarEvent.Action.OnUpdate(updated))
        },
    )
}
