package top.xihale.bangumi.mini.shared.ui.view.timeline

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.shared.core.utils.toFixed
import top.xihale.bangumi.mini.shared.ui.component.bar.RatingBar
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenEditorialCard
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenScoreBadge

/**
 * 时间线短评与评分卡片。
 *
 * @param modifier 外部修饰符。
 * @param comment 评论正文。
 * @param rate 用户评分，大于 0 时展示。
 * @param contentPaddings 卡片内容内边距。
 */
@Composable
internal fun TimelinePageItemComment(
    modifier: Modifier,
    comment: String,
    rate: Double = .0,
    contentPaddings: PaddingValues = PaddingValues(12.dp),
) {
    ZenEditorialCard(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(contentPaddings),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf)
        ) {
            if (rate > 0) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf)
                ) {
                    RatingBar(value = rate, starSize = 16.dp)
                    ZenScoreBadge(
                        scoreText = if (rate % 1.0 == 0.0) rate.toInt().toString() else rate.toFixed(1).toString(),
                    )
                }
            }
            if (comment.isNotBlank()) {
                SelectionContainer {
                    Text(
                        text = comment,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                }
            }
        }
    }
}
