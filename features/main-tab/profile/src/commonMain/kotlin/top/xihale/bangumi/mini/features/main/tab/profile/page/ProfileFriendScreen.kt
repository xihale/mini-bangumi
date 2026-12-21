package top.xihale.bangumi.mini.features.main.tab.profile.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import top.xihale.bangumi.mini.features.friend.FriendRoute
import top.xihale.bangumi.mini.features.main.tab.profile.business.ProfileEvent
import top.xihale.bangumi.mini.features.main.tab.profile.business.ProfileState
import top.xihale.bangumi.mini.shared.core.types.list.ListUserType
import top.xihale.bangumi.mini.shared.data.manager.shared.currentUser
import top.xihale.bangumi.mini.shared.data.model.request.list.user.ListUserParam


/**
 * 个人中心“我的 -> 好友” Tab 页面，复用好友列表路由 [FriendRoute]。
 *
 * @param state 当前个人中心状态。
 * @param onUiEvent UI 导航事件回调。
 * @param onActionEvent 业务动作事件回调。
 */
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