package top.xihale.bangumi.mini.shared.ui.view.timeline

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.timeline_index_content_update
import top.xihale.bangumi.mini.shared.core.utils.formatAgo
import top.xihale.bangumi.mini.shared.data.model.response.bgm.index.ComposeIndex
import top.xihale.bangumi.mini.shared.data.model.response.bgm.timeline.ComposeTimeline
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionKeys
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedContainerBounds
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenEditorialCard
import org.jetbrains.compose.resources.stringResource

/**
 * 时间线目录更新卡片。
 *
 * @param item 时间线条目数据。
 * @param originTag 共享元素转场来源标识。
 * @param onClick 点击目录回调。
 * @param contentPaddings 卡片内容内边距。
 */
@Composable
internal fun TimelinePageItemIndex(
    item: ComposeTimeline,
    originTag: String = "",
    onClick: (ComposeIndex) -> Unit,
    contentPaddings: PaddingValues = PaddingValues(12.dp),
) {
    ZenEditorialCard(
        modifier = Modifier
            .fillMaxWidth()
            .sharedContainerBounds(
                key = SharedTransitionKeys.indexCard(item.memo.index.id.toString(), originTag),
                shape = MaterialTheme.shapes.medium,
                enabled = item.memo.index.id > 0L,
            ),
        shape = MaterialTheme.shapes.medium,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        onClick = { onClick(item.memo.index) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPaddings),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf)
        ) {
            Text(
                text = item.memo.index.title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
            )
            val updatedAgo = remember(item.memo.index.updatedAt) {
                item.memo.index.updatedAt.formatAgo()
            }
            Text(
                text = stringResource(
                    Res.string.timeline_index_content_update,
                    item.memo.index.total,
                    updatedAgo
                ),
                style = MaterialTheme.typography.bodySmall.tabularNums().copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}
