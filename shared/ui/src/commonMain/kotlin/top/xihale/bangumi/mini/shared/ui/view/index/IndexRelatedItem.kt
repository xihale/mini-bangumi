package top.xihale.bangumi.mini.shared.ui.view.index

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.index_detail_remove_related
import top.xihale.bangumi.mini.core_resource.resources.index_related_comment
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import org.jetbrains.compose.resources.stringResource

/**
 * Displays an entry collected in an index and, when present, its curator note.
 *
 * The slot keeps the presentation and interaction of each entry type independent while this
 * container gives every collected entry a consistent surface, spacing, and note treatment.
 *
 * @param comment The curator note attached to the collected entry.
 * @param modifier The modifier applied to the card.
 * @param onRemoveClick 作者模式下移除该条目的回调，为空时不显示移除入口
 * @param content The type-specific entry content.
 */
@Composable
fun IndexRelatedItem(
    comment: String,
    modifier: Modifier = Modifier,
    onRemoveClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    OutlinedCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()

            if (comment.isNotBlank() || onRemoveClick != null) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
                    verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                ) {
                    if (comment.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(Res.string.index_related_comment),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            if (onRemoveClick != null) {
                                TextButton(onClick = onRemoveClick) {
                                    Text(
                                        text = stringResource(Res.string.index_detail_remove_related),
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                        SelectionContainer {
                            Text(
                                text = comment,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    } else if (onRemoveClick != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(onClick = onRemoveClick) {
                                Text(
                                    text = stringResource(Res.string.index_detail_remove_related),
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
