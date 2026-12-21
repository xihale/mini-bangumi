package top.xihale.bangumi.mini.features.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_artwork
import top.xihale.bangumi.mini.core_resource.resources.global_file_size
import top.xihale.bangumi.mini.core_resource.resources.global_resolution
import top.xihale.bangumi.mini.features.gallery.business.GalleryEvent
import top.xihale.bangumi.mini.features.gallery.business.GalleryState
import top.xihale.bangumi.mini.features.gallery.business.GalleryViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.utils.formatFileSize
import top.xihale.bangumi.mini.shared.data.model.response.image.ComposeGallery
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.image.StateImage
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonBox
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.component.space.BrushVerticalTransparentToHalfBlack
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenHeaderScaffold
import org.jetbrains.compose.resources.stringResource
import org.orbitmvi.orbit.compose.collectAsState

private const val CONTENT_TYPE_GALLERY_ITEM = "GalleryItem"

@Composable
fun GalleryRoute(
    viewModel: GalleryViewModel,
    onNavUp: () -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    val baseState by viewModel.collectAsState()

    viewModel.collectBaseSideEffect {

    }

    GalleryScreen(
        uiState = baseState,
        onActionEvent = viewModel::onEvent,
        onUiEvent = {
            when (it) {
                is GalleryEvent.UI.OnNavUp -> onNavUp()
                is GalleryEvent.UI.OnNavScreen -> onNavScreen(it.screen)
            }
        },
    )
}

@Composable
private fun GalleryScreen(
    uiState: UiState<GalleryState>,
    onUiEvent: (GalleryEvent.UI) -> Unit,
    onActionEvent: (GalleryEvent.Action) -> Unit,
) {
    ZenHeaderScaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            BgmTopAppBar(
                title = stringResource(Res.string.global_artwork) + "：${uiState.data.id}",
                onNavigationClick = { onUiEvent(GalleryEvent.UI.OnNavUp) }
            )
        }
    ) {
        StateLayout(
            modifier = Modifier
                .fillMaxSize()
                .padding(it),
            onRefresh = { onActionEvent(GalleryEvent.Action.OnRefresh(it)) },
            uiState = uiState,
            loadingContent = { GallerySkeleton() },
        ) { state ->
            GalleryScreenContent(state, onUiEvent, onActionEvent)
        }
    }
}


@Composable
private fun GalleryScreenContent(
    state: GalleryState,
    onUiEvent: (GalleryEvent.UI) -> Unit,
    onActionEvent: (GalleryEvent.Action) -> Unit,
) {
    val originalUrls = remember(state.images) { state.images.map { it.original.ifBlank { it.image } } }

    LazyVerticalStaggeredGrid(
        modifier = Modifier.fillMaxSize(),
        columns = StaggeredGridCells.Adaptive(350.dp),
        contentPadding = PaddingValues(bottom = zenContentBottomPadding()),
    ) {
        itemsIndexed(
            items = state.images,
            key = { index, item -> "${item.id.ifBlank { item.original.ifBlank { item.image } }}-$index" },
            contentType = { _, _ -> CONTENT_TYPE_GALLERY_ITEM },
        ) { index, item ->
            GalleryPictureItem(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(item.aspect),
                item = item,
                onClick = remember(index, originalUrls, onUiEvent) {
                    { onUiEvent(GalleryEvent.UI.OnNavScreen(Screen.PreviewMain(index, originalUrls))) }
                }
            )
        }
    }
}


@Composable
private fun GalleryPictureItem(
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
            sharedBoundsKey = item.original.ifBlank { item.image },
            trackImageSource = true,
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
                append(stringResource(Res.string.global_resolution, item.width, item.height))
                if (item.size > 0) {
                    appendLine()
                    append(stringResource(Res.string.global_file_size, item.size.formatFileSize()))
                }
            }
        )
    }
}


/**
 * 画作详情瀑布流静态骨架屏，匹配大图纵向媒体块布局。
 */
@Composable
private fun GallerySkeleton() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(ContentMarginHalf),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        SkeletonBox(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.35f),
            shape = MaterialTheme.shapes.extraSmall,
        )
        SkeletonBox(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.85f),
            shape = MaterialTheme.shapes.extraSmall,
        )
        SkeletonBox(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.2f),
            shape = MaterialTheme.shapes.extraSmall,
        )
    }
}

@Composable
@Preview
private fun PreviewGalleryScreen() {
    PreviewColumn(modifier = Modifier.fillMaxSize()) {
        GalleryScreen(
            uiState = UiState(GalleryState()),
            onUiEvent = { },
            onActionEvent = {}
        )
    }
}
