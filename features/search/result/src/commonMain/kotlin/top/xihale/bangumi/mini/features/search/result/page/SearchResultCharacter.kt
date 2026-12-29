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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.empty_search_subtitle
import top.xihale.bangumi.mini.core_resource.resources.global_layout
import top.xihale.bangumi.mini.core_resource.resources.global_nsfw
import top.xihale.bangumi.mini.core_resource.resources.ic_action_search
import top.xihale.bangumi.mini.core_resource.resources.zen_empty_filtered_title
import top.xihale.bangumi.mini.features.mono.page.MonoPageRoute
import top.xihale.bangumi.mini.features.search.result.business.SearchResultEvent
import top.xihale.bangumi.mini.features.search.result.business.SearchResultState
import top.xihale.bangumi.mini.shared.core.types.LayoutType
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptySpec
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens.filterNsfw
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens.layoutTabs
import org.jetbrains.compose.resources.stringResource

@Composable
fun SearchResultCharacter(
    state: SearchResultState,
    onUiEvent: (SearchResultEvent.UI) -> Unit,
    onActionEvent: (SearchResultEvent.Action) -> Unit,
) {
    val param = state.characterParam

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = ContentMarginHalf, horizontal = ContentMargin),
            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            SearchResultDropdownPill(
                labelPrefix = stringResource(Res.string.global_layout),
                current = if (param.ui.gridLayout) LayoutType.GRID else LayoutType.LIST,
                options = layoutTabs,
                onOptionClick = {
                    onActionEvent(
                        SearchResultEvent.Action.OnUpdateLayout(
                            ui = state.characterParam.ui.copy(
                                gridLayout = it.type == LayoutType.GRID
                            )
                        )
                    )
                }
            )
            SearchResultDropdownPill(
                labelPrefix = stringResource(Res.string.global_nsfw),
                current = param.search.filter.nsfw,
                options = filterNsfw,
                onOptionClick = {
                    onActionEvent(
                        SearchResultEvent.Action.OnUpdateSearchMonoParam(
                            body = param.search.copy(filter = param.search.filter.copy(nsfw = it.type)),
                            type = MonoType.CHARACTER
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
            val emptySpec = remember {
                ZenEmptySpec(
                    icon = Res.drawable.ic_action_search,
                    titleRes = Res.string.zen_empty_filtered_title,
                    subtitleRes = Res.string.empty_search_subtitle,
                    primaryAction = null,
                )
            }
            MonoPageRoute(
                param = state.characterParam,
                emptySpec = emptySpec,
                onNavScreen = {
                    onUiEvent(SearchResultEvent.UI.OnNavScreen(it))
                }
            )
        }
    }
}
