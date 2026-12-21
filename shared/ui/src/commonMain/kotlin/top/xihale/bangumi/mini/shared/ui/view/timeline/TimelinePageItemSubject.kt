package top.xihale.bangumi.mini.shared.ui.view.timeline

import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.shared.core.utils.toFixed
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.timeline.ComposeTimeline
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionKeys
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedContainerBounds
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedCoverElement
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenEditorialCard
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenScoreBadge
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenUnobstructedCover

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
            ZenEditorialCard(
                shape = MaterialTheme.shapes.medium,
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                LazyRow(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(
                        items = item.memo.subject,
                        key = { index, entry -> "${entry.subject.id}_$index" },
                        contentType = { _, _ -> CONTENT_TYPE_TIMELINE_SUBJECT }
                    ) { index, entry ->
                        val originTag = "tl_${item.id}_sub_$index"
                        ZenUnobstructedCover(
                            modifier = Modifier
                                .width(72.dp)
                                .sharedContainerBounds(
                                    key = SharedTransitionKeys.subjectCard(entry.subject.id, originTag),
                                    shape = MaterialTheme.shapes.medium,
                                    enabled = entry.subject.id > 0L,
                                )
                                .sharedCoverElement(
                                    key = SharedTransitionKeys.subjectCover(entry.subject.id, originTag),
                                    enabled = entry.subject.id > 0L,
                                )
                                .clickable { onClick(entry.subject, originTag) },
                            model = entry.subject.images.displayMediumImage,
                            contentDescription = entry.subject.displayName,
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
    ZenEditorialCard(
        modifier = Modifier
            .widthIn(max = 600.dp)
            .fillMaxWidth()
            .sharedContainerBounds(
                key = SharedTransitionKeys.subjectCard(subject.id, originTag),
                shape = MaterialTheme.shapes.medium,
                enabled = subject.id > 0L,
            ),
        shape = MaterialTheme.shapes.medium,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        onClick = { onClick(subject) },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ZenUnobstructedCover(
                modifier = Modifier
                    .width(64.dp)
                    .sharedCoverElement(
                        key = SharedTransitionKeys.subjectCover(subject.id, originTag),
                        enabled = subject.id > 0L,
                    ),
                model = subject.images.displayMediumImage,
                contentDescription = subject.displayName,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = subject.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subject.info,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subject.rating.score > 0) {
                    ZenScoreBadge(
                        scoreText = subject.rating.score.toFixed(1).toString(),
                    )
                }
            }
        }
    }
}
