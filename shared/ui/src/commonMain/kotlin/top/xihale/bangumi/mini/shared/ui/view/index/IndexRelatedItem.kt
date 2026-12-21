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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.index_detail_remove_related
import top.xihale.bangumi.mini.core_resource.resources.index_related_comment
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenEditorialCard

/**
 * 展示目录中收录的单个条目及其编者按（若存在）。
 *
 * 采用无边框色阶卡片包裹条目内容与评论区块，保持各类型条目外观统一。
 *
 * @param comment 收录条目附带的编者按备注。
 * @param modifier 外部修饰符。
 * @param onRemoveClick 作者模式下移除该条目的回调，为空时不显示移除入口。
 * @param content 各类型条目的主体内容插槽。
 */
@Composable
fun IndexRelatedItem(
    comment: String,
    modifier: Modifier = Modifier,
    onRemoveClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    ZenEditorialCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()

            if (comment.isNotBlank() || onRemoveClick != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainer)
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
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            if (onRemoveClick != null) {
                                TextButton(
                                    onClick = onRemoveClick,
                                    shape = MaterialTheme.shapes.extraSmall,
                                ) {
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
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    } else if (onRemoveClick != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(
                                onClick = onRemoveClick,
                                shape = MaterialTheme.shapes.extraSmall,
                            ) {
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
