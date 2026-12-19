package top.xihale.bangumi.mini.features.main.tab.profile.page

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import top.xihale.bangumi.mini.features.index.page.page.IndexPageRoute
import top.xihale.bangumi.mini.features.main.tab.profile.business.ProfileEvent
import top.xihale.bangumi.mini.features.main.tab.profile.business.ProfileState
import top.xihale.bangumi.mini.shared.data.manager.shared.currentUser
import top.xihale.bangumi.mini.shared.ui.component.pager.BgmChipHorizontalPager


@Composable
fun ProfileIndexScreen(
    state: ProfileState,
    onUiEvent: (ProfileEvent.UI) -> Unit,
    onActionEvent: (ProfileEvent.Action) -> Unit,
) {
    val currentUser = currentUser()
    BgmChipHorizontalPager(
        modifier = Modifier.fillMaxSize(),
        tabs = state.indexFilters,
    ) {
        IndexPageRoute(
            param = state.rememberListIndexParam(state.indexFilters[it].type, currentUser.username),
            onNavScreen = { screen -> onUiEvent(ProfileEvent.UI.OnNavScreen(screen)) }
        )
    }
}
