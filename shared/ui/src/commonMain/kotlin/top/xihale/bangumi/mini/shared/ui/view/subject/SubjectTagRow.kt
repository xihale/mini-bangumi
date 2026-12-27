package top.xihale.bangumi.mini.shared.ui.view.subject

import androidx.annotation.IntRange
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.LazyHorizontalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.shared.core.utils.formatShort
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeTag
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import kotlin.math.abs

private const val CONTENT_TYPE_SUBJECT_TAG = "CONTENT_TYPE_SUBJECT_TAG"

/**
 * 条目标签横向交错网格组件，采用无边框柔和底色圆角样式与主题色等宽计数排版。
 *
 * @param modifier 外部修饰符。
 * @param tags 标签列表。
 * @param maxLines 固定行数。
 * @param selectedTags 当前已选中的精确标签名集合，用于高亮选中态。
 * @param onClick 点击标签回调。
 */
@Composable
fun SubjectTagRow(
    modifier: Modifier,
    tags: SerializeList<ComposeTag>,
    @IntRange(from = 1) maxLines: Int = 3,
    selectedTags: Set<String> = emptySet(),
    onClick: (ComposeTag) -> Unit = {},
) {
    val density = LocalDensity.current
    var itemHeight by rememberSaveable { mutableStateOf(44f) }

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
            val selected = tag.name in selectedTags
            Row(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .onGloballyPositioned { coordinates ->
                        val measured = with(density) { coordinates.size.height.toDp().value }
                        if (abs(measured - itemHeight) > 0.5f) {
                            itemHeight = measured
                        }
                    }
                    .clip(MaterialTheme.shapes.small)
                    .background(
                        if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                    )
                    .clickable { onClick(tag) }
                    .padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            ) {
                Text(
                    text = tag.name,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Medium,
                    ),
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                )
                if (tag.count > 0) Text(
                    text = tag.count.formatShort(1),
                    style = MaterialTheme.typography.labelMedium.tabularNums().copy(
                        fontWeight = FontWeight.Normal,
                    ),
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    } else {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                    },
                    maxLines = 1,
                )
            }
        }
    }
}
