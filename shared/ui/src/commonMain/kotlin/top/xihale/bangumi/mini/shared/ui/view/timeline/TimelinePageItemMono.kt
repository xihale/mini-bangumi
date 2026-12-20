package top.xihale.bangumi.mini.shared.ui.view.timeline

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMono
import top.xihale.bangumi.mini.shared.data.model.response.bgm.timeline.ComposeTimeline
import top.xihale.bangumi.mini.shared.ui.component.image.InfoImage
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionKeys
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedContainerBounds
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedCoverElement
import top.xihale.bangumi.mini.shared.ui.theme.ContentCoverWidth
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf

internal const val CONTENT_TYPE_TIMELINE_MONO = "CONTENT_TYPE_TIMELINE_MONO"

@Composable
internal fun TimelinePageItemMono(
    item: ComposeTimeline,
    onClick: (ComposeMono, Int, String) -> Unit,
) {
    OutlinedCard {
        LazyRow(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            if (item.memo.mono.persons.isNotEmpty()) {
                itemsIndexed(
                    items = item.memo.mono.persons,
                    key = { index, mono -> "p_${mono.id}_$index" },
                    contentType = { _, _ -> CONTENT_TYPE_TIMELINE_MONO }
                ) { index, mono ->
                    val originTag = "tl_${item.id}_p_$index"
                    InfoImage(
                        modifier = Modifier
                            .width(ContentCoverWidth)
                            .sharedContainerBounds(
                                key = SharedTransitionKeys.monoCard(mono.id, MonoType.PERSON.toString(), originTag),
                                shape = MaterialTheme.shapes.small,
                                enabled = mono.id > 0L,
                            )
                            .sharedCoverElement(
                                key = SharedTransitionKeys.monoAvatar(mono.id, MonoType.PERSON.toString(), originTag),
                                enabled = mono.id > 0L,
                            ),
                        model = mono.images.displayMediumImage,
                        text = mono.displayName,
                        textPadding = 4.dp,
                        textMaxLines = 1,
                        textStyle = MaterialTheme.typography.bodySmall.copy(color = Color.White),
                        onClick = { onClick(mono, MonoType.PERSON, originTag) }
                    )
                }
            }
            if (item.memo.mono.characters.isNotEmpty()) {
                itemsIndexed(
                    items = item.memo.mono.characters,
                    key = { index, mono -> "c_${mono.id}_$index" },
                    contentType = { _, _ -> CONTENT_TYPE_TIMELINE_MONO }
                ) { index, mono ->
                    val originTag = "tl_${item.id}_c_$index"
                    InfoImage(
                        modifier = Modifier
                            .width(ContentCoverWidth)
                            .sharedContainerBounds(
                                key = SharedTransitionKeys.monoCard(mono.id, MonoType.CHARACTER.toString(), originTag),
                                shape = MaterialTheme.shapes.small,
                                enabled = mono.id > 0L,
                            )
                            .sharedCoverElement(
                                key = SharedTransitionKeys.monoAvatar(mono.id, MonoType.CHARACTER.toString(), originTag),
                                enabled = mono.id > 0L,
                            ),
                        model = mono.images.displayMediumImage,
                        text = mono.displayName,
                        textPadding = 4.dp,
                        textMaxLines = 1,
                        textStyle = MaterialTheme.typography.bodySmall.copy(color = Color.White),
                        onClick = { onClick(mono, MonoType.CHARACTER, originTag) }
                    )
                }
            }
        }
    }
}
