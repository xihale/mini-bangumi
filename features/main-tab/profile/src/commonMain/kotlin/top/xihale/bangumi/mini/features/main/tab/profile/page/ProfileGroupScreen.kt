package top.xihale.bangumi.mini.features.main.tab.profile.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import top.xihale.bangumi.mini.features.community.list.GroupListRoute
import top.xihale.bangumi.mini.features.main.tab.profile.business.ProfileEvent
import top.xihale.bangumi.mini.features.main.tab.profile.business.ProfileState
import top.xihale.bangumi.mini.shared.core.types.list.ListGroupType
import top.xihale.bangumi.mini.shared.data.manager.shared.currentUser
import top.xihale.bangumi.mini.shared.data.model.request.list.group.ListGroupParam

/**
 * 个人中心“我的 -> 小组” Tab 页面，复用共享小组分页列表 [GroupListRoute]。
 *
 * @param state 当前个人中心状态。
 * @param onUiEvent UI 导航事件回调。
 * @param onActionEvent 业务动作事件回调。
 */
@Composable
fun ProfileGroupScreen(
    state: ProfileState,
    onUiEvent: (ProfileEvent.UI) -> Unit,
    onActionEvent: (ProfileEvent.Action) -> Unit,
) {
    val currentUser = currentUser()
    if (currentUser.username.isBlank()) return
    GroupListRoute(
        param = remember(currentUser.username) {
            ListGroupParam(
                type = ListGroupType.USER,
                username = currentUser.username,
            )
        },
        onNavScreen = { screen -> onUiEvent(ProfileEvent.UI.OnNavScreen(screen)) },
    )
}
