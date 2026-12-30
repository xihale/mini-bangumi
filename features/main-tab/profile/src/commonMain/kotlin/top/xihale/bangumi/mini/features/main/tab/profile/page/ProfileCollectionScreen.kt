package top.xihale.bangumi.mini.features.main.tab.profile.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import top.xihale.bangumi.mini.features.main.tab.profile.business.ProfileEvent
import top.xihale.bangumi.mini.features.main.tab.profile.business.ProfileState
import top.xihale.bangumi.mini.features.user.collection.ZenCollectionAction
import top.xihale.bangumi.mini.features.user.collection.ZenCollectionContent
import top.xihale.bangumi.mini.shared.data.manager.shared.currentUser
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

/**
 * 个人中心“我的 -> 收藏” Tab 页面，复用共享 [ZenCollectionContent] 容器。
 *
 * @param state 当前个人中心状态。
 * @param onUiEvent UI 导航事件回调。
 * @param onActionEvent 业务动作事件回调。
 */
@Composable
fun ProfileCollectionScreen(
    state: ProfileState,
    onUiEvent: (ProfileEvent.UI) -> Unit,
    onActionEvent: (ProfileEvent.Action) -> Unit,
) {
    val currentUser = currentUser()
    val onCollectionAction = remember(onActionEvent) {
        { action: ZenCollectionAction ->
            onActionEvent(ProfileEvent.Action.OnCollectionAction(action))
        }
    }
    val onNavScreen = remember(onUiEvent) {
        { screen: Screen ->
            onUiEvent(ProfileEvent.UI.OnNavScreen(screen))
        }
    }

    ZenCollectionContent(
        state = state.collection,
        username = currentUser.username,
        onAction = onCollectionAction,
        onNavScreen = onNavScreen,
        isMyCollection = true,
    )
}
