package top.xihale.bangumi.mini.shared.ui.view.zen

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.ic_action_lock
import top.xihale.bangumi.mini.core_resource.resources.ic_action_star
import top.xihale.bangumi.mini.core_resource.resources.subject_content_unavailable
import top.xihale.bangumi.mini.core_resource.resources.zen_collected_at
import top.xihale.bangumi.mini.core_resource.resources.zen_progress_ep
import top.xihale.bangumi.mini.core_resource.resources.zen_progress_ep_open
import top.xihale.bangumi.mini.core_resource.resources.zen_progress_vol
import top.xihale.bangumi.mini.core_resource.resources.zen_progress_vol_open
import top.xihale.bangumi.mini.core_resource.resources.zen_rank_inline
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.utils.formatDate
import top.xihale.bangumi.mini.shared.core.utils.toFixed
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.ui.component.image.StateImage
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.semanticColors
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import top.xihale.bangumi.mini.shared.ui.view.subject.LocalSubjectQuickCollect
import top.xihale.bangumi.mini.shared.ui.view.subject.SubjectQuickCollectButton

private const val ZenPosterAspectRatio = 0.72f
private const val ZenMaxInlineTags = 4
private val ZenMinimalCoverWidth = 56.dp
private val ZenDetailedCoverWidth = 76.dp
private val ZenMetaSeparator = " · "

/**
 * Zen 列表条目的元数据展示开关配置，支持在极简 / 海报 / 详细三种视图间保持一致的信息密度控制。
 *
 * @param showRank 是否以静默内联文字（`#rank`）显示排名；封面右上角始终不叠加角标。
 * @param showScore 是否显示评分；未评分时自动隐藏，不渲染空星占位。
 * @param showProgress 是否显示观看/阅读进度文本及极细进度条。
 * @param showDate 是否显示年份或更新日期。
 * @param showComment 是否在详细卡片中显示吐槽预览（非收藏模式可回退显示简介）。
 * @param showTags 是否在详细卡片中显示精简标签胶囊。
 * @param showStatusBadge 是否显示收藏状态微标签（通常在“全部状态”混合列表中开启）。
 * @param showCollectedAt 是否显示收藏/更新时间（`interest.updatedAt`）。
 * @param preferUserRating 为 true 时优先展示个人评分 `interest.rate`；否则优先展示全站评分 `rating.score`。
 */
@Immutable
data class ComposeZenSubjectDisplayOptions(
    val showRank: Boolean = true,
    val showScore: Boolean = true,
    val showProgress: Boolean = true,
    val showDate: Boolean = true,
    val showComment: Boolean = true,
    val showTags: Boolean = false,
    val showStatusBadge: Boolean = false,
    val showCollectedAt: Boolean = false,
    val preferUserRating: Boolean = true,
) {
    companion object {
        /** 收藏列表默认配置：优先个人评分、收藏时间与吐槽预览。 */
        val CollectionDefault = ComposeZenSubjectDisplayOptions(
            preferUserRating = true,
            showRank = true,
            showComment = true,
            showCollectedAt = true,
        )

        /** 浏览与搜索列表默认配置：优先全站评分与简洁信息。 */
        val BrowseDefault = ComposeZenSubjectDisplayOptions(
            preferUserRating = false,
            showProgress = false,
            showRank = true,
            showComment = true,
            showCollectedAt = false,
        )
    }
}

/**
 * 极简无边框条目行（默认推荐视图）。
 *
 * 去除外框、底部分隔线、封面角标及空五星框，仅保留无遮挡圆角封面、标题与单行静默元数据。
 *
 * @param subject 条目数据。
 * @param onClick 点击整行回调。
 * @param modifier 作用于整行容器的修饰符，可直接挂载共享容器变换（Container Transform）。
 * @param coverModifier 作用于封面容器的修饰符，可直接挂载共享元素变换（Shared Element）。
 * @param contentPadding 行内边距。
 * @param displayOptions 元数据展示开关配置。
 * @param onCoverClick 可选的封面独立点击回调；为 null 时跟随整行 [onClick]。
 * @param onLongClick 可选的长按回调；为 null 时默认唤起快捷收藏弹窗。
 */
@Composable
fun ZenSubjectMinimalItem(
    subject: ComposeSubject,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    coverModifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(
        horizontal = ContentMargin,
        vertical = 10.dp,
    ),
    displayOptions: ComposeZenSubjectDisplayOptions = ComposeZenSubjectDisplayOptions.CollectionDefault,
    onCoverClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val resolvedLongClick = rememberResolvedLongClick(subject, onLongClick)

    if (subject == ComposeSubject.Empty) {
        ZenUnavailableRow(
            modifier = modifier.padding(contentPadding),
            onClick = onClick,
        )
        return
    }

    val scoreText = resolveQuietScoreText(subject, displayOptions)
    val progressInfo = resolveProgressInfo(subject)
    val collectedAtText = resolveCollectedAtText(subject, displayOptions)
    val metaLine = rememberMetaLine(
        subject = subject,
        options = displayOptions,
        progressText = progressInfo?.text,
        includeStatus = displayOptions.showStatusBadge,
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = resolvedLongClick,
            )
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf + 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ZenUnobstructedCover(
            model = subject.images.displaySmallImage,
            contentDescription = subject.displayName,
            width = ZenMinimalCoverWidth,
            shape = MaterialTheme.shapes.small,
            modifier = coverModifier,
            onClick = onCoverClick,
            onLongClick = resolvedLongClick.takeIf { onCoverClick != null },
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    modifier = Modifier.weight(1f),
                    text = subject.displayName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                SubjectQuickCollectButton(subject = subject)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (metaLine.isNotEmpty()) {
                        Text(
                            modifier = Modifier.weight(1f, fill = false),
                            text = metaLine,
                            style = MaterialTheme.typography.labelMedium.tabularNums(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (displayOptions.showScore && scoreText != null) {
                        ZenInlineScore(scoreText = scoreText)
                    }
                }

                if (collectedAtText.isNotEmpty()) {
                    Text(
                        text = collectedAtText,
                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (displayOptions.showProgress && progressInfo != null && progressInfo.fraction > 0f && progressInfo.fraction < 1f) {
                ZenHairlineProgress(
                    fraction = progressInfo.fraction,
                    modifier = Modifier
                        .fillMaxWidth(0.65f)
                        .padding(top = 2.dp),
                )
            }
        }
    }
}

/**
 * 海报优先的垂直网格卡片，适合三列海报墙布局。
 *
 * 封面保持完整无角标遮挡，下方仅保留单行标题与静默评分/进度副行。
 *
 * @param subject 条目数据。
 * @param onClick 点击卡片回调。
 * @param modifier 作用于卡片容器的修饰符，可直接挂载共享容器变换。
 * @param coverModifier 作用于封面容器的修饰符，可直接挂载共享元素变换。
 * @param displayOptions 元数据展示开关配置。
 * @param trailingMetaOverride 可选尾部元数据覆写文本（如推荐人数），当不存在收藏状态标签时优先展示。
 * @param onCoverClick 可选的封面独立点击回调；为 null 时跟随卡片 [onClick]。
 * @param onLongClick 可选的长按回调；为 null 时默认唤起快捷收藏弹窗。
 */
@Composable
fun ZenSubjectGridCard(
    subject: ComposeSubject,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    coverModifier: Modifier = Modifier,
    displayOptions: ComposeZenSubjectDisplayOptions = ComposeZenSubjectDisplayOptions.CollectionDefault,
    trailingMetaOverride: String = "",
    onCoverClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val resolvedLongClick = rememberResolvedLongClick(subject, onLongClick)
    val scoreText = resolveQuietScoreText(subject, displayOptions)
    val progressInfo = resolveProgressInfo(subject)
    val yearText = resolveYearText(subject)
    val collectedAtShort = resolveCollectedAtText(subject, displayOptions, shortYear = true)
    val statusText = if (displayOptions.showStatusBadge && subject.interest.type != CollectionType.UNKNOWN) {
        CollectionType.string(subject.type, subject.interest.type)
    } else {
        ""
    }
    val trailingMeta = when {
        statusText.isNotEmpty() -> statusText
        trailingMetaOverride.isNotEmpty() -> trailingMetaOverride
        displayOptions.showProgress && progressInfo != null && progressInfo.total > 0 -> {
            "${progressInfo.current}/${progressInfo.total}"
        }
        collectedAtShort.isNotEmpty() -> collectedAtShort
        displayOptions.showRank && subject.rating.rank > 0 -> {
            stringResource(Res.string.zen_rank_inline, subject.rating.rank)
        }
        displayOptions.showDate && yearText.isNotEmpty() -> yearText
        else -> ""
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .combinedClickable(
                onClick = onClick,
                onLongClick = resolvedLongClick,
            ),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ZenUnobstructedCover(
            model = subject.images.displayMediumImage,
            contentDescription = subject.displayName,
            width = null,
            shape = MaterialTheme.shapes.medium,
            modifier = coverModifier.fillMaxWidth(),
            onClick = onCoverClick,
            onLongClick = resolvedLongClick.takeIf { onCoverClick != null },
        )

        Text(
            text = subject.displayName,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        if ((displayOptions.showScore && scoreText != null) || trailingMeta.isNotEmpty() || subject.id > 0L) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (displayOptions.showScore && scoreText != null) {
                        ZenInlineScore(scoreText = scoreText)
                    }
                    if (displayOptions.showScore && scoreText != null && trailingMeta.isNotEmpty()) {
                        Text(
                            text = ZenMetaSeparator.trim(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    if (trailingMeta.isNotEmpty()) {
                        Text(
                            modifier = Modifier.weight(1f, fill = false),
                            text = trailingMeta,
                            style = MaterialTheme.typography.labelSmall.tabularNums(),
                            fontWeight = if (statusText.isNotEmpty()) FontWeight.Medium else FontWeight.Normal,
                            color = if (statusText.isNotEmpty()) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                SubjectQuickCollectButton(
                    subject = subject,
                    iconSize = 16.dp,
                )
            }
        }
    }
}

/**
 * 详细无边框色调卡片视图。
 *
 * 使用轻柔的 `surfaceContainerLow` 色调容器替代描边卡片与嵌套评分框，
 * 未评分时不展示空五星占位，吐槽预览最多两行，封面保持完全无遮挡。
 *
 * @param subject 条目数据。
 * @param onClick 点击卡片回调。
 * @param modifier 作用于卡片容器的修饰符，可直接挂载共享容器变换。
 * @param coverModifier 作用于封面容器的修饰符，可直接挂载共享元素变换。
 * @param contentPadding 卡片内部留白。
 * @param displayOptions 元数据展示开关配置。
 * @param onCoverClick 可选的封面独立点击回调；为 null 时跟随卡片 [onClick]。
 * @param onLongClick 可选的长按回调；为 null 时默认唤起快捷收藏弹窗。
 */
@Composable
fun ZenSubjectDetailedItem(
    subject: ComposeSubject,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    coverModifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(ContentMarginHalf + 4.dp),
    displayOptions: ComposeZenSubjectDisplayOptions = ComposeZenSubjectDisplayOptions.CollectionDefault,
    onCoverClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val resolvedLongClick = rememberResolvedLongClick(subject, onLongClick)

    if (subject == ComposeSubject.Empty) {
        ZenUnavailableRow(
            modifier = modifier
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(contentPadding),
            onClick = onClick,
        )
        return
    }

    val scoreText = resolveQuietScoreText(subject, displayOptions)
    val progressInfo = resolveProgressInfo(subject)
    val metaLine = rememberMetaLine(
        subject = subject,
        options = displayOptions,
        progressText = progressInfo?.text,
        includeStatus = displayOptions.showStatusBadge,
    )
    val collectedAtText = resolveCollectedAtText(subject, displayOptions)
    val dateLabel = when {
        collectedAtText.isNotEmpty() -> stringResource(Res.string.zen_collected_at, collectedAtText)
        displayOptions.showDate && subject.interest.updatedAt > 0L -> {
            remember(subject.interest.updatedAt) { subject.interest.updatedAt.formatDate("yyyy/MM/dd") }
        }
        else -> ""
    }
    val previewComment = if (displayOptions.showComment) {
        when {
            subject.interest.comment.isNotBlank() -> subject.interest.comment.trim()
            !displayOptions.preferUserRating && subject.summary.isNotBlank() -> subject.summary.trim()
            else -> ""
        }
    } else {
        ""
    }
    val displayTags = remember(subject.interest.tags, subject.tags, displayOptions.showTags, displayOptions.preferUserRating) {
        if (!displayOptions.showTags) {
            emptyList()
        } else if (subject.interest.tags.isNotEmpty()) {
            subject.interest.tags.take(ZenMaxInlineTags)
        } else if (!displayOptions.preferUserRating) {
            subject.tags.take(ZenMaxInlineTags).map { it.name }
        } else {
            emptyList()
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .combinedClickable(
                onClick = onClick,
                onLongClick = resolvedLongClick,
            )
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf + 4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        ZenUnobstructedCover(
            model = subject.images.displayMediumImage,
            contentDescription = subject.displayName,
            width = ZenDetailedCoverWidth,
            shape = MaterialTheme.shapes.small,
            modifier = coverModifier,
            onClick = onCoverClick,
            onLongClick = resolvedLongClick.takeIf { onCoverClick != null },
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    modifier = Modifier.weight(1f),
                    text = subject.displayName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                SubjectQuickCollectButton(subject = subject)
            }

            if (metaLine.isNotEmpty()) {
                Text(
                    text = metaLine,
                    style = MaterialTheme.typography.labelMedium.tabularNums(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if ((displayOptions.showScore && scoreText != null) || dateLabel.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (displayOptions.showScore && scoreText != null) {
                        ZenInlineScore(scoreText = scoreText)
                    }
                    if (dateLabel.isNotEmpty()) {
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.labelSmall.tabularNums(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (displayOptions.showProgress && progressInfo != null && progressInfo.fraction > 0f && progressInfo.fraction < 1f) {
                ZenHairlineProgress(
                    fraction = progressInfo.fraction,
                    modifier = Modifier.fillMaxWidth(0.72f),
                )
            }

            if (previewComment.isNotEmpty()) {
                Text(
                    text = previewComment,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (displayTags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    displayTags.fastForEach { tag ->
                        Text(
                            modifier = Modifier
                                .background(
                                    MaterialTheme.colorScheme.surfaceContainerHigh,
                                    MaterialTheme.shapes.extraSmall,
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            text = tag,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/**
 * [ZenSubjectMinimalItem] 对应的静态骨架占位行。
 *
 * @param modifier 外部修饰符。
 * @param contentPadding 行内边距。
 */
@Composable
fun ZenSubjectMinimalSkeletonItem(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(
        horizontal = ContentMargin,
        vertical = 10.dp,
    ),
) {
    val placeholder = MaterialTheme.colorScheme.surfaceContainerHighest
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf + 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(ZenMinimalCoverWidth)
                .aspectRatio(ZenPosterAspectRatio)
                .background(placeholder, MaterialTheme.shapes.small),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .height(16.dp)
                    .background(placeholder, MaterialTheme.shapes.extraSmall),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.45f)
                    .height(12.dp)
                    .background(placeholder, MaterialTheme.shapes.extraSmall),
            )
        }
    }
}

/**
 * [ZenSubjectGridCard] 对应的静态骨架占位卡片。
 *
 * @param modifier 外部修饰符。
 */
@Composable
fun ZenSubjectGridSkeletonCard(
    modifier: Modifier = Modifier,
) {
    val placeholder = MaterialTheme.colorScheme.surfaceContainerHighest
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(ZenPosterAspectRatio)
                .background(placeholder, MaterialTheme.shapes.medium),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .height(13.dp)
                .background(placeholder, MaterialTheme.shapes.extraSmall),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.48f)
                .height(11.dp)
                .background(placeholder, MaterialTheme.shapes.extraSmall),
        )
    }
}

/**
 * [ZenSubjectDetailedItem] 对应的静态骨架占位卡片。
 *
 * @param modifier 外部修饰符。
 * @param contentPadding 卡片内部留白。
 */
@Composable
fun ZenSubjectDetailedSkeletonItem(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(ContentMarginHalf + 4.dp),
) {
    val placeholder = MaterialTheme.colorScheme.surfaceContainerHighest
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf + 4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .width(ZenDetailedCoverWidth)
                .aspectRatio(ZenPosterAspectRatio)
                .background(placeholder, MaterialTheme.shapes.small),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.78f)
                    .height(16.dp)
                    .background(placeholder, MaterialTheme.shapes.extraSmall),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.52f)
                    .height(12.dp)
                    .background(placeholder, MaterialTheme.shapes.extraSmall),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .height(12.dp)
                    .background(placeholder, MaterialTheme.shapes.extraSmall),
            )
        }
    }
}

@Composable
private fun ZenInlineScore(scoreText: String) {
    val starColor = MaterialTheme.semanticColors.starGold
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            modifier = Modifier.size(12.dp),
            imageVector = vectorResource(Res.drawable.ic_action_star),
            contentDescription = null,
            tint = starColor,
        )
        Text(
            text = scoreText,
            style = MaterialTheme.typography.labelSmall.tabularNums(),
            fontWeight = FontWeight.SemiBold,
            color = starColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun ZenHairlineProgress(
    fraction: Float,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(2.5.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(2.5.dp)
                .background(MaterialTheme.colorScheme.primary, CircleShape),
        )
    }
}

@Composable
private fun ZenUnavailableRow(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            modifier = Modifier.size(18.dp),
            imageVector = vectorResource(Res.drawable.ic_action_lock),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(Res.string.subject_content_unavailable),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Immutable
private data class ZenProgressInfo(
    val current: Int,
    val total: Int,
    val text: String,
    val fraction: Float,
)

@Composable
private fun resolveProgressInfo(subject: ComposeSubject): ZenProgressInfo? {
    val isBook = subject.type == SubjectType.BOOK
    val current = if (isBook) subject.interest.volStatus else subject.interest.epStatus
    val total = if (isBook) subject.volumes else subject.eps
    if (current <= 0 && total <= 0) return null

    val text = when {
        isBook && total > 0 -> stringResource(Res.string.zen_progress_vol, current, total)
        isBook -> stringResource(Res.string.zen_progress_vol_open, current)
        total > 0 -> stringResource(Res.string.zen_progress_ep, current, total)
        else -> stringResource(Res.string.zen_progress_ep_open, current)
    }
    val fraction = if (total > 0 && current > 0) (current.toFloat() / total.toFloat()) else 0f
    return ZenProgressInfo(current = current, total = total, text = text, fraction = fraction)
}

@Composable
private fun rememberMetaLine(
    subject: ComposeSubject,
    options: ComposeZenSubjectDisplayOptions,
    progressText: String?,
    includeStatus: Boolean,
): String {
    val statusText = if (includeStatus && subject.interest.type != CollectionType.UNKNOWN) {
        CollectionType.string(subject.type, subject.interest.type)
    } else {
        ""
    }
    val yearText = if (options.showDate) resolveYearText(subject) else ""
    val rankText = if (options.showRank && subject.rating.rank > 0) {
        stringResource(Res.string.zen_rank_inline, subject.rating.rank)
    } else {
        ""
    }
    return remember(statusText, progressText, yearText, rankText, options.showProgress) {
        buildList {
            if (statusText.isNotEmpty()) add(statusText)
            if (options.showProgress && !progressText.isNullOrBlank()) add(progressText)
            if (yearText.isNotEmpty()) add(yearText)
            if (rankText.isNotEmpty()) add(rankText)
        }.joinToString(ZenMetaSeparator)
    }
}

private fun resolveQuietScoreText(
    subject: ComposeSubject,
    options: ComposeZenSubjectDisplayOptions,
): String? {
    val userRate = subject.interest.rate
    val siteScore = subject.rating.score
    return when {
        options.preferUserRating && userRate > 0 -> userRate.toString()
        !options.preferUserRating && siteScore > 0.0 -> siteScore.toFixed(1).toString()
        !options.preferUserRating && userRate > 0 -> userRate.toString()
        else -> null
    }
}

private fun resolveYearText(subject: ComposeSubject): String {
    if (subject.airtime.year > 0) return subject.airtime.year.toString()
    val date = subject.airtime.date
    if (date.length >= 4 && date.take(4).all { it.isDigit() }) {
        return date.take(4)
    }
    return ""
}

@Composable
private fun resolveCollectedAtText(
    subject: ComposeSubject,
    options: ComposeZenSubjectDisplayOptions,
    shortYear: Boolean = false,
): String {
    if (!options.showCollectedAt || subject.interest.updatedAt <= 0L) return ""
    return remember(subject.interest.updatedAt, shortYear) {
        val full = subject.interest.updatedAt.formatDate("yyyy/MM/dd")
        if (shortYear && full.length == 10) full.drop(2) else full
    }
}

@Composable
private fun rememberResolvedLongClick(
    subject: ComposeSubject,
    onLongClick: (() -> Unit)?,
): (() -> Unit)? {
    val quickCollect = LocalSubjectQuickCollect.current
    return onLongClick ?: remember(quickCollect, subject) {
        if (subject != ComposeSubject.Empty && subject.id > 0L) {
            { quickCollect(subject) }
        } else {
            null
        }
    }
}
