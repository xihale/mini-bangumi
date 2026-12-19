package top.xihale.bangumi.mini.features.user.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import top.xihale.bangumi.mini.features.friend.FriendRoute
import top.xihale.bangumi.mini.features.user.business.UserEvent
import top.xihale.bangumi.mini.features.user.business.UserState
import top.xihale.bangumi.mini.shared.core.types.list.ListUserType
import top.xihale.bangumi.mini.shared.data.model.request.list.user.ListUserParam

@Composable
fun UserFriendScreen(
    state: UserState,
    onUiEvent: (UserEvent.UI) -> Unit,
    onActionEvent: (UserEvent.Action) -> Unit,
) {
    FriendRoute(
        param = remember {
            ListUserParam(
                type = ListUserType.USER_FRIEND,
                username = state.username
            )
        },
        onNavScreen = {
            onUiEvent(UserEvent.UI.OnNavScreen(it))
        }
    )
}

