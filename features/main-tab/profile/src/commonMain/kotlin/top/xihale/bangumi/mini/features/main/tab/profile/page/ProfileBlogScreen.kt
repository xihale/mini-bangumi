package top.xihale.bangumi.mini.features.main.tab.profile.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import top.xihale.bangumi.mini.features.community.list.BlogListRoute
import top.xihale.bangumi.mini.features.main.tab.profile.business.ProfileEvent
import top.xihale.bangumi.mini.features.main.tab.profile.business.ProfileState
import top.xihale.bangumi.mini.shared.core.types.list.ListBlogType
import top.xihale.bangumi.mini.shared.data.manager.shared.currentUser
import top.xihale.bangumi.mini.shared.data.model.request.list.blog.ListBlogParam

/**
 * 个人中心“我的 -> 日志” Tab 页面，复用共享日志分页列表 [BlogListRoute]。
 *
 * @param state 当前个人中心状态。
 * @param onUiEvent UI 导航事件回调。
 * @param onActionEvent 业务动作事件回调。
 */
@Composable
fun ProfileBlogScreen(
    state: ProfileState,
    onUiEvent: (ProfileEvent.UI) -> Unit,
    onActionEvent: (ProfileEvent.Action) -> Unit,
) {
    val currentUser = currentUser()
    if (currentUser.username.isBlank()) return
    BlogListRoute(
        param = remember(currentUser.username) {
            ListBlogParam(
                type = ListBlogType.USER_CREATE,
                username = currentUser.username,
            )
        },
        onNavScreen = { screen -> onUiEvent(ProfileEvent.UI.OnNavScreen(screen)) },
    )
}
