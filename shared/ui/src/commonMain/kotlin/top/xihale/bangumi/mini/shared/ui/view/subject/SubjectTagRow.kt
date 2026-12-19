package top.xihale.bangumi.mini.shared.ui.view.subject

import androidx.annotation.IntRange
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.staggeredgrid.LazyHorizontalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.shared.core.utils.formatShort
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeTag
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import kotlin.math.abs

private const val CONTENT_TYPE_SUBJECT_TAG = "CONTENT_TYPE_SUBJECT_TAG"

@Composable
fun SubjectTagRow(
    modifier: Modifier,
    tags: SerializeList<ComposeTag>,
    @IntRange(from = 1) maxLines: Int = 3,
    onClick: (ComposeTag) -> Unit = {},
) {
    val density = LocalDensity.current
    var itemHeight by rememberSaveable { mutableStateOf(32f) }
    val chipColors = SuggestionChipDefaults.suggestionChipColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        labelColor = MaterialTheme.colorScheme.onSurface
    )

    LazyHorizontalStaggeredGrid(
        modifier = modifier.height(itemHeight.dp * maxLines + ContentMarginHalf * (maxLines - 1)),
        rows = StaggeredGridCells.Fixed(maxLines),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        horizontalItemSpacing = ContentMarginHalf
    ) {
        itemsIndexed(
            items = tags,
            key = { index, tag -> "${tag.name}_$index" },
            contentType = { _, _ -> CONTENT_TYPE_SUBJECT_TAG }
        ) { _, tag ->
            SuggestionChip(
                modifier = Modifier.onGloballyPositioned { coordinates ->
                    val measured = with(density) { coordinates.size.height.toDp().value }
                    if (abs(measured - itemHeight) > 0.5f) {
                        itemHeight = measured
                    }
                },
                border = null,
                colors = chipColors,
                label = {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = tag.name,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        if (tag.count > 0) Text(
                            text = tag.count.formatShort(1),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
                onClick = { onClick(tag) }
            )
        }
    }
}
