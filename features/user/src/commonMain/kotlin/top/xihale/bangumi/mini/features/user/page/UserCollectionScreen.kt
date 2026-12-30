package top.xihale.bangumi.mini.features.user.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import kotlinx.coroutines.flow.StateFlow
import top.xihale.bangumi.mini.features.user.business.UserEvent
import top.xihale.bangumi.mini.features.user.business.UserState
import top.xihale.bangumi.mini.features.user.collection.ComposeZenCollectionState
import top.xihale.bangumi.mini.features.user.collection.ZenCollectionContent
import top.xihale.bangumi.mini.shared.data.manager.shared.currentUser
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser

/**
 * 他人用户主页中的收藏 Tab 页面，复用共享 [ZenCollectionContent] 容器。
 *
 * @param state 当前用户主页状态。
 * @param collectionStateFlow 收藏 Tab 独立状态流，仅在本组件内订阅以隔离高频重组。
 * @param onUiEvent UI 导航事件回调。
 * @param onActionEvent 业务动作事件回调。
 */
@Composable
fun UserCollectionScreen(
    state: UserState,
    collectionStateFlow: StateFlow<ComposeZenCollectionState>,
    onUiEvent: (UserEvent.UI) -> Unit,
    onActionEvent: (UserEvent.Action) -> Unit,
) {
    val collectionState by collectionStateFlow.collectAsState()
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
        state = collectionState,
        username = state.username,
        onAction = onCollectionAction,
        onNavScreen = onNavScreen,
        isMyCollection = isMyCollection,
    )
}
