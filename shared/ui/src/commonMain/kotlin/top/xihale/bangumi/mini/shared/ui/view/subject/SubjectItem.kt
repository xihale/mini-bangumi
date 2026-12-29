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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEach
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_ep_cnt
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
import top.xihale.bangumi.mini.shared.data.model.PreviewComposeSubject
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.ListSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.LocalListSubjectParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeRelation
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectInterest
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import top.xihale.bangumi.mini.shared.ui.component.bar.RatingBar
import top.xihale.bangumi.mini.shared.ui.component.button.collectionButtonColors
import top.xihale.bangumi.mini.shared.ui.theme.ContentCoverWidth
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import top.xihale.bangumi.mini.shared.ui.theme.semanticColors
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import top.xihale.bangumi.mini.shared.ui.view.tag.TagItems
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenEditorialCard
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenRankPill
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenScoreBadge
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenStatusPill
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenUnobstructedCover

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

/**
 * 网格视图中的条目卡片组件，采用无遮挡 3:4 封面与底部元信息行。
 *
 * @param display 条目及关联信息展示模型。
 * @param modifier 外部修饰符。
 * @param coverModifier 封面附加修饰符（如共享元素过渡）。
 * @param maxLine 标题最大行数。
 * @param style 标题文字样式。
 * @param collectionType 可选收藏状态，非 [CollectionType.UNKNOWN] 时在底部元信息行渲染状态胶囊。
 * @param onLongClick 可选长按回调，默认触发全局快捷收藏。
 * @param onClick 点击卡片回调。
 */
@Composable
fun SubjectCardItem(
    display: ComposeSubjectRelation,
    modifier: Modifier = Modifier,
    coverModifier: Modifier = Modifier,
    maxLine: Int = 2,
    style: TextStyle = MaterialTheme.typography.titleSmall,
    @CollectionType collectionType: Int = CollectionType.UNKNOWN,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val subject = display.subject
    val quickCollect = LocalSubjectQuickCollect.current
    val resolvedLongClick = onLongClick ?: remember(quickCollect, subject) {
        if (subject.id > 0L) ({ quickCollect(subject) }) else null
    }
    val hasScore = subject.rating.score > 0
    val scoreLabel = if (hasScore) {
        remember(subject.rating.score) { subject.rating.score.toFixed(1).toString() }
    } else {
        null
    }

    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .combinedClickable(
                onClick = onClick,
                onLongClick = resolvedLongClick,
            ),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        ZenUnobstructedCover(
            modifier = Modifier
                .fillMaxWidth()
                .then(coverModifier),
            model = subject.images.displayMediumImage,
            contentDescription = subject.displayName,
            shape = MaterialTheme.shapes.medium,
        )

        Text(
            text = subject.displayName,
            style = style,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = maxLine,
            overflow = TextOverflow.Ellipsis,
        )

        val hasCollectionBadge = collectionType != CollectionType.UNKNOWN
        val hasRelationMeta = subject.relation.isNotBlank() ||
            display.relation.displayRelation.isNotBlank() ||
            display.relation.desc.isNotBlank()
        val typeLabel = stringResource(SubjectType.string(subject.type))
        val subtitleText = remember(
            typeLabel,
            subject.relation,
            display.relation.displayRelation,
            display.relation.desc,
        ) {
            buildString {
                if (subject.relation.isNotBlank()) {
                    append(subject.relation)
                } else {
                    append(typeLabel)
                }
                if (display.relation.displayRelation.isNotBlank()) {
                    append(" · ")
                    append(display.relation.displayRelation)
                }
                if (display.relation.desc.isNotBlank()) {
                    append(" · ")
                    append(display.relation.desc)
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (scoreLabel != null) {
                    ZenScoreBadge(scoreText = scoreLabel)
                }
                if (hasCollectionBadge) {
                    val buttonColors = collectionButtonColors(collectionType)
                    ZenStatusPill(
                        text = CollectionType.string(subject.type, collectionType),
                        containerColor = buttonColors.containerColor,
                        contentColor = buttonColors.contentColor,
                    )
                }
                if (!hasCollectionBadge || hasRelationMeta) {
                    Text(
                        modifier = Modifier.weight(1f),
                        text = subtitleText,
                        style = MaterialTheme.typography.labelMedium.tabularNums(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            SubjectQuickCollectButton(
                subject = subject,
                isCollected = hasCollectionBadge || subject.interest.type != CollectionType.UNKNOWN,
                iconSize = 16.dp,
            )
        }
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
                showDate = false,
                showRankLabel = false,
                showEpsBadge = false,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(ContentMarginHalf / 2)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Text(
                        modifier = Modifier.weight(1f),
                        text = display.subject.displayName,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    SubjectQuickCollectButton(subject = display.subject)
                }

                val metaText = if (!isUserCollection) {
                    val epsText = if (display.subject.eps > 0) {
                        stringResource(Res.string.global_ep_cnt, display.subject.eps)
                    } else ""
                    listOf(display.subject.airtime.date, epsText)
                        .filter { it.isNotBlank() }
                        .joinToString(" · ")
                        .ifBlank { display.subject.info.ifBlank { display.subject.summary } }
                } else {
                    display.subject.info.ifBlank { display.subject.summary }
                }

                if (metaText.isNotBlank()) {
                    Text(
                        text = metaText,
                        style = MaterialTheme.typography.bodySmall.tabularNums(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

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
                    // 其次展示统一评分胶囊、排名胶囊与评分人数
                    display.subject.rating.score > 0 || display.subject.rating.rank != 0 -> {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf / 2, Alignment.CenterVertically),
                            itemVerticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (display.subject.rating.score > 0) {
                                ZenScoreBadge(
                                    scoreText = display.subject.rating.score.toFixed(1).toString(),
                                )
                            }
                            if (display.subject.rating.rank != 0) {
                                ZenRankPill(rankText = display.subject.rating.rank.toString())
                            }
                            if (display.subject.displayRateTotalCount > 0) {
                                Text(
                                    text = stringResource(
                                        Res.string.subject_rate_count,
                                        display.subject.displayRateTotalCount
                                    ),
                                    style = MaterialTheme.typography.labelMedium.tabularNums(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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

    ZenEditorialCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
        shape = MaterialTheme.shapes.medium,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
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
                    ZenStatusPill(
                        text = CollectionType.string(subject.type, collection.type),
                        containerColor = buttonColors.containerColor,
                        contentColor = buttonColors.contentColor,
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
                style = MaterialTheme.typography.labelMedium.tabularNums().copy(
                    color = MaterialTheme.semanticColors.starGold,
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
            modifier = Modifier.size(14.dp),
            imageVector = vectorResource(Res.drawable.ic_action_calendar_month),
            contentDescription = stringResource(Res.string.global_timeline),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = updatedAt.formatDate("yyyy/MM/dd"),
            style = MaterialTheme.typography.labelMedium.tabularNums(),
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
            ZenUnobstructedCover(
                modifier = Modifier.width(ContentCoverWidth),
                model = display.subject.images.displayMediumImage,
                contentDescription = display.subject.displayName,
                shape = MaterialTheme.shapes.medium,
            )

            Column(Modifier.weight(1f), Arrangement.spacedBy(ContentMarginHalf)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Text(
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        text = display.subject.displayName,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    SubjectQuickCollectButton(subject = display.subject)
                }

                Text(
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    text = display.subject.info.ifBlank { display.subject.summary },
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )

                // 参与作品中的职位
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                    verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                ) {
                    ZenStatusPill(
                        text = stringResource(SubjectType.string(display.subject.type)),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    display.positions.fastForEach { item ->
                        ZenStatusPill(
                            text = item.type.cn.ifBlank { item.type.en },
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
        }
    }
}

/**
 * 条目无遮挡封面组件。
 *
 * 保持向后兼容的参数签名，但统一使用 [ZenUnobstructedCover] 渲染干净的 3:4 原画海报与色调占位符，
 * 避免大面积角标遮挡封面。
 *
 * @param subject 条目数据。
 * @param modifier 外部修饰符。
 * @param showDate 兼容保留参数（日期已迁入元信息行）。
 * @param showRankLabel 兼容保留参数（排名已迁入元信息行）。
 * @param showEpsBadge 兼容保留参数（话数已迁入元信息行）。
 * @param onClick 点击封面回调。
 */
@Composable
fun SubjectInfoCover(
    subject: ComposeSubject,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") showDate: Boolean = true,
    @Suppress("UNUSED_PARAMETER") showRankLabel: Boolean = true,
    @Suppress("UNUSED_PARAMETER") showEpsBadge: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    ZenUnobstructedCover(
        modifier = modifier
            .width(ContentCoverWidth)
            .noNull(onClick) { clickable(onClick = it) },
        model = subject.images.displayMediumImage,
        contentDescription = subject.displayName,
        shape = MaterialTheme.shapes.medium,
    )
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
