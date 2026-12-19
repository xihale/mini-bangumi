package top.xihale.bangumi.mini.features.mono.detail.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import top.xihale.bangumi.mini.features.friend.FriendRoute
import top.xihale.bangumi.mini.features.mono.detail.business.MonoDetailEvent
import top.xihale.bangumi.mini.features.mono.detail.business.MonoDetailState
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.types.list.ListUserType
import top.xihale.bangumi.mini.shared.data.model.request.list.user.ListUserParam
import top.xihale.bangumi.mini.shared.data.model.ui.PageUI

/**
 * [MonoDetailCollectionsScreen]
 *
 * @since 2025/5/18
 */
@Composable
fun MonoDetailCollectionsScreen(
    state: MonoDetailState,
    onUiEvent: (MonoDetailEvent.UI) -> Unit,
    onActionEvent: (MonoDetailEvent.Action) -> Unit,
) {
    FriendRoute(
        param = remember {
            if (state.type == MonoType.CHARACTER) {
                ListUserParam(
                    type = ListUserType.CHARACTER_COLLECT,
                    characterID = state.id,
                    ui = PageUI(pageMode = true)
                )
            } else {
                ListUserParam(
                    type = ListUserType.PERSON_COLLECT,
                    personID = state.id,
                    ui = PageUI(pageMode = true)
                )
            }
        },
        onNavScreen = { screen -> onUiEvent(MonoDetailEvent.UI.OnNavScreen(screen)) }
    )
}