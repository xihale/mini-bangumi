package top.xihale.bangumi.mini.shared.ui.view.episode

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_aired
import top.xihale.bangumi.mini.core_resource.resources.global_not_aired
import top.xihale.bangumi.mini.core_resource.resources.global_unknown
import top.xihale.bangumi.mini.core_resource.resources.ic_action_comment
import top.xihale.bangumi.mini.core_resource.resources.parse_search_comment
import top.xihale.bangumi.mini.shared.core.types.CollectionEpisodeType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.ui.component.button.episodeCollectionButtonColors
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.semanticColors
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenStatusPill
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

@Composable
fun EpisodeItem(
    modifier: Modifier,
    @SubjectType subjectType: Int,
    item: ComposeEpisode,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onClick: () -> Unit = {},
) {
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                modifier = Modifier.weight(1f),
                text = item.displayTitle,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            when {
                item.collection.status != CollectionEpisodeType.UNKNOWN -> {
                    val semantic = MaterialTheme.semanticColors
                    val (bgColor, fgColor) = when (item.collection.status) {
                        CollectionEpisodeType.DONE -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
                        CollectionEpisodeType.WISH -> semantic.statusWishContainer to semantic.statusWish
                        CollectionEpisodeType.DROPPED -> semantic.statusDroppedContainer to semantic.statusDropped
                        else -> MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    ZenStatusPill(
                        text = CollectionEpisodeType.string(subjectType, item.collection.status),
                        containerColor = bgColor,
                        contentColor = fgColor,
                    )
                }
                // 已放送
                item.isAired -> {
                    ZenStatusPill(
                        text = stringResource(Res.string.global_aired),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    )
                }
                // 未放送
                item.airdate.isNotBlank() -> {
                    ZenStatusPill(
                        text = stringResource(Res.string.global_not_aired),
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Text(
            modifier = Modifier.fillMaxWidth(),
            text = item.name.ifBlank { stringResource(Res.string.global_unknown) },
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodyMedium
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                modifier = Modifier.weight(1f),
                text = item.rememberDisplaySubtitle(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )

            if (item.commentCount != 0) {
                Icon(
                    modifier = Modifier.size(14.dp),
                    imageVector = vectorResource(Res.drawable.ic_action_comment),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    contentDescription = null,
                )
                Text(
                    modifier = Modifier.padding(start = 4.dp),
                    text = stringResource(Res.string.parse_search_comment, item.commentCount),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium.tabularNums()
                )
            }
        }
    }
}
