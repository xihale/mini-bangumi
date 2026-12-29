package top.xihale.bangumi.mini.features.index.page.page

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.empty_index_subtitle
import top.xihale.bangumi.mini.core_resource.resources.empty_index_title
import top.xihale.bangumi.mini.core_resource.resources.ic_action_checklist
import top.xihale.bangumi.mini.shared.data.model.request.list.index.ListIndexParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.index.ComposeIndex
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonBox
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonLine
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLazyVerticalGrid
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptyAction
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptySpec
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionKeys
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionOrigins
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedContainerBounds
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.kts.HideInPreview
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.view.index.IndexPageItem

const val CONTENT_TYPE_INDEX_ITEM = "CONTENT_TYPE_INDEX_ITEM"

/**
 * 目录分页列表路由入口。
 *
 * @param param 目录分页请求参数。
 * @param onNavScreen 路由跳转回调。
 */
@Composable
fun IndexPageRoute(
    param: ListIndexParam,
    onNavScreen: (Screen) -> Unit,
) = HideInPreview {
    val viewModel: IndexPageViewModel = koinIndexPageViewModel(param)
    val pagingItems = viewModel.index.collectAsLazyPagingItems()

    IndexPageScreenContent(pagingItems, onNavScreen)
}

/**
 * 目录分页自适应网格内容区。
 *
 * @param pagingItems 目录分页数据流。
 * @param onNavScreen 路由跳转回调。
 */
@Composable
private fun IndexPageScreenContent(
    pagingItems: LazyPagingItems<ComposeIndex>,
    onNavScreen: (Screen) -> Unit,
) {
    StateLazyVerticalGrid(
        pagingItems = pagingItems,
        columns = GridCells.Adaptive(250.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = ContentMargin,
            end = ContentMargin,
            top = ContentMarginHalf,
            bottom = zenContentBottomPadding(),
        ),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        key = { item, _ -> item.id },
        contentType = { CONTENT_TYPE_INDEX_ITEM },
        emptySpec = ZenEmptySpec(
            icon = Res.drawable.ic_action_checklist,
            titleRes = Res.string.empty_index_title,
            subtitleRes = Res.string.empty_index_subtitle,
            primaryAction = ZenEmptyAction.refresh(),
        ),
        loadLayout = { IndexPageSkeletonGrid() },
    ) { item, _ ->
        IndexPageItem(
            modifier = Modifier
                .fillMaxWidth()
                .sharedContainerBounds(
                    key = SharedTransitionKeys.indexCard(item.id.toString()),
                    shape = MaterialTheme.shapes.medium,
                    enabled = item.id > 0L,
                ),
            item = item,
            onClick = {
                SharedTransitionOrigins.selectIndex(item.id.toString())
                onNavScreen(Screen.IndexDetail(item.id))
            }
        )
    }
}

/**
 * 目录分页列表静态骨架卡片列表，匹配 [IndexPageItem] 的标题、简介与底部信息结构。
 */
@Composable
private fun IndexPageSkeletonGrid() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        repeat(6) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ContentMarginHalf, vertical = ContentMarginHalf),
                verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            ) {
                SkeletonBox(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ContentMargin),
                ) {
                    SkeletonLine(modifier = Modifier.weight(1f), height = 16.dp, fraction = 0.72f)
                    SkeletonLine(modifier = Modifier.weight(0.3f), height = 12.dp, fraction = 1f)
                }
                SkeletonLine(height = 12.dp, fraction = 0.88f)
            }
        }
    }
}
