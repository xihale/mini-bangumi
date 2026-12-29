package top.xihale.bangumi.mini.features.preivew.album

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.empty_album_subtitle
import top.xihale.bangumi.mini.core_resource.resources.empty_album_title
import top.xihale.bangumi.mini.core_resource.resources.global_file_size
import top.xihale.bangumi.mini.core_resource.resources.global_resolution
import top.xihale.bangumi.mini.core_resource.resources.ic_action_preview
import top.xihale.bangumi.mini.features.preivew.album.business.PreviewAlbumEvent
import top.xihale.bangumi.mini.features.preivew.album.business.PreviewAlbumState
import top.xihale.bangumi.mini.features.preivew.album.business.PreviewAlbumViewModel
import top.xihale.bangumi.mini.features.preivew.album.business.rememberPreviewAlbumViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.utils.formatFileSize
import top.xihale.bangumi.mini.shared.data.model.request.list.album.ListAlbumParam
import top.xihale.bangumi.mini.shared.data.model.response.image.ComposeGallery
import top.xihale.bangumi.mini.shared.ui.component.image.StateImage
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonBox
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLazyVerticalStaggeredGrid
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptyAction
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptySpec
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.component.space.BrushVerticalTransparentToHalfBlack
import top.xihale.bangumi.mini.shared.ui.kts.HideInPreview
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import org.jetbrains.compose.resources.stringResource
import org.orbitmvi.orbit.compose.collectAsState

@Composable
fun PreviewAlbumRoute(
    param: ListAlbumParam,
    onNavScreen: (Screen) -> Unit,
) = HideInPreview {
    val viewModel: PreviewAlbumViewModel = rememberPreviewAlbumViewModel(param)
    val baseState by viewModel.collectAsState()
    val pagingItems = viewModel.album.collectAsLazyPagingItems()

    viewModel.collectBaseSideEffect {

    }

    PreviewAlbumScreen(
        uiState = baseState,
        pagingItems = pagingItems,
        onActionEvent = viewModel::onEvent,
        onUiEvent = {
            when (it) {
                is PreviewAlbumEvent.UI.OnNavScreen -> onNavScreen(it.screen)
            }
        },
    )
}

@Composable
private fun PreviewAlbumScreen(
    uiState: UiState<PreviewAlbumState>,
    pagingItems: LazyPagingItems<ComposeGallery>,
    onUiEvent: (PreviewAlbumEvent.UI) -> Unit,
    onActionEvent: (PreviewAlbumEvent.Action) -> Unit,
) {
    StateLayout(
        modifier = Modifier.fillMaxSize(),
        onRefresh = { onActionEvent(PreviewAlbumEvent.Action.OnRefresh(it)) },
        uiState = uiState,
        loadingContent = { PreviewAlbumSkeletonGrid() },
    ) { state ->
        PreviewAlbumScreenContent(state, pagingItems, onUiEvent, onActionEvent)
    }
}


@Composable
private fun PreviewAlbumScreenContent(
    state: PreviewAlbumState,
    pagingItems: LazyPagingItems<ComposeGallery>,
    onUiEvent: (PreviewAlbumEvent.UI) -> Unit,
    onActionEvent: (PreviewAlbumEvent.Action) -> Unit,
) {
    StateLazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Adaptive(180.dp),
        pagingItems = pagingItems,
        contentPadding = PaddingValues(bottom = zenContentBottomPadding()),
        key = { item, _ -> item.id },
        contentType = { "AlbumItem" },
        emptySpec = ZenEmptySpec(
            icon = Res.drawable.ic_action_preview,
            titleRes = Res.string.empty_album_title,
            subtitleRes = Res.string.empty_album_subtitle,
            primaryAction = ZenEmptyAction.refresh(),
        ),
        loadLayout = { PreviewAlbumSkeletonGrid() },
    ) { item, index ->
        MonoDetailPictureItem(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(item.aspect),
            item = item,
            onClick = {
                val items = pagingItems.itemSnapshotList.mapNotNull { it?.image }
                val current = items.indexOf(item.image).coerceAtLeast(0)
                if (items.isNotEmpty()) {
                    onUiEvent(PreviewAlbumEvent.UI.OnNavScreen(Screen.PreviewMain(current, items)))
                }
            }
        )
    }
}

/**
 * 相册瀑布流静态骨架网格，匹配双列不同宽高比图片占位块。
 */
@Composable
private fun PreviewAlbumSkeletonGrid() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(ContentMarginHalf),
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            SkeletonBox(
                modifier = Modifier.fillMaxWidth().aspectRatio(0.75f),
                shape = MaterialTheme.shapes.extraSmall,
            )
            SkeletonBox(
                modifier = Modifier.fillMaxWidth().aspectRatio(1.1f),
                shape = MaterialTheme.shapes.extraSmall,
            )
            SkeletonBox(
                modifier = Modifier.fillMaxWidth().aspectRatio(0.8f),
                shape = MaterialTheme.shapes.extraSmall,
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            SkeletonBox(
                modifier = Modifier.fillMaxWidth().aspectRatio(1.05f),
                shape = MaterialTheme.shapes.extraSmall,
            )
            SkeletonBox(
                modifier = Modifier.fillMaxWidth().aspectRatio(0.72f),
                shape = MaterialTheme.shapes.extraSmall,
            )
            SkeletonBox(
                modifier = Modifier.fillMaxWidth().aspectRatio(0.95f),
                shape = MaterialTheme.shapes.extraSmall,
            )
        }
    }
}

@Composable
private fun MonoDetailPictureItem(
    modifier: Modifier,
    item: ComposeGallery,
    onClick: () -> Unit,
) {
    Box(modifier = Modifier.clickable(onClick = onClick).then(modifier)) {
        StateImage(
            modifier = Modifier
                .matchParentSize()
                .background(item.uiColor),
            model = item.image,
            alignment = Alignment.TopCenter,
            trackImageSource = true,
        )

        if (item.count > 1) Text(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(ContentMarginHalf)
                .clip(MaterialTheme.shapes.small)
                .background(Color.Black.copy(0.5f))
                .padding(horizontal = 6.dp, vertical = 2.dp),
            color = Color.White,
            text = item.count.toString(),
            style = MaterialTheme.typography.bodySmall.tabularNums()
        )
        Text(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(BrushVerticalTransparentToHalfBlack)
                .padding(ContentMarginHalf),
            style = MaterialTheme.typography.bodySmall.tabularNums().copy(
                shadow = Shadow(
                    color = if (item.uiColor != Color.Unspecified) item.uiColor else Color.White,
                    offset = Offset(2f, 2f),
                    blurRadius = 4f
                )
            ),
            color = Color.White,
            text = buildString {
                if (item.width > 0 && item.height > 0) {
                    append(stringResource(Res.string.global_resolution, item.width, item.height))
                }
                if (item.info.isNotEmpty()) {
                    append(item.info)
                }
                if (item.size > 0) {
                    appendLine()
                    append(stringResource(Res.string.global_file_size, item.size.formatFileSize()))
                }
            }
        )
    }
}
