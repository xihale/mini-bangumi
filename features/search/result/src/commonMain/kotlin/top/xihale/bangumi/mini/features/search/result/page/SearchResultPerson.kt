package top.xihale.bangumi.mini.features.search.result.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.empty_search_subtitle
import top.xihale.bangumi.mini.core_resource.resources.ic_action_search
import top.xihale.bangumi.mini.core_resource.resources.zen_empty_filtered_title
import top.xihale.bangumi.mini.features.mono.page.MonoPageRoute
import top.xihale.bangumi.mini.features.search.result.business.SearchResultEvent
import top.xihale.bangumi.mini.features.search.result.business.SearchResultState
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptySpec

@Composable
fun SearchResultPerson(
    state: SearchResultState,
    onUiEvent: (SearchResultEvent.UI) -> Unit,
    onActionEvent: (SearchResultEvent.Action) -> Unit,
) {
    val emptySpec = remember {
        ZenEmptySpec(
            icon = Res.drawable.ic_action_search,
            titleRes = Res.string.zen_empty_filtered_title,
            subtitleRes = Res.string.empty_search_subtitle,
            primaryAction = null,
        )
    }
    MonoPageRoute(
        param = state.personParam,
        emptySpec = emptySpec,
        onNavScreen = {
            onUiEvent(SearchResultEvent.UI.OnNavScreen(it))
        }
    )
}
