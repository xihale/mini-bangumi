package top.xihale.bangumi.mini.shared.ui.view.mono

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEach
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_comments_cnt
import top.xihale.bangumi.mini.shared.core.types.MonoCastType
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.utils.clickWithoutRipped
import top.xihale.bangumi.mini.shared.core.utils.withSpanStyle
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMonoDisplay
import top.xihale.bangumi.mini.shared.ui.component.divider.BgmHorizontalDivider
import top.xihale.bangumi.mini.shared.ui.component.image.InfoImage
import top.xihale.bangumi.mini.shared.ui.component.image.StateImage
import top.xihale.bangumi.mini.shared.ui.component.text.StarColor
import top.xihale.bangumi.mini.shared.ui.theme.ContentCoverWidth
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.view.tag.TagItem
import org.jetbrains.compose.resources.stringResource


@Composable
fun MonoLineItemCharacter(
    display: ComposeMonoDisplay,
    modifier: Modifier = Modifier,
    avatarModifier: Modifier = Modifier,
    showDivider: Boolean = true,
    onClick: (Long, Int) -> Unit = { _, _ -> },
) {
    val item = display.info

    Row(
        modifier = modifier
            .clickable { onClick(item.mono.id, MonoType.CHARACTER) }
    ) {
        InfoImage(
            modifier = Modifier
                .padding(ContentMargin)
                .width(ContentCoverWidth)
                .then(avatarModifier),
            model = item.mono.images.displayMediumImage,
            text = MonoCastType.string(item.type),
            onClick = { onClick(item.mono.id, MonoType.CHARACTER) }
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
                subtitleFontSize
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
                            color = StarColor,
                            fontWeight = FontWeight.Normal,
                            fontSize = subtitleFontSize
                        ) {
                            append(" (+${item.mono.comment})")
                        }
                    }
                }
            }
            Text(
                text = titleText,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
            )

            when {
                // 信息
                item.mono.infobox.isNotEmpty() -> FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                    verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                ) {
                    item.mono.infobox.fastForEach { info ->
                        TagItem(tag = remember(info) { info.displayInfo })
                    }
                }
                // 信息
                item.mono.info.isNotBlank() -> Text(
                    text = item.mono.info,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // CV 信息（只有请求的条目相关的角色才有数据）
            if (item.actors.isNotEmpty()) {
                item.actors.fastForEach {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickWithoutRipped { onClick(it.id, MonoType.PERSON) },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf)
                    ) {
                        StateImage(
                            modifier = Modifier.size(44.dp),
                            model = it.images.displayMediumImage,
                            shape = MaterialTheme.shapes.small,
                            alignment = Alignment.TopCenter
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf)
                        ) {
                            Text(
                                text = it.nameCN.ifBlank { it.name },
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "CV",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }
    }
    if (showDivider) BgmHorizontalDivider()
}


@Composable
fun MonoCardItemCharacter(
    item: ComposeMonoDisplay,
    modifier: Modifier = Modifier,
    avatarModifier: Modifier = Modifier,
    onClick: (Long, Int) -> Unit = { _, _ -> },
) {
    val smallShape = MaterialTheme.shapes.small
    val extraSmallShape = MaterialTheme.shapes.extraSmall
    val coverShape = remember(smallShape) {
        smallShape.copy(
            bottomStart = CornerSize(0.dp),
            bottomEnd = CornerSize(0.dp)
        )
    }
    val commentBadgeShape = remember(extraSmallShape) {
        extraSmallShape.copy(
            bottomStart = CornerSize(0.dp),
            topEnd = CornerSize(0.dp),
            bottomEnd = CornerSize(0.dp)
        )
    }

    OutlinedCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        onClick = { onClick(item.mono.id, MonoType.CHARACTER) }
    ) {
        InfoImage(
            modifier = Modifier
                .fillMaxWidth()
                .then(avatarModifier),
            model = item.mono.images.displayMediumImage,
            aspectRatio = 1f,
            shape = coverShape
        ) {
            if (item.mono.comment > 0) {
                Text(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .background(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            shape = commentBadgeShape
                        )
                        .padding(paddingValues = PaddingValues(vertical = 1.dp, horizontal = 4.dp)),
                    text = stringResource(Res.string.global_comments_cnt, item.mono.comment),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                    color = StarColor
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(ContentMarginHalf),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf / 2)
        ) {
            Text(
                text = item.mono.displayName,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )

            Text(
                text = if (item.mono.role != MonoCastType.UNKNOWN) MonoCastType.string(item.mono.role) else item.mono.name,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
