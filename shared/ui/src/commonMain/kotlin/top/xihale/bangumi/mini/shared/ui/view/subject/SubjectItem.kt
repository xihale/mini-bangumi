package top.xihale.bangumi.mini.shared.ui.view.subject

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEach
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_ep_cnt
import top.xihale.bangumi.mini.core_resource.resources.global_rank_no
import top.xihale.bangumi.mini.core_resource.resources.global_timeline
import top.xihale.bangumi.mini.core_resource.resources.ic_action_calendar_month
import top.xihale.bangumi.mini.core_resource.resources.ic_action_lock
import top.xihale.bangumi.mini.core_resource.resources.subject_content_unavailable
import top.xihale.bangumi.mini.core_resource.resources.subject_content_unavailable_desc
import top.xihale.bangumi.mini.core_resource.resources.subject_rate_count
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.list.ListSubjectType
import top.xihale.bangumi.mini.shared.core.utils.formatDate
import top.xihale.bangumi.mini.shared.core.utils.noNull
import top.xihale.bangumi.mini.shared.core.utils.toFixed
import top.xihale.bangumi.mini.shared.core.utils.toTrimString
import top.xihale.bangumi.mini.shared.data.model.PreviewComposeSubject
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.ListSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.LocalListSubjectParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeRelation
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectInterest
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import top.xihale.bangumi.mini.shared.ui.component.bar.RatingBar
import top.xihale.bangumi.mini.shared.ui.component.button.collectionButtonColors
import top.xihale.bangumi.mini.shared.ui.component.image.InfoImage
import top.xihale.bangumi.mini.shared.ui.component.text.StarColor
import top.xihale.bangumi.mini.shared.ui.theme.ContentCoverWidth
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import top.xihale.bangumi.mini.shared.ui.view.tag.TagItems
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * [SubjectCardItem] 对应的静态骨架占位卡片，保持封面比例、圆角及双行文字占位与真实卡片一致。
 *
 * @param modifier 外部修饰符，通常指定为 `Modifier.width(LayoutGridWidth)`。
 * @param aspectRatio 封面宽高比，默认与 [InfoImage] 保持一致。
 */
@Composable
fun SubjectCardSkeletonItem(
    modifier: Modifier = Modifier,
    aspectRatio: Float = 32 / 45f,
) {
    val placeholderColor = MaterialTheme.colorScheme.surfaceContainerHighest
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio)
                .background(placeholderColor, MaterialTheme.shapes.small),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .height(16.dp)
                .background(placeholderColor, MaterialTheme.shapes.extraSmall),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.45f)
                .height(12.dp)
                .background(placeholderColor, MaterialTheme.shapes.extraSmall),
        )
    }
}

private val RankBadgeShape = RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp)

@Composable
fun SubjectCardItem(
    display: ComposeSubjectRelation,
    modifier: Modifier = Modifier,
    coverModifier: Modifier = Modifier,
    maxLine: Int = 2,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val subject = display.subject
    val quickCollect = LocalSubjectQuickCollect.current
    val resolvedLongClick = onLongClick ?: remember(quickCollect, subject) {
        if (subject.id > 0L) ({ quickCollect(subject) }) else null
    }
    val hasScore = subject.rating.score > 0
    val baseScoreStyle = MaterialTheme.typography.bodyLarge
    val scoreTextStyle = remember(baseScoreStyle, hasScore) {
        baseScoreStyle.copy(
            color = if (hasScore) StarColor else Color.White,
            fontWeight = if (hasScore) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
    val scoreLabel = if (hasScore) {
        remember(subject.rating.score) { subject.rating.score.toFixed(1).toString() }
    } else {
        stringResource(SubjectType.string(subject.type))
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf)
    ) {
        Box(
            Modifier
                .clip(MaterialTheme.shapes.small)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = resolvedLongClick,
                )
        ) {
            InfoImage(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(coverModifier),
                model = subject.images.displayMediumImage,
                shape = MaterialTheme.shapes.small,
                text = scoreLabel,
                textAutoSize = null,
                textStyle = scoreTextStyle,
            )

            if (subject.rating.rank > 0) {
                Text(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 8.dp)
                        .background(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                            RankBadgeShape,
                        )
                        .padding(8.dp, 4.dp),
                    text = stringResource(Res.string.global_rank_no) + " " + subject.rating.rank,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }

            if (subject.relation.isNotBlank()) {
                Text(
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .align(Alignment.TopEnd)
                        .background(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                            RankBadgeShape,
                        )
                        .padding(8.dp, 4.dp),
                    text = subject.relation,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }


        Text(
            text = subject.displayName,
            style = style,
            fontWeight = FontWeight.Medium,
            maxLines = maxLine,
            overflow = TextOverflow.Ellipsis
        )

        val typeLabel = stringResource(SubjectType.string(subject.type))
        val subtitleText = remember(typeLabel, display.relation.displayRelation, display.relation.desc) {
            buildString {
                append(typeLabel)
                append(" ")
                append(display.relation.displayRelation)
                if (display.relation.desc.isNotBlank()) {
                    append(" - ")
                    append(display.relation.desc)
                }
            }
        }
        Text(
            text = subtitleText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * [SubjectLineItem] 对应的静态骨架占位条目，保持封面尺寸、圆角及右侧文本行与真实列表项一致。
 *
 * @param modifier 外部修饰符
 * @param contentPadding 条目内边距
 * @param aspectRatio 封面宽高比，默认与 [InfoImage] 保持一致
 */
@Composable
fun SubjectLineSkeletonItem(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    aspectRatio: Float = 32 / 45f,
) {
    val placeholderColor = MaterialTheme.colorScheme.surfaceContainerHighest
    Row(
        modifier = modifier.padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .width(ContentCoverWidth)
                .aspectRatio(aspectRatio)
                .background(placeholderColor, MaterialTheme.shapes.small),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.82f)
                    .height(18.dp)
                    .background(placeholderColor, MaterialTheme.shapes.extraSmall),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .height(14.dp)
                    .background(placeholderColor, MaterialTheme.shapes.extraSmall),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.65f)
                    .height(14.dp)
                    .background(placeholderColor, MaterialTheme.shapes.extraSmall),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.42f)
                    .height(14.dp)
                    .background(placeholderColor, MaterialTheme.shapes.extraSmall),
            )
        }
    }
}

/**
 * Displays a subject in the standard full-width list layout.
 *
 * @param display The subject and its relation metadata.
 * @param modifier The modifier applied to the list item.
 * @param contentPadding The padding around the item content.
 * @param onClick Handles navigation to the subject detail page.
 * @param onLongClick 长按条目回调，用于快捷修改收藏状态
 */
@Composable
fun SubjectLineItem(
    display: ComposeSubjectRelation,
    modifier: Modifier = Modifier,
    coverModifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val quickCollect = LocalSubjectQuickCollect.current
    val resolvedLongClick = onLongClick ?: if (display.subject != ComposeSubject.Empty && display.subject.id > 0L) {
        { quickCollect(display.subject) }
    } else null

    Row(
        modifier = modifier
            .combinedClickable(
                onClick = onClick,
                onLongClick = resolvedLongClick,
            )
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (display.subject == ComposeSubject.Empty) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = ContentMarginHalf),
                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    modifier = Modifier.size(ContentMargin + ContentMarginHalf),
                    imageVector = vectorResource(Res.drawable.ic_action_lock),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(ContentMarginHalf / 2),
                ) {
                    Text(
                        text = stringResource(Res.string.subject_content_unavailable),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = stringResource(Res.string.subject_content_unavailable_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            val listParam = LocalListSubjectParam.current
            val isUserCollection = listParam.type == ListSubjectType.USER_COLLECTION

            SubjectInfoCover(
                subject = display.subject,
                modifier = coverModifier,
                showDate = !isUserCollection,
                showRankLabel = !isUserCollection,
                showEpsBadge = !isUserCollection,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(ContentMarginHalf / 2)
            ) {
                Text(
                    text = display.subject.displayName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = display.subject.info.ifBlank { display.subject.summary },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Normal,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 24.sp
                )

                when {
                    // 如果在收藏列表，优先展示收藏的数据
                    isUserCollection -> {
                        val showStatusBadge = listParam.collection.collectionType == CollectionType.UNKNOWN
                        SubjectLineCollectionItem(
                            subject = display.subject,
                            showStatusBadge = showStatusBadge,
                            onLongClick = resolvedLongClick,
                            onClick = onClick,
                        )
                    }
                    // 其次展示全站评分
                    display.subject.rating.score > 0 -> {
                        FlowRow(
                            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf / 2, Alignment.CenterVertically),
                            itemVerticalAlignment = Alignment.CenterVertically
                        ) {
                            RatingBar(
                                value = display.subject.rating.score,
                                starSize = 20.dp
                            )

                            Spacer(modifier = Modifier.width(4.dp))

                            Text(
                                text = display.subject.rating.score.toTrimString(),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFFFAA00)
                            )

                            Spacer(modifier = Modifier.width(ContentMarginHalf))

                            // 总评人数
                            if (display.subject.displayRateTotalCount > 0) {
                                Text(
                                    text = stringResource(
                                        Res.string.subject_rate_count,
                                        display.subject.displayRateTotalCount
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubjectLineCollectionItem(
    subject: ComposeSubject,
    showStatusBadge: Boolean,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val collection = subject.interest
    val hasDate = collection.updatedAt > 0

    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
        shape = MaterialTheme.shapes.small,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf)
        ) {
            if (showStatusBadge) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val buttonColors = collectionButtonColors(collection.type)
                    Text(
                        modifier = Modifier
                            .background(buttonColors.containerColor, MaterialTheme.shapes.extraSmall)
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        text = CollectionType.string(subject.type, collection.type),
                        color = buttonColors.contentColor,
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (hasDate) {
                        Spacer(Modifier.weight(1f))
                        CollectionDateText(updatedAt = collection.updatedAt)
                    }
                }
                CollectionRateRow(rate = collection.rate)
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CollectionRateRow(rate = collection.rate)
                    Spacer(Modifier.weight(1f))
                    if (hasDate) {
                        CollectionDateText(updatedAt = collection.updatedAt)
                    }
                }
            }

            // 收藏填写的标签
            if (collection.tags.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                    verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                ) {
                    TagItems(collection.tags, color = MaterialTheme.colorScheme.primary)
                }
            }

            // 收藏填写的吐槽
            if (collection.comment.isNotBlank()) {
                Text(
                    text = collection.comment,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 22.sp
                    )
                )
            }
        }
    }
}

@Composable
private fun CollectionRateRow(rate: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf)
    ) {
        RatingBar(
            value = rate.toDouble(),
            starSize = 16.dp
        )
        if (rate > 0) {
            Text(
                text = "($rate)",
                style = MaterialTheme.typography.bodySmall.copy(
                    color = StarColor,
                    fontWeight = FontWeight.SemiBold
                )
            )
        }
    }
}

@Composable
private fun CollectionDateText(updatedAt: Long) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            modifier = Modifier.size(16.dp),
            imageVector = vectorResource(Res.drawable.ic_action_calendar_month),
            contentDescription = stringResource(Res.string.global_timeline),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = updatedAt.formatDate("yyyy/MM/dd"),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}


/**
 * 人物最近参与的作品 Item
 */
@Composable
fun SubjectWorkItem(
    display: ComposeSubjectRelation,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val quickCollect = LocalSubjectQuickCollect.current
    val resolvedLongClick = onLongClick ?: remember(quickCollect, display.subject) {
        if (display.subject.id > 0L) ({ quickCollect(display.subject) }) else null
    }

    Row(
        modifier = Modifier
            .combinedClickable(
                onClick = onClick,
                onLongClick = resolvedLongClick,
            )
            .then(modifier),
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf)
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(ContentMargin)
        ) {
            InfoImage(
                modifier = Modifier.width(ContentCoverWidth),
                model = display.subject.images.displayMediumImage,
                text = stringResource(SubjectType.string(display.subject.type)),
                textStyle = MaterialTheme.typography.bodySmall,
            )

            Column(Modifier.weight(1f), Arrangement.spacedBy(ContentMarginHalf)) {
                Text(
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    text = display.subject.displayName,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Medium
                    )
                )

                Text(
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    text = display.subject.info.ifBlank { display.subject.summary },
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )

                // 参与作品中的职位
                if (display.positions.isNotEmpty()) FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                    verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                ) {
                    display.positions.fastForEach { item ->
                        Text(
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.small)
                                .padding(vertical = 4.dp, horizontal = 8.dp),
                            text = item.type.cn.ifBlank { item.type.en },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    }
    HorizontalDivider()
}

/**
 * 条目封面组件，支持在右上角展示排名/话数角标以及左下角日期遮罩。
 *
 * @param subject 条目数据
 * @param modifier 外部修饰符
 * @param showDate 是否显示封面左下角发售日期
 * @param showRankLabel 是否在排名角标前显示“排名”文案
 * @param showEpsBadge 无排名时是否回退显示话数角标
 * @param onClick 点击封面回调
 */
@Composable
fun SubjectInfoCover(
    subject: ComposeSubject,
    modifier: Modifier = Modifier,
    showDate: Boolean = true,
    showRankLabel: Boolean = true,
    showEpsBadge: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    Box(modifier = modifier.noNull(onClick) { clickable(onClick = it) }) {
        InfoImage(
            modifier = Modifier.width(ContentCoverWidth),
            model = subject.images.displayMediumImage,
            shape = MaterialTheme.shapes.small,
            text = subject.airtime.date.takeIf { showDate }
        )

        // 右上角文案
        val badgeText = when {
            // 排名
            subject.rating.rank != 0 -> if (showRankLabel) {
                buildString {
                    append(stringResource(Res.string.global_rank_no))
                    append(" ")
                    append(subject.rating.rank)
                }
            } else {
                subject.rating.rank.toString()
            }
            // 话数
            showEpsBadge && subject.eps > 0 -> stringResource(Res.string.global_ep_cnt, subject.eps)
            else -> null
        }

        if (!badgeText.isNullOrBlank()) {
            Text(
                modifier = Modifier
                    .padding(top = 8.dp)
                    .align(Alignment.TopEnd)
                    .background(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                        RankBadgeShape,
                    )
                    .padding(8.dp, 4.dp),
                text = badgeText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimary
            )
        }
    }
}


@Preview
@Composable
fun SubjectItemPreview() {
    PreviewColumn {
        SubjectCardItem(
            modifier = Modifier
                .width(120.dp)
                .padding(ContentMargin),
            display = ComposeSubjectRelation(
                subject = PreviewComposeSubject,
                relation = ComposeRelation(cn = "导演", desc = "制作人")
            ),
            onClick = {}
        )
        HorizontalDivider()

        SubjectLineItem(
            modifier = Modifier
                .fillMaxWidth()
                .padding(ContentMargin),
            display = ComposeSubjectRelation(
                subject = PreviewComposeSubject
            ),
            onClick = {}
        )
        HorizontalDivider()

        CompositionLocalProvider(LocalListSubjectParam provides ListSubjectParam(type = ListSubjectType.USER_COLLECTION)) {
            SubjectLineItem(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(ContentMargin),
                display = ComposeSubjectRelation(
                    subject = PreviewComposeSubject.copy(
                        interest = ComposeSubjectInterest(
                            comment = "测试评论",
                            rate = 7,
                            type = CollectionType.DONE
                        )
                    )
                ),
                onClick = {}
            )
        }
    }
}
