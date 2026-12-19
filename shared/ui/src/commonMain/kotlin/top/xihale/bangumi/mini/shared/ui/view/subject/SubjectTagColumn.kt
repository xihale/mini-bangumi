package top.xihale.bangumi.mini.shared.ui.view.subject

import androidx.annotation.IntRange
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_hide
import top.xihale.bangumi.mini.core_resource.resources.global_more
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeTag
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import org.jetbrains.compose.resources.stringResource

private const val DEFAULT_INITIAL_MAX_TAGS = 16

/**
 * 条目标签流式布局组件。
 *
 * 在未指定有限 [maxLines] 且标签数超过 [initialMaxTags] 时，默认折叠多余标签并提供展开/收起入口，
 * 避免大量标签一次性测量和渲染拖慢详情页滚动。
 *
 * @param modifier 外部修饰符
 * @param subject 条目数据
 * @param maxLines 最大行数限制，传有限值时保持原有行数裁剪行为
 * @param initialMaxTags 默认折叠态最大展示标签数量
 * @param onClick 点击标签回调
 */
@Composable
fun SubjectTagColumn(
    modifier: Modifier,
    subject: ComposeSubject,
    maxLines: Int = Int.MAX_VALUE,
    @IntRange(from = 1) initialMaxTags: Int = DEFAULT_INITIAL_MAX_TAGS,
    onClick: (ComposeTag) -> Unit = {},
) {
    val canToggle = maxLines == Int.MAX_VALUE && subject.tags.size > initialMaxTags
    var expanded by rememberSaveable(subject.id) { mutableStateOf(false) }

    val visibleTags = remember(subject.tags, canToggle, expanded, initialMaxTags) {
        if (canToggle && !expanded) subject.tags.subList(0, initialMaxTags) else subject.tags
    }

    val chipColors = SuggestionChipDefaults.suggestionChipColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        labelColor = MaterialTheme.colorScheme.onSurface
    )

    FlowRow(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        maxLines = maxLines
    ) {
        visibleTags.fastForEach {
            SuggestionChip(
                border = null,
                colors = chipColors,
                label = {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = it.name,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        if (it.count > 0) Text(
                            text = it.count.toString(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
                onClick = { onClick(it) }
            )
        }

        if (canToggle) {
            SuggestionChip(
                border = null,
                colors = chipColors,
                label = {
                    Text(
                        text = if (expanded) {
                            stringResource(Res.string.global_hide)
                        } else {
                            "+${subject.tags.size - initialMaxTags} ${stringResource(Res.string.global_more)}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                },
                onClick = { expanded = !expanded }
            )
        }
    }
}
