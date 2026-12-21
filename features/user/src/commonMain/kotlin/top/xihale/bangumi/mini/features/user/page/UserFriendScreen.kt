package top.xihale.bangumi.mini.features.user.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import top.xihale.bangumi.mini.features.friend.FriendRoute
import top.xihale.bangumi.mini.features.user.business.UserEvent
import top.xihale.bangumi.mini.features.user.business.UserState
import top.xihale.bangumi.mini.shared.core.types.list.ListUserType
import top.xihale.bangumi.mini.shared.data.model.request.list.user.ListUserParam

/**
 * 用户主页中的好友列表 Tab 页面，复用好友列表路由 [FriendRoute]。
 *
 * @param state 当前用户主页状态。
 * @param onUiEvent UI 导航事件回调。
 * @param onActionEvent 业务动作事件回调。
 */
@Composable
fun UserFriendScreen(
    state: UserState,
    onUiEvent: (UserEvent.UI) -> Unit,
    onActionEvent: (UserEvent.Action) -> Unit,
) {
    FriendRoute(
        param = remember(state.username) {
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

