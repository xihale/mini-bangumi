package top.xihale.bangumi.mini.features.main.tab.home.page

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import top.xihale.bangumi.mini.features.index.page.page.IndexPageRoute
import top.xihale.bangumi.mini.features.main.tab.home.business.HomeEvent
import top.xihale.bangumi.mini.features.main.tab.home.business.HomeState
import top.xihale.bangumi.mini.shared.ui.component.pager.BgmChipHorizontalPager
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens.mainHomeIndexFilters

@Composable
fun HomeIndexScreen(
    state: HomeState,
    onUiEvent: (HomeEvent.UI) -> Unit,
    onActionEvent: (HomeEvent.Action) -> Unit,
) {
    BgmChipHorizontalPager(
        modifier = Modifier.fillMaxSize(),
        tabs = mainHomeIndexFilters,
    ) {
        IndexPageRoute(
            param = state.rememberListIndexParam(mainHomeIndexFilters[it].type),
            onNavScreen = { screen -> onUiEvent(HomeEvent.UI.OnNavScreen(screen)) }
        )
    }
}

