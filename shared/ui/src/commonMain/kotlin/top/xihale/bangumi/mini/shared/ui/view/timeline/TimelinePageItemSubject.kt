package top.xihale.bangumi.mini.shared.ui.view.timeline

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.shared.core.utils.toFixed
import top.xihale.bangumi.mini.shared.core.utils.toTrimString
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.timeline.ComposeTimeline
import top.xihale.bangumi.mini.shared.ui.component.image.InfoImage
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionKeys
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedContainerBounds
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedCoverElement
import top.xihale.bangumi.mini.shared.ui.component.text.StarColor
import top.xihale.bangumi.mini.shared.ui.theme.ContentCoverWidth
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf

internal const val CONTENT_TYPE_TIMELINE_SUBJECT = "CONTENT_TYPE_TIMELINE_SUBJECT"

@Composable
internal fun TimelinePageItemSubject(
    item: ComposeTimeline,
    onClick: (ComposeSubject, String) -> Unit,
) {
    when {
        item.memo.subject.size == 1 -> {
            val entry = item.memo.subject.first()
            val subject = entry.subject
            val originTag = "tl_${item.id}_sub_0"

            TimelinePageItemSubjectItem(
                subject = subject,
                originTag = originTag,
                onClick = { onClick(it, originTag) }
            )

            // 收藏吐槽或打分
            if (entry.comment.isNotBlank() || entry.rate > 0) {
                TimelinePageItemComment(
                    modifier = Modifier.fillMaxWidth(),
                    comment = entry.comment,
                    rate = entry.rate.toDouble(),
                )
            }
        }

        item.memo.subject.size > 1 -> {
            OutlinedCard {
                LazyRow(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                ) {
                    itemsIndexed(
                        items = item.memo.subject,
                        key = { index, entry -> "${entry.subject.id}_$index" },
                        contentType = { _, _ -> CONTENT_TYPE_TIMELINE_SUBJECT }
                    ) { index, entry ->
                        val originTag = "tl_${item.id}_sub_$index"
                        InfoImage(
                            modifier = Modifier
                                .width(ContentCoverWidth)
                                .sharedContainerBounds(
                                    key = SharedTransitionKeys.subjectCard(entry.subject.id, originTag),
                                    shape = MaterialTheme.shapes.small,
                                    enabled = entry.subject.id > 0L,
                                )
                                .sharedCoverElement(
                                    key = SharedTransitionKeys.subjectCover(entry.subject.id, originTag),
                                    enabled = entry.subject.id > 0L,
                                ),
                            model = entry.subject.images.displayMediumImage,
                            text = entry.subject.displayName,
                            textPadding = 4.dp,
                            textMaxLines = 1,
                            textStyle = MaterialTheme.typography.bodySmall.copy(color = Color.White),
                            onClick = { onClick(entry.subject, originTag) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun TimelinePageItemSubjectItem(
    subject: ComposeSubject,
    originTag: String = "",
    onClick: (ComposeSubject) -> Unit,
) {
    OutlinedCard(
        modifier = Modifier
            .widthIn(max = 600.dp)
            .fillMaxWidth()
            .sharedContainerBounds(
                key = SharedTransitionKeys.subjectCard(subject.id, originTag),
                shape = MaterialTheme.shapes.medium,
                enabled = subject.id > 0L,
            ),
        onClick = { onClick(subject) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf)
        ) {
            InfoImage(
                modifier = Modifier
                    .width(ContentCoverWidth)
                    .sharedCoverElement(
                        key = SharedTransitionKeys.subjectCover(subject.id, originTag),
                        enabled = subject.id > 0L,
                    ),
                model = subject.images.displayMediumImage,
                onClick = { onClick(subject) }
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = subject.displayName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subject.info,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (subject.rating.score > 0) {
                    Text(
                        text = subject.rating.score.toFixed(1).toTrimString(),
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = StarColor,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }
        }
    }
}
