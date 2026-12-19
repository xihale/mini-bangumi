package top.xihale.bangumi.mini.features.search.result.page

import androidx.compose.runtime.Composable
import top.xihale.bangumi.mini.features.mono.page.MonoPageRoute
import top.xihale.bangumi.mini.features.search.result.business.SearchResultEvent
import top.xihale.bangumi.mini.features.search.result.business.SearchResultState

@Composable
fun SearchResultPerson(
    state: SearchResultState,
    onUiEvent: (SearchResultEvent.UI) -> Unit,
    onActionEvent: (SearchResultEvent.Action) -> Unit,
) {
    MonoPageRoute(
        param = state.personParam,
        onNavScreen = {
            onUiEvent(SearchResultEvent.UI.OnNavScreen(it))
        }
    )
}
