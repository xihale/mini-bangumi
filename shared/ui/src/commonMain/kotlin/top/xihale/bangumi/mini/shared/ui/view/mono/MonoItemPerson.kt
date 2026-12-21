package top.xihale.bangumi.mini.shared.ui.view.mono

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import org.jetbrains.compose.resources.stringResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_comments_cnt
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.types.PersonType
import top.xihale.bangumi.mini.shared.core.utils.withSpanStyle
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMonoDisplay
import top.xihale.bangumi.mini.shared.ui.component.divider.BgmHorizontalDivider
import top.xihale.bangumi.mini.shared.ui.theme.ContentCoverWidth
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.semanticColors
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import top.xihale.bangumi.mini.shared.ui.view.tag.TagItem
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenEditorialCard
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenStatusPill
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenUnobstructedCover

/**
 * 现实人物列表行组件，展示无遮挡头像、简介与职位胶囊。
 *
 * @param display 人物展示数据。
 * @param modifier 外部修饰符。
 * @param avatarModifier 头像额外修饰符（如共享元素转场）。
 * @param showDivider 是否显示底部分割线。
 * @param onClick 点击人物回调，参数为编号与类型。
 */
@Composable
fun MonoLineItemPerson(
    display: ComposeMonoDisplay,
    modifier: Modifier = Modifier,
    avatarModifier: Modifier = Modifier,
    showDivider: Boolean = true,
    onClick: (Long, Int) -> Unit = { _, _ -> },
) {
    val item = display.info
    val starGold = MaterialTheme.semanticColors.starGold

    Row(
        modifier = modifier
            .clickable { onClick(item.mono.id, MonoType.PERSON) }
    ) {
        ZenUnobstructedCover(
            modifier = Modifier
                .padding(ContentMargin)
                .width(ContentCoverWidth)
                .then(avatarModifier),
            model = item.mono.images.displayMediumImage,
            contentDescription = item.mono.displayName,
            shape = MaterialTheme.shapes.medium,
            onClick = { onClick(item.mono.id, MonoType.PERSON) },
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = ContentMargin)
                .padding(end = ContentMargin),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf)
        ) {
            val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
            val subtitleFontSize = MaterialTheme.typography.bodyMedium.fontSize
            val titleText = remember(
                item.mono.nameCN,
                item.mono.name,
                item.mono.comment,
                onSurfaceVariant,
                subtitleFontSize,
                starGold,
            ) {
                buildAnnotatedString {
                    append(item.mono.nameCN.ifBlank { item.mono.name })
                    if (item.mono.nameCN.isNotBlank()) {
                        withSpanStyle(
                            color = onSurfaceVariant,
                            fontWeight = FontWeight.Normal,
                            fontSize = subtitleFontSize
                        ) {
                            append(" ")
                            append(item.mono.name)
                        }
                    }

                    if (item.mono.comment > 0) {
                        withSpanStyle(
                            color = starGold,
                            fontWeight = FontWeight.Medium,
                            fontSize = subtitleFontSize
                        ) {
                            append(" (+${item.mono.comment})")
                        }
                    }
                }
            }
            Text(
                text = titleText,
                style = MaterialTheme.typography.bodyLarge.tabularNums().copy(
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            )

            when {
                item.mono.infobox.isNotEmpty() -> FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                    verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                ) {
                    item.mono.infobox.fastForEach { info ->
                        TagItem(tag = remember(info) { info.displayInfo })
                    }
                }

                item.mono.info.isNotBlank() -> Text(
                    text = item.mono.info,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // 职位信息（只有请求的条目相关的制作人员才有数据）
            if (item.positions.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                    verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                ) {
                    item.positions.fastForEach {
                        ZenStatusPill(
                            text = it.type.cn.ifBlank { it.type.en },
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
        }
    }
    if (showDivider) BgmHorizontalDivider()
}

/**
 * 现实人物网格卡片组件，采用无边框色阶容器与无遮挡头像。
 *
 * 讨论数迁移至底部元信息行，避免角标贴边遮挡肖像。
 *
 * @param item 人物展示数据。
 * @param modifier 外部修饰符。
 * @param avatarModifier 头像额外修饰符（如共享元素转场）。
 * @param onClick 点击人物回调，参数为编号与类型。
 */
@Composable
fun MonoCardItemPerson(
    item: ComposeMonoDisplay,
    modifier: Modifier = Modifier,
    avatarModifier: Modifier = Modifier,
    onClick: (Long, Int) -> Unit = { _, _ -> },
) {
    val mediumShape = MaterialTheme.shapes.medium
    val coverShape = remember(mediumShape) {
        mediumShape.copy(
            bottomStart = CornerSize(0.dp),
            bottomEnd = CornerSize(0.dp)
        )
    }

    ZenEditorialCard(
        modifier = modifier.fillMaxWidth(),
        shape = mediumShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        onClick = { onClick(item.mono.id, MonoType.PERSON) },
    ) {
        ZenUnobstructedCover(
            modifier = Modifier
                .fillMaxWidth()
                .then(avatarModifier),
            model = item.mono.images.displayMediumImage,
            contentDescription = item.mono.displayName,
            aspectRatio = 1f,
            shape = coverShape,
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(ContentMarginHalf),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = item.mono.displayName,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    modifier = Modifier.weight(1f),
                    text = let {
                        val texts = mutableListOf<String>()
                        if (item.mono.type != PersonType.MAIN && item.mono.type != PersonType.UNKNOWN) {
                            texts.add(PersonType.string(item.mono.type))
                        }
                        texts.addAll(item.mono.displayCareer.map { stringResource(it) })
                        texts.joinToString(" · ").ifBlank { item.mono.name }
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (item.mono.comment > 0) {
                    Text(
                        text = stringResource(Res.string.global_comments_cnt, item.mono.comment),
                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
