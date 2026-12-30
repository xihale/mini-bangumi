package top.xihale.bangumi.mini.features.main.tab.profile.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import kotlinx.coroutines.flow.StateFlow
import top.xihale.bangumi.mini.features.main.tab.profile.business.ProfileEvent
import top.xihale.bangumi.mini.features.user.collection.ComposeZenCollectionState
import top.xihale.bangumi.mini.features.user.collection.ZenCollectionAction
import top.xihale.bangumi.mini.features.user.collection.ZenCollectionContent
import top.xihale.bangumi.mini.shared.data.manager.shared.currentUser
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

/**
 * 个人中心“我的 -> 收藏” Tab 页面，复用共享 [ZenCollectionContent] 容器。
 *
 * @param collectionStateFlow 个人收藏 Tab 独立状态流，仅在本组件内订阅以隔离高频重组。
 * @param onUiEvent UI 导航事件回调。
 * @param onActionEvent 业务动作事件回调。
 */
@Composable
fun ProfileCollectionScreen(
    collectionStateFlow: StateFlow<ComposeZenCollectionState>,
    onUiEvent: (ProfileEvent.UI) -> Unit,
    onActionEvent: (ProfileEvent.Action) -> Unit,
) {
    val collectionState by collectionStateFlow.collectAsState()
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
        state = collectionState,
        username = currentUser.username,
        onAction = onCollectionAction,
        onNavScreen = onNavScreen,
        isMyCollection = true,
    )
}
