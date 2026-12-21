package top.xihale.bangumi.mini.features.mono.detail.page

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_file_size
import top.xihale.bangumi.mini.core_resource.resources.global_resolution
import top.xihale.bangumi.mini.features.mono.detail.business.MonoDetailEvent
import top.xihale.bangumi.mini.features.mono.detail.business.MonoDetailState
import top.xihale.bangumi.mini.shared.core.utils.formatFileSize
import top.xihale.bangumi.mini.shared.core.utils.formatShort
import top.xihale.bangumi.mini.shared.data.model.response.image.ComposeGallery
import top.xihale.bangumi.mini.shared.ui.component.image.StateImage
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonBox
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLazyVerticalStaggeredGrid
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.component.space.BrushVerticalTransparentToHalfBlack
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import org.jetbrains.compose.resources.stringResource

/**
 * [MonoDetailPicturesScreen]
 *
 * @since 2025/5/18
 */
@Composable
fun MonoDetailPicturesScreen(
    state: MonoDetailState,
    imageItems: LazyPagingItems<ComposeGallery>,
    onUiEvent: (MonoDetailEvent.UI) -> Unit,
    onActionEvent: (MonoDetailEvent.Action) -> Unit,
) {
    StateLazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Adaptive(180.dp),
        pagingItems = imageItems,
        contentPadding = PaddingValues(
            start = ContentMarginHalf,
            end = ContentMarginHalf,
            top = ContentMarginHalf,
            bottom = zenContentBottomPadding(),
        ),
        verticalItemSpacing = ContentMarginHalf,
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        key = { item, _ -> item.id },
        contentType = { "GalleryItem" },
        loadLayout = { MonoPicturesSkeletonGrid() },
    ) { item, _ ->
        MonoDetailPictureItem(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(item.aspect),
            item = item,
            onClick = {
                onUiEvent(MonoDetailEvent.UI.OnNavScreen(Screen.Gallery(item.id, item.type)))
            }
        )
    }
}

@Composable
private fun MonoDetailPictureItem(
    modifier: Modifier,
    item: ComposeGallery,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .then(modifier),
    ) {
        StateImage(
            modifier = Modifier
                .matchParentSize()
                .background(item.uiColor),
            model = item.image
        )

        if (item.count > 1) Text(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(ContentMarginHalf)
                .clip(MaterialTheme.shapes.extraSmall)
                .background(Color.Black.copy(0.55f))
                .padding(horizontal = 6.dp, vertical = 2.dp),
            color = Color.White,
            text = item.count.formatShort(1),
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
 * 人物关联二次元图集瀑布流加载时的静态双列骨架占位。
 */
@Composable
private fun MonoPicturesSkeletonGrid() {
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
