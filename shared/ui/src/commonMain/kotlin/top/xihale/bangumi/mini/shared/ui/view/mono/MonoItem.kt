package top.xihale.bangumi.mini.shared.ui.view.mono

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_comments_cnt
import top.xihale.bangumi.mini.shared.core.types.MonoCastType
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.types.PersonType
import top.xihale.bangumi.mini.shared.core.utils.clickWithoutRipped
import top.xihale.bangumi.mini.shared.core.utils.withSpanStyle
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMono
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMonoDisplay
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposePersonPosition
import top.xihale.bangumi.mini.shared.ui.component.divider.BgmHorizontalDivider
import top.xihale.bangumi.mini.shared.ui.component.image.StateImage
import top.xihale.bangumi.mini.shared.ui.kts.monoCastTypeLabelRes
import top.xihale.bangumi.mini.shared.ui.kts.personTypeLabelRes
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
 * Displays a character or person in the standard full-width list layout.
 *
 * @param item The character or person display data.
 * @param modifier The modifier applied to the item.
 * @param avatarModifier Optional modifier applied to the avatar image for shared element transitions.
 * @param showDivider Whether to draw the standard separator below the item.
 * @param onClick Handles navigation to the selected character or person.
 */
@Composable
fun MonoLineItem(
    item: ComposeMonoDisplay,
    modifier: Modifier = Modifier,
    avatarModifier: Modifier = Modifier,
    showDivider: Boolean = true,
    onClick: (Long, Int) -> Unit = { _, _ -> },
) {
    if (item.type != MonoType.CHARACTER && item.type != MonoType.PERSON) return

    val info = item.info
    val starGold = MaterialTheme.semanticColors.starGold

    Row(
        modifier = modifier
            .clickable { onClick(info.mono.id, item.type) }
    ) {
        ZenUnobstructedCover(
            modifier = Modifier
                .padding(ContentMargin)
                .width(ContentCoverWidth)
                .then(avatarModifier),
            model = info.mono.images.displayMediumImage,
            contentDescription = info.mono.displayName,
            shape = MaterialTheme.shapes.medium,
            onClick = { onClick(info.mono.id, item.type) },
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
                info.mono.nameCN,
                info.mono.name,
                info.mono.comment,
                onSurfaceVariant,
                subtitleFontSize,
                starGold,
            ) {
                buildAnnotatedString {
                    append(info.mono.nameCN.ifBlank { info.mono.name })
                    if (info.mono.nameCN.isNotBlank()) {
                        withSpanStyle(
                            color = onSurfaceVariant,
                            fontWeight = FontWeight.Normal,
                            fontSize = subtitleFontSize
                        ) {
                            append(" ")
                            append(info.mono.name)
                        }
                    }

                    if (info.mono.comment > 0) {
                        withSpanStyle(
                            color = starGold,
                            fontWeight = FontWeight.Medium,
                            fontSize = subtitleFontSize
                        ) {
                            append(" (+${info.mono.comment})")
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            ) {
                Text(
                    modifier = Modifier.weight(1f),
                    text = titleText,
                    style = MaterialTheme.typography.bodyLarge.tabularNums().copy(
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                )
                if (item.type == MonoType.CHARACTER && info.type != MonoCastType.UNKNOWN) {
                    val roleLabel = stringResource(monoCastTypeLabelRes(info.type))
                    if (roleLabel.isNotBlank()) {
                        ZenStatusPill(
                            text = roleLabel,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }

            when {
                info.mono.infobox.isNotEmpty() -> FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                    verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                ) {
                    info.mono.infobox.fastForEach { entry ->
                        TagItem(tag = remember(entry) { entry.displayInfo })
                    }
                }

                info.mono.info.isNotBlank() -> Text(
                    text = info.mono.info,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            when (item.type) {
                MonoType.CHARACTER -> MonoCharacterActors(
                    actors = info.actors,
                    onClick = onClick,
                )

                MonoType.PERSON -> MonoPersonPositions(
                    positions = info.positions,
                )
            }
        }
    }
    if (showDivider) BgmHorizontalDivider()
}

/**
 * Displays a character or person in the compact card layout.
 *
 * @param item The character or person display data.
 * @param modifier The modifier applied to the card.
 * @param avatarModifier Optional modifier applied to the avatar image for shared element transitions.
 * @param onClick Handles navigation to the selected character or person.
 */
@Composable
fun MonoCardItem(
    item: ComposeMonoDisplay,
    modifier: Modifier = Modifier,
    avatarModifier: Modifier = Modifier,
    onClick: (Long, Int) -> Unit = { _, _ -> },
) {
    if (item.type != MonoType.CHARACTER && item.type != MonoType.PERSON) return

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
        onClick = { onClick(item.mono.id, item.type) },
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
                    text = monoCardSubtitle(item),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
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

/**
 * 渲染角色关联的声优（CV）列表行。
 *
 * @param actors 关联声优列表。
 * @param onClick 点击声优回调，参数为人物编号与 [MonoType.PERSON]。
 */
@Composable
private fun MonoCharacterActors(
    actors: ImmutableList<ComposeMono>,
    onClick: (Long, Int) -> Unit,
) {
    if (actors.isEmpty()) return

    // CV 信息（只有请求的条目相关的角色才有数据）
    actors.fastForEach { actor ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickWithoutRipped { onClick(actor.id, MonoType.PERSON) },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf)
        ) {
            StateImage(
                modifier = Modifier.size(44.dp),
                model = actor.images.displayMediumImage,
                shape = MaterialTheme.shapes.small,
                alignment = Alignment.TopCenter
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(ContentMarginHalf / 2)
            ) {
                Text(
                    text = actor.nameCN.ifBlank { actor.name },
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "CV",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

/**
 * 渲染现实人物关联的职位胶囊列表。
 *
 * @param positions 职位信息列表。
 */
@Composable
private fun MonoPersonPositions(
    positions: ImmutableList<ComposePersonPosition>,
) {
    if (positions.isEmpty()) return

    // 职位信息（只有请求的条目相关的制作人员才有数据）
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        positions.fastForEach { position ->
            ZenStatusPill(
                text = position.type.cn.ifBlank { position.type.en },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

/**
 * 计算角色或人物卡片底部的副标题文本。
 *
 * @param item 角色或人物展示数据。
 */
@Composable
private fun monoCardSubtitle(item: ComposeMonoDisplay): String {
    return when (item.type) {
        MonoType.CHARACTER -> {
            if (item.mono.role != MonoCastType.UNKNOWN) {
                stringResource(monoCastTypeLabelRes(item.mono.role))
            } else {
                item.mono.name
            }
        }

        MonoType.PERSON -> {
            val texts = mutableListOf<String>()
            if (item.mono.type != PersonType.MAIN && item.mono.type != PersonType.UNKNOWN) {
                texts.add(stringResource(personTypeLabelRes(item.mono.type)))
            }
            texts.addAll(item.mono.displayCareer.map { stringResource(it) })
            texts.joinToString(" · ").ifBlank { item.mono.name }
        }

        else -> ""
    }
}
