package top.xihale.bangumi.mini.features.preivew.gallery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_detail
import top.xihale.bangumi.mini.core_resource.resources.ic_action_article
import top.xihale.bangumi.mini.core_resource.resources.ic_action_translate
import top.xihale.bangumi.mini.core_resource.resources.preview_text_show_origin_cd
import top.xihale.bangumi.mini.core_resource.resources.preview_text_translate_cd
import top.xihale.bangumi.mini.features.preivew.gallery.business.PreviewTextEvent
import top.xihale.bangumi.mini.features.preivew.gallery.business.PreviewTextState
import top.xihale.bangumi.mini.features.preivew.gallery.business.PreviewTextViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.ButtonType
import top.xihale.bangumi.mini.shared.core.types.LoadingState
import top.xihale.bangumi.mini.shared.ui.component.action.LocalActionHandler
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.chip.DropMenuActionButton
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonLine
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.component.tab.rememberButtonTypeMenu
import top.xihale.bangumi.mini.shared.ui.component.text.BgmLinkedText
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenHeaderScaffold
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.orbitmvi.orbit.compose.collectAsState
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpScrollState as rememberScrollState

@Composable
fun PreviewTextRoute(
    viewModel: PreviewTextViewModel,
    onNavUp: () -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    val baseState by viewModel.collectAsState()

    viewModel.collectBaseSideEffect {

    }

    PreviewTextScreen(
        uiState = baseState,
        onActionEvent = viewModel::onEvent,
        onUiEvent = {
            when (it) {
                is PreviewTextEvent.UI.OnNavUp -> onNavUp()
                is PreviewTextEvent.UI.OnNavScreen -> onNavScreen(it.screen)
            }
        },
    )
}

@Composable
private fun PreviewTextScreen(
    uiState: UiState<PreviewTextState>,
    onUiEvent: (PreviewTextEvent.UI) -> Unit,
    onActionEvent: (PreviewTextEvent.Action) -> Unit,
) {
    ZenHeaderScaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            BgmTopAppBar(
                title = stringResource(Res.string.global_detail),
                actions = {
                    uiState.data.run {
                        IconButton(
                            enabled = loading != LoadingState.Loading,
                            onClick = { onActionEvent(PreviewTextEvent.Action.OnToggleTranslate) }
                        ) {
                            if (loading == LoadingState.Loading) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(
                                    imageVector = if (showOrigin) vectorResource(Res.drawable.ic_action_translate) else vectorResource(Res.drawable.ic_action_article),
                                    contentDescription = stringResource(
                                        if (showOrigin) {
                                            Res.string.preview_text_translate_cd
                                        } else {
                                            Res.string.preview_text_show_origin_cd
                                        }
                                    )
                                )
                            }
                        }

                        val actionHandler = LocalActionHandler.current

                        DropMenuActionButton(
                            options = rememberButtonTypeMenu {
                                add(ButtonType.Copy)
                                add(ButtonType.Share)
                            },
                            onOptionClick = {
                                val content = if (uiState.data.showOrigin) {
                                    uiState.data.originText
                                } else {
                                    uiState.data.translateText
                                }
                                when (it.type) {
                                    ButtonType.Share -> actionHandler.shareContent(content)
                                    ButtonType.Copy -> actionHandler.copyContent(content)
                                    else -> Unit
                                }
                            }
                        )
                    }
                },
                onNavigationClick = { onUiEvent(PreviewTextEvent.UI.OnNavUp) }
            )
        }
    ) {
        StateLayout(
            modifier = Modifier
                .fillMaxSize()
                .padding(it),
            onRefresh = { onActionEvent(PreviewTextEvent.Action.OnRefresh(it)) },
            uiState = uiState,
            loadingContent = { PreviewTextSkeleton() },
        ) { state ->
            PreviewTextScreenContent(state, onUiEvent, onActionEvent)
        }
    }
}


@Composable
private fun PreviewTextScreenContent(
    state: PreviewTextState,
    onUiEvent: (PreviewTextEvent.UI) -> Unit,
    onActionEvent: (PreviewTextEvent.Action) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ContentMargin)
            .padding(bottom = zenContentBottomPadding())
    ) {
        BgmLinkedText(
            modifier = Modifier.fillMaxWidth(),
            text = if (state.showOrigin) state.originText else state.translateText
        )
    }
}

/**
 * 纯文本预览页静态文章骨架屏，以多段落文字占位条匹配正文阅读布局。
 */
@Composable
private fun PreviewTextSkeleton() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(ContentMargin),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        repeat(4) {
            SkeletonLine(height = 14.dp, fraction = 1f)
            SkeletonLine(height = 14.dp, fraction = 0.96f)
            SkeletonLine(height = 14.dp, fraction = 0.88f)
            SkeletonLine(height = 14.dp, fraction = 0.62f)
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
