package top.xihale.bangumi.mini.features.main.tab.home.page.mono

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.features.main.tab.home.business.HomeEvent
import top.xihale.bangumi.mini.shared.core.types.MonoOrderByType
import top.xihale.bangumi.mini.shared.core.utils.ignoreLazyGridContentPadding
import top.xihale.bangumi.mini.shared.data.constant.WebConstant
import top.xihale.bangumi.mini.shared.data.model.request.list.mono.MonoBrowserBody
import top.xihale.bangumi.mini.shared.data.model.response.base.ComposeSection
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMonoDisplay
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonBox
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonLine
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonSectionHeader
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionKeys
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionOrigins
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedContainerBounds
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedCoverElement
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyGridState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.kts.HideInPreview
import top.xihale.bangumi.mini.shared.ui.kts.isExtraSmallScreen
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginGrid
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import top.xihale.bangumi.mini.shared.ui.view.mono.MonoCardItem
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenEditorialCard
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSectionHeader
import org.koin.compose.viewmodel.koinViewModel
import org.orbitmvi.orbit.compose.collectAsState

private const val CONTENT_TYPE_MONO_HEADER = "CONTENT_TYPE_MONO_HEADER"
private const val CONTENT_TYPE_MONO_ITEM = "CONTENT_TYPE_MONO_ITEM"

@Composable
fun HomeMonoScreen(
    onUiEvent: (HomeEvent.UI) -> Unit,
    onActionEvent: (HomeEvent.Action) -> Unit,
) = HideInPreview {
    val viewModel = koinViewModel<HomeMonoViewModel>()
    val baseState by viewModel.collectAsState()

    StateLayout(
        modifier = Modifier.fillMaxSize(),
        uiState = baseState,
        enablePullRefresh = true,
        onRefresh = { viewModel.refresh(it) },
        loadingContent = { HomeMonoSkeleton() },
    ) {
        HomeMonoScreenContent(
            state = it,
            onUiEvent = onUiEvent,
            onActionEvent = onActionEvent
        )
    }
}

@Composable
private fun HomeMonoScreenContent(
    state: HomeMonoState,
    onUiEvent: (HomeEvent.UI) -> Unit,
    onActionEvent: (HomeEvent.Action) -> Unit,
) {
    val gridCells = if (isExtraSmallScreen) GridCells.Fixed(3) else GridCells.Adaptive(120.dp)

    LazyVerticalGrid(
        modifier = Modifier.fillMaxSize(),
        state = rememberScrollUpLazyGridState(),
        columns = gridCells,
        contentPadding = PaddingValues(
            start = ContentMarginGrid,
            end = ContentMarginGrid,
            top = ContentMarginHalf,
            bottom = zenContentBottomPadding(),
        ),
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        itemsIndexed(
            items = state.sections,
            key = { _, it -> it.key + ":" + it.item.key },
            span = { _, it -> if (it.isHeader) GridItemSpan(maxLineSpan) else GridItemSpan(1) },
            contentType = { _, it ->
                if (it.isHeader) CONTENT_TYPE_MONO_HEADER else CONTENT_TYPE_MONO_ITEM
            }
        ) { index, it ->
            val originTag = "home_mono_$index"
            HomeMonoScreenSection(
                item = it,
                originTag = originTag,
                onUiEvent = onUiEvent,
                onActionEvent = onActionEvent
            )
        }
    }
}

@Composable
private fun HomeMonoScreenSection(
    item: ComposeSection<ComposeMonoDisplay>,
    originTag: String,
    onUiEvent: (HomeEvent.UI) -> Unit,
    onActionEvent: (HomeEvent.Action) -> Unit,
) {
    if (item.isHeader) {
        ZenSectionHeader(
            modifier = Modifier
                .ignoreLazyGridContentPadding(ContentMarginGrid)
                .padding(top = ContentMargin, bottom = ContentMarginHalf),
            title = item.header.title,
            actionText = item.header.more.ifBlank { null },
            onActionClick = remember(item.header.id, onUiEvent) {
                {
                    // 解析板块跳转链接，跳转人物浏览页面，默认按照收藏排序
                    val jumpUrl = WebConstant.URL_BASE_WEB + item.header.id.trimStart('/')
                    val param = MonoBrowserBody.fromUri(jumpUrl).let {
                        it.copy(orderBy = it.orderBy.ifBlank { MonoOrderByType.TYPE_COLLECT })
                    }
                    onUiEvent(HomeEvent.UI.OnNavScreen(Screen.MonoBrowser(param.monoType, param)))
                }
            }
        )
    } else {
        MonoCardItem(
            modifier = Modifier
                .fillMaxWidth()
                .sharedContainerBounds(
                    key = SharedTransitionKeys.monoCard(item.item.id, item.item.type.toString(), originTag),
                    shape = MaterialTheme.shapes.small,
                    enabled = item.item.id > 0L,
                ),
            avatarModifier = Modifier.sharedCoverElement(
                key = SharedTransitionKeys.monoAvatar(item.item.id, item.item.type.toString(), originTag),
                enabled = item.item.id > 0L,
            ),
            item = item.item,
            onClick = remember(originTag, onUiEvent) {
                { id: Long, type: Int ->
                    SharedTransitionOrigins.selectMono(id, type.toString(), originTag)
                    onUiEvent(HomeEvent.UI.OnNavScreen(Screen.MonoDetail(id, type)))
                }
            }
        )
    }
}

/**
 * 首页人物板块的静态骨架占位，匹配 [HomeMonoScreenContent] 的分区标题与正方形卡片网格。
 */
@Composable
private fun HomeMonoSkeleton() {
    val columnCount = if (isExtraSmallScreen) 3 else 4
    val coverShape = MaterialTheme.shapes.small.copy(
        bottomStart = CornerSize(0.dp),
        bottomEnd = CornerSize(0.dp),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = ContentMarginGrid),
    ) {
        repeat(2) {
            SkeletonSectionHeader(
                contentPadding = PaddingValues(
                    horizontal = ContentMargin - ContentMarginGrid,
                    vertical = ContentMargin,
                ),
            )
            Column(verticalArrangement = Arrangement.spacedBy(ContentMarginHalf)) {
                repeat(2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                    ) {
                        repeat(columnCount) {
                            ZenEditorialCard(
                                modifier = Modifier.weight(1f),
                                shape = MaterialTheme.shapes.medium,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            ) {
                                SkeletonBox(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f),
                                    shape = coverShape,
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(ContentMarginHalf),
                                    verticalArrangement = Arrangement.spacedBy(ContentMarginHalf / 2),
                                ) {
                                    SkeletonLine(height = 14.dp, fraction = 0.78f)
                                    SkeletonLine(
                                        height = 12.dp,
                                        fraction = 0.55f,
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun PreviewHomeMonoScreenContent() {
    PreviewColumn(modifier = Modifier.fillMaxSize()) {
        HomeMonoScreenContent(
            state = HomeMonoState(),
            onUiEvent = {},
            onActionEvent = {}
        )
    }
}
