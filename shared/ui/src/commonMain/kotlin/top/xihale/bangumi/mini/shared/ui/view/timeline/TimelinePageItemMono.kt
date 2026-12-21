package top.xihale.bangumi.mini.shared.ui.view.timeline

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMono
import top.xihale.bangumi.mini.shared.data.model.response.bgm.timeline.ComposeTimeline
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionKeys
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedContainerBounds
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedCoverElement
import top.xihale.bangumi.mini.shared.ui.theme.ContentCoverWidth
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenEditorialCard
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenUnobstructedCover

internal const val CONTENT_TYPE_TIMELINE_MONO = "CONTENT_TYPE_TIMELINE_MONO"

/**
 * 时间线人物与角色横向卡片列表。
 *
 * @param item 时间线条目数据。
 * @param onClick 点击人物或角色回调，参数为模型、类型与共享元素来源标识。
 */
@Composable
internal fun TimelinePageItemMono(
    item: ComposeTimeline,
    onClick: (ComposeMono, Int, String) -> Unit,
) {
    ZenEditorialCard(
        shape = MaterialTheme.shapes.medium,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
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
                    TimelineMonoTile(
                        mono = mono,
                        monoType = MonoType.PERSON,
                        originTag = originTag,
                        onClick = { onClick(mono, MonoType.PERSON, originTag) },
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
                    TimelineMonoTile(
                        mono = mono,
                        monoType = MonoType.CHARACTER,
                        originTag = originTag,
                        onClick = { onClick(mono, MonoType.CHARACTER, originTag) },
                    )
                }
            }
        }
    }
}

/**
 * 时间线单个人物/角色无遮挡封面项。
 *
 * @param mono 人物或角色数据。
 * @param monoType 类型标识。
 * @param originTag 共享元素转场来源标识。
 * @param onClick 点击回调。
 */
@Composable
private fun TimelineMonoTile(
    mono: ComposeMono,
    monoType: Int,
    originTag: String,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(ContentCoverWidth)
            .clip(MaterialTheme.shapes.medium)
            .sharedContainerBounds(
                key = SharedTransitionKeys.monoCard(mono.id, monoType.toString(), originTag),
                shape = MaterialTheme.shapes.medium,
                enabled = mono.id > 0L,
            )
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ZenUnobstructedCover(
            modifier = Modifier
                .width(ContentCoverWidth)
                .sharedCoverElement(
                    key = SharedTransitionKeys.monoAvatar(mono.id, monoType.toString(), originTag),
                    enabled = mono.id > 0L,
                ),
            model = mono.images.displayMediumImage,
            contentDescription = mono.displayName,
            aspectRatio = 1f,
            shape = MaterialTheme.shapes.medium,
        )
        Text(
            text = mono.displayName,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
