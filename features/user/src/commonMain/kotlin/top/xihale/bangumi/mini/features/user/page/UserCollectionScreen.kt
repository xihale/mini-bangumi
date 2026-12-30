package top.xihale.bangumi.mini.features.user.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import top.xihale.bangumi.mini.features.user.business.UserEvent
import top.xihale.bangumi.mini.features.user.business.UserState
import top.xihale.bangumi.mini.features.user.collection.ZenCollectionContent
import top.xihale.bangumi.mini.shared.data.manager.shared.currentUser
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser

/**
 * 他人用户主页中的收藏 Tab 页面，复用共享 [ZenCollectionContent] 容器。
 *
 * @param state 当前用户主页状态。
 * @param onUiEvent UI 导航事件回调。
 * @param onActionEvent 业务动作事件回调。
 */
@Composable
fun UserCollectionScreen(
    state: UserState,
    onUiEvent: (UserEvent.UI) -> Unit,
    onActionEvent: (UserEvent.Action) -> Unit,
) {
    val me = currentUser()
    val isMyCollection = me != ComposeUser.Empty && (
        (state.username.isNotBlank() && me.username == state.username) ||
            (state.user.id > 0L && me.id == state.user.id)
        )
    val onCollectionAction = remember(onActionEvent) {
        { action: top.xihale.bangumi.mini.features.user.collection.ZenCollectionAction ->
            onActionEvent(UserEvent.Action.OnCollectionAction(action))
        }
    }
    val onNavScreen = remember(onUiEvent) {
        { screen: top.xihale.bangumi.mini.shared.ui.component.navigation.Screen ->
            onUiEvent(UserEvent.UI.OnNavScreen(screen))
        }
    }

    ZenCollectionContent(
        state = state.collection,
        username = state.username,
        onAction = onCollectionAction,
        onNavScreen = onNavScreen,
        isMyCollection = isMyCollection,
    )
}
