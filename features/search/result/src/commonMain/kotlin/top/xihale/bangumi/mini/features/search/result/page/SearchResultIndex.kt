package top.xihale.bangumi.mini.features.search.result.page

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_match
import top.xihale.bangumi.mini.core_resource.resources.global_sort
import top.xihale.bangumi.mini.features.index.page.page.IndexPageRoute
import top.xihale.bangumi.mini.features.search.result.business.SearchResultEvent
import top.xihale.bangumi.mini.features.search.result.business.SearchResultState
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens.searchIndexSort
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens.searchMatchTabs
import org.jetbrains.compose.resources.stringResource

@Composable
fun SearchResultIndex(
    state: SearchResultState,
    onUiEvent: (SearchResultEvent.UI) -> Unit,
    onActionEvent: (SearchResultEvent.Action) -> Unit,
) {
    val param = state.indexParam

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = ContentMarginHalf, horizontal = ContentMargin),
            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            SearchResultDropdownPill(
                labelPrefix = stringResource(Res.string.global_sort),
                current = param.search.order,
                options = searchIndexSort,
                onOptionClick = {
                    onActionEvent(
                        SearchResultEvent.Action.OnUpdateSearchIndexParam(
                            body = param.search.copy(order = it.type),
                        )
                    )
                }
            )

            SearchResultDropdownPill(
                labelPrefix = stringResource(Res.string.global_match),
                current = param.search.exact,
                options = searchMatchTabs,
                onOptionClick = {
                    onActionEvent(
                        SearchResultEvent.Action.OnUpdateSearchIndexParam(
                            body = param.search.copy(exact = it.type),
                        )
                    )
                }
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            IndexPageRoute(
                param = state.indexParam,
                onNavScreen = {
                    onUiEvent(SearchResultEvent.UI.OnNavScreen(it))
                }
            )
        }
    }
}
