package top.xihale.bangumi.mini.features.main.tab.profile.page

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import top.xihale.bangumi.mini.features.main.tab.profile.business.ProfileEvent
import top.xihale.bangumi.mini.features.main.tab.profile.business.ProfileState
import top.xihale.bangumi.mini.features.mono.page.MonoPageRoute
import top.xihale.bangumi.mini.shared.data.manager.shared.currentUser
import top.xihale.bangumi.mini.shared.ui.component.pager.BgmChipHorizontalPager


/**
 * 个人中心“我的 -> 人物” Tab 页面，使用统一的 [BgmChipHorizontalPager] 胶囊标签切换虚拟角色与现实人物。
 *
 * @param state 当前个人中心状态。
 * @param onUiEvent UI 导航事件回调。
 * @param onActionEvent 业务动作事件回调。
 */
@Composable
fun ProfileMonoScreen(
    state: ProfileState,
    onUiEvent: (ProfileEvent.UI) -> Unit,
    onActionEvent: (ProfileEvent.Action) -> Unit,
) {
    val currentUser = currentUser()

    BgmChipHorizontalPager(
        modifier = Modifier.fillMaxSize(),
        tabs = state.monoTypeFilters
    ) {
        MonoPageRoute(
            param = state.rememberListMonoParam(state.monoTypeFilters[it].type, currentUser.username),
            onNavScreen = { screen -> onUiEvent(ProfileEvent.UI.OnNavScreen(screen)) },
        )
    }
}