package top.xihale.bangumi.mini.features.mono.detail.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import top.xihale.bangumi.mini.features.index.page.page.IndexPageRoute
import top.xihale.bangumi.mini.features.mono.detail.business.MonoDetailEvent
import top.xihale.bangumi.mini.features.mono.detail.business.MonoDetailState
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.types.list.ListIndexType
import top.xihale.bangumi.mini.shared.data.model.request.list.index.IndexRelatedBody
import top.xihale.bangumi.mini.shared.data.model.request.list.index.ListIndexParam

@Composable
fun MonoDetailIndexScreen(
    state: MonoDetailState,
    onUiEvent: (MonoDetailEvent.UI) -> Unit,
    onActionEvent: (MonoDetailEvent.Action) -> Unit,
) {
    IndexPageRoute(
        param = remember(state.type, state.id) {
            ListIndexParam(
                type = if (state.type == MonoType.CHARACTER) ListIndexType.CHARACTER_RELATED else ListIndexType.PERSON_RELATED,
                related = IndexRelatedBody(monoId = state.id)
            )
        },
        onNavScreen = { screen -> onUiEvent(MonoDetailEvent.UI.OnNavScreen(screen)) },
    )
}
