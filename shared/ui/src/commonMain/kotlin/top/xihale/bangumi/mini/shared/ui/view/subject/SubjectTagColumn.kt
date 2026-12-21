package top.xihale.bangumi.mini.shared.ui.view.subject

import androidx.annotation.IntRange
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import org.jetbrains.compose.resources.stringResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_hide
import top.xihale.bangumi.mini.core_resource.resources.global_more
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeTag
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums

private const val DEFAULT_INITIAL_MAX_TAGS = 9

/**
 * 条目标签流式布局组件，采用无边框柔和底色圆角样式与主题色等宽计数排版。
 *
 * 在未指定有限 [maxLines] 且标签数超过 [initialMaxTags] 时，默认折叠为前 [initialMaxTags] 个标签，
 * 并提供 `+N 更多` / `收起` 切换入口，在保留充足留白的同时避免大量标签形成视觉压迫。
 *
 * @param modifier 外部修饰符。
 * @param subject 条目数据。
 * @param maxLines 最大行数限制，传有限值时保持原有行数裁剪行为。
 * @param initialMaxTags 默认折叠态最大展示标签数量。
 * @param onClick 点击标签回调。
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

    FlowRow(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        maxLines = maxLines
    ) {
        visibleTags.fastForEach {
            Row(
                modifier = Modifier
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable { onClick(it) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = it.name,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Medium,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                if (it.count > 0) Text(
                    text = it.count.toString(),
                    style = MaterialTheme.typography.labelMedium.tabularNums().copy(
                        fontWeight = FontWeight.Normal,
                    ),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                    maxLines = 1,
                )
            }
        }

        if (canToggle) {
            Row(
                modifier = Modifier
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (expanded) {
                        stringResource(Res.string.global_hide)
                    } else {
                        "+${subject.tags.size - initialMaxTags} ${stringResource(Res.string.global_more)}"
                    },
                    style = MaterialTheme.typography.bodySmall.tabularNums().copy(
                        fontWeight = FontWeight.Medium,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                )
            }
        }
    }
}
