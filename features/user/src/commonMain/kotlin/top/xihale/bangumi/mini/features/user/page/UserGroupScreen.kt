package top.xihale.bangumi.mini.features.user.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import top.xihale.bangumi.mini.features.community.list.GroupListRoute
import top.xihale.bangumi.mini.features.user.business.UserEvent
import top.xihale.bangumi.mini.features.user.business.UserState
import top.xihale.bangumi.mini.shared.core.types.list.ListGroupType
import top.xihale.bangumi.mini.shared.data.model.request.list.group.ListGroupParam

/**
 * 用户主页中的小组列表 Tab 页面，复用共享小组分页列表 [GroupListRoute]。
 *
 * @param state 当前用户主页状态。
 * @param onUiEvent UI 导航事件回调。
 * @param onActionEvent 业务动作事件回调。
 */
@Composable
fun UserGroupScreen(
    state: UserState,
    onUiEvent: (UserEvent.UI) -> Unit,
    onActionEvent: (UserEvent.Action) -> Unit,
) {
    val username = state.username.ifBlank { state.user.username }
    if (username.isBlank()) return
    GroupListRoute(
        param = remember(username) {
            ListGroupParam(
                type = ListGroupType.USER,
                username = username,
            )
        },
        onNavScreen = { screen -> onUiEvent(UserEvent.UI.OnNavScreen(screen)) },
    )
}
