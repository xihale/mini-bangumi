package top.xihale.bangumi.mini.features.main.tab.profile.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import top.xihale.bangumi.mini.features.friend.FriendRoute
import top.xihale.bangumi.mini.features.main.tab.profile.business.ProfileEvent
import top.xihale.bangumi.mini.features.main.tab.profile.business.ProfileState
import top.xihale.bangumi.mini.shared.core.types.list.ListUserType
import top.xihale.bangumi.mini.shared.data.manager.shared.currentUser
import top.xihale.bangumi.mini.shared.data.model.request.list.user.ListUserParam


@Composable
fun ProfileFriendScreen(
    state: ProfileState,
    onUiEvent: (ProfileEvent.UI) -> Unit,
    onActionEvent: (ProfileEvent.Action) -> Unit,
) {
    val currentUser = currentUser()
    FriendRoute(
        param = remember(currentUser.username) {
            ListUserParam(type = ListUserType.USER_FRIEND, username = currentUser.username)
        },
        onNavScreen = { screen -> onUiEvent(ProfileEvent.UI.OnNavScreen(screen)) }
    )
}