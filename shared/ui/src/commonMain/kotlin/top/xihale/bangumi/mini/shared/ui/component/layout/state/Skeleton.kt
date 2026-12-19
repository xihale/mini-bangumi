package top.xihale.bangumi.mini.shared.ui.component.layout.state

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.shared.ui.component.divider.BgmHorizontalDivider
import top.xihale.bangumi.mini.shared.ui.component.space.LayoutGridWidth
import top.xihale.bangumi.mini.shared.ui.theme.ContentCoverWidth
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginGrid
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.view.subject.SubjectCardSkeletonItem

/**
 * 静态骨架基础矩形色块，避免冷启动期间使用无限动画带来额外开销。
 *
 * @param modifier 外部修饰符，通常用于指定宽高或权重
 * @param shape 色块圆角形状
 * @param color 占位填充色，默认使用 [MaterialTheme.colorScheme] 的 `surfaceContainerHighest`
 */
@Composable
fun SkeletonBox(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.extraSmall,
    color: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
) {
    Box(
        modifier = modifier.background(color = color, shape = shape),
    )
}

/**
 * 静态骨架单行文字占位条。
 *
 * @param modifier 外部修饰符
 * @param height 文字条高度
 * @param fraction 相对于父容器可用宽度的占比（0f..1f）
 * @param shape 占位条圆角形状
 * @param color 占位填充色
 */
@Composable
fun SkeletonLine(
    modifier: Modifier = Modifier,
    height: Dp = 14.dp,
    fraction: Float = 1f,
    shape: Shape = MaterialTheme.shapes.extraSmall,
    color: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
) {
    SkeletonBox(
        modifier = modifier
            .fillMaxWidth(fraction)
            .height(height),
        shape = shape,
        color = color,
    )
}

/**
 * 静态骨架圆形占位，适用于头像或圆形图标。
 *
 * @param size 圆形直径
 * @param modifier 外部修饰符
 * @param color 占位填充色
 */
@Composable
fun SkeletonCircle(
    size: Dp,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
) {
    SkeletonBox(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = color,
    )
}

/**
 * 静态骨架分区标题栏，与通用 `SectionTitle` 行结构保持一致。
 *
 * @param modifier 外部修饰符
 * @param titleWidth 左侧标题占位宽度
 * @param titleHeight 左侧标题占位高度
 * @param showTrailing 是否显示右侧“更多”占位条
 * @param trailingWidth 右侧占位条宽度
 * @param contentPadding 标题栏内边距
 */
@Composable
fun SkeletonSectionHeader(
    modifier: Modifier = Modifier,
    titleWidth: Dp = 96.dp,
    titleHeight: Dp = 20.dp,
    showTrailing: Boolean = true,
    trailingWidth: Dp = 44.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = ContentMargin, vertical = ContentMarginHalf),
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SkeletonBox(
            modifier = Modifier
                .width(titleWidth)
                .height(titleHeight),
            shape = MaterialTheme.shapes.extraSmall,
        )
        if (showTrailing) {
            SkeletonBox(
                modifier = Modifier
                    .width(trailingWidth)
                    .height(14.dp),
                shape = MaterialTheme.shapes.extraSmall,
            )
        }
    }
}

/**
 * 横向裁剪的静态骨架标签/筛选条占位行。
 *
 * @param modifier 外部修饰符
 * @param count 标签占位数量
 * @param chipWidth 单个标签基础宽度
 * @param chipHeight 单个标签高度
 * @param contentPadding 整行内边距
 * @param spacing 标签之间的水平间距
 */
@Composable
fun SkeletonChipRow(
    modifier: Modifier = Modifier,
    count: Int = 5,
    chipWidth: Dp = 64.dp,
    chipHeight: Dp = 32.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = ContentMargin, vertical = ContentMarginHalf),
    spacing: Dp = ContentMarginHalf,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds(),
    ) {
        Row(
            modifier = Modifier
                .wrapContentWidth(align = Alignment.Start, unbounded = true)
                .padding(contentPadding),
            horizontalArrangement = Arrangement.spacedBy(spacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(count) { index ->
                val widthFactor = if (index % 2 == 0) 1f else 1.2f
                SkeletonBox(
                    modifier = Modifier
                        .width(chipWidth * widthFactor)
                        .height(chipHeight),
                    shape = MaterialTheme.shapes.small,
                )
            }
        }
    }
}

/**
 * 横向裁剪的条目卡片骨架行，复用 [SubjectCardSkeletonItem] 并保持卡片宽度不被压缩。
 *
 * @param modifier 外部修饰符
 * @param count 渲染的骨架卡片数量
 * @param cardWidth 单张卡片宽度
 * @param aspectRatio 封面宽高比
 * @param contentPadding 整行内边距
 * @param spacing 卡片之间的水平间距
 */
@Composable
fun SkeletonSubjectCardRow(
    modifier: Modifier = Modifier,
    count: Int = 4,
    cardWidth: Dp = LayoutGridWidth,
    aspectRatio: Float = 32 / 45f,
    contentPadding: PaddingValues = PaddingValues(horizontal = ContentMargin, vertical = ContentMarginHalf),
    spacing: Dp = ContentMargin,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds(),
    ) {
        Row(
            modifier = Modifier
                .wrapContentWidth(align = Alignment.Start, unbounded = true)
                .padding(contentPadding),
            horizontalArrangement = Arrangement.spacedBy(spacing),
        ) {
            repeat(count) {
                SubjectCardSkeletonItem(
                    modifier = Modifier.width(cardWidth),
                    aspectRatio = aspectRatio,
                )
            }
        }
    }
}

/**
 * 非滚动的多列条目卡片骨架网格，可安全嵌入 `Column` 或 `LazyColumn` 的单项中。
 *
 * @param modifier 外部修饰符
 * @param columns 每行卡片列数
 * @param rows 渲染的行数
 * @param aspectRatio 封面宽高比
 * @param contentPadding 网格外围内边距
 * @param horizontalSpacing 卡片列间距
 * @param verticalSpacing 卡片行间距
 */
@Composable
fun SkeletonSubjectGrid(
    modifier: Modifier = Modifier,
    columns: Int = 3,
    rows: Int = 3,
    aspectRatio: Float = 32 / 45f,
    contentPadding: PaddingValues = PaddingValues(horizontal = ContentMargin, vertical = ContentMarginHalf),
    horizontalSpacing: Dp = ContentMarginGrid,
    verticalSpacing: Dp = ContentMargin,
) {
    val safeColumns = columns.coerceAtLeast(1)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
    ) {
        repeat(rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
            ) {
                repeat(safeColumns) {
                    SubjectCardSkeletonItem(
                        modifier = Modifier.weight(1f),
                        aspectRatio = aspectRatio,
                    )
                }
            }
        }
    }
}

/**
 * 通用列表项静态骨架，适用于动态、话题、好友、消息列表、通知、目录等场景。
 *
 * @param modifier 外部修饰符
 * @param mediaSize 左侧头像或缩略图尺寸
 * @param mediaShape 左侧头像或缩略图形状
 * @param showMedia 是否显示左侧头像或缩略图占位
 * @param lineCount 右侧文字占位行数（1..4）
 * @param showTrailing 是否显示右侧辅助占位条
 * @param contentPadding 条目内边距
 */
@Composable
fun SkeletonListItem(
    modifier: Modifier = Modifier,
    mediaSize: Dp = 44.dp,
    mediaShape: Shape = CircleShape,
    showMedia: Boolean = true,
    lineCount: Int = 2,
    showTrailing: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(
        horizontal = ContentMargin,
        vertical = ContentMarginHalf + 4.dp,
    ),
) {
    val safeLines = lineCount.coerceIn(1, 4)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(ContentMargin),
        verticalAlignment = Alignment.Top,
    ) {
        if (showMedia) {
            SkeletonBox(
                modifier = Modifier.size(mediaSize),
                shape = mediaShape,
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            SkeletonLine(height = 16.dp, fraction = 0.62f)
            if (safeLines >= 2) {
                SkeletonLine(height = 14.dp, fraction = 0.92f)
            }
            if (safeLines >= 3) {
                SkeletonLine(height = 14.dp, fraction = 0.74f)
            }
            if (safeLines >= 4) {
                SkeletonLine(height = 12.dp, fraction = 0.42f)
            }
        }
        if (showTrailing) {
            SkeletonBox(
                modifier = Modifier
                    .width(44.dp)
                    .height(18.dp),
                shape = MaterialTheme.shapes.extraSmall,
            )
        }
    }
}

/**
 * 由多条 [SkeletonListItem] 组成的静态垂直骨架列表。
 *
 * @param modifier 外部修饰符
 * @param count 条目数量
 * @param showDivider 是否在条目之间绘制分割线
 * @param showMedia 是否显示左侧头像或缩略图占位
 * @param mediaSize 左侧头像或缩略图尺寸
 * @param mediaShape 左侧头像或缩略图形状
 * @param lineCount 每条右侧文字占位行数
 * @param showTrailing 是否显示右侧辅助占位条
 * @param itemContentPadding 单条内边距
 * @param contentPadding 整体列表外边距
 */
@Composable
fun SkeletonList(
    modifier: Modifier = Modifier,
    count: Int = 8,
    showDivider: Boolean = true,
    showMedia: Boolean = true,
    mediaSize: Dp = 44.dp,
    mediaShape: Shape = CircleShape,
    lineCount: Int = 2,
    showTrailing: Boolean = false,
    itemContentPadding: PaddingValues = PaddingValues(
        horizontal = ContentMargin,
        vertical = ContentMarginHalf + 4.dp,
    ),
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding),
    ) {
        repeat(count) { index ->
            SkeletonListItem(
                mediaSize = mediaSize,
                mediaShape = mediaShape,
                showMedia = showMedia,
                lineCount = lineCount,
                showTrailing = showTrailing,
                contentPadding = itemContentPadding,
            )
            if (showDivider && index < count - 1) {
                BgmHorizontalDivider()
            }
        }
    }
}

/**
 * 设置页行列表静态骨架，包含可选图标、标题/副标题及右侧控件占位。
 *
 * @param modifier 外部修饰符
 * @param count 设置项占位数量
 * @param showIcon 是否显示左侧图标占位
 * @param showSubtitle 是否显示副标题占位行
 * @param showTrailing 是否显示右侧开关或箭头占位
 * @param showDivider 是否在设置项之间绘制分割线
 * @param contentPadding 整体列表外边距
 */
@Composable
fun SkeletonSettingsList(
    modifier: Modifier = Modifier,
    count: Int = 8,
    showIcon: Boolean = true,
    showSubtitle: Boolean = true,
    showTrailing: Boolean = true,
    showDivider: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding),
    ) {
        repeat(count) { index ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ContentMargin, vertical = ContentMarginHalf + 6.dp),
                horizontalArrangement = Arrangement.spacedBy(ContentMargin),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showIcon) {
                    SkeletonBox(
                        modifier = Modifier.size(24.dp),
                        shape = MaterialTheme.shapes.extraSmall,
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(ContentMarginHalf / 2),
                ) {
                    val titleFraction = if (index % 2 == 0) 0.44f else 0.36f
                    SkeletonLine(height = 16.dp, fraction = titleFraction)
                    if (showSubtitle) {
                        val subtitleFraction = if (index % 3 == 0) 0.78f else 0.60f
                        SkeletonLine(height = 12.dp, fraction = subtitleFraction)
                    }
                }
                if (showTrailing) {
                    SkeletonBox(
                        modifier = Modifier
                            .width(36.dp)
                            .height(20.dp),
                        shape = MaterialTheme.shapes.small,
                    )
                }
            }
            if (showDivider && index < count - 1) {
                BgmHorizontalDivider()
            }
        }
    }
}

/**
 * 详情页头部及正文分区静态骨架，适用于条目、人物、角色、目录等详情页。
 *
 * @param modifier 外部修饰符
 * @param coverWidth 左侧封面宽度
 * @param coverAspectRatio 封面宽高比
 * @param showChips 是否在头部下方显示标签占位行
 * @param sectionCount 下方正文区块占位数量
 * @param contentPadding 整体内边距
 */
@Composable
fun SkeletonDetailHeader(
    modifier: Modifier = Modifier,
    coverWidth: Dp = ContentCoverWidth + 16.dp,
    coverAspectRatio: Float = 32 / 45f,
    showChips: Boolean = true,
    sectionCount: Int = 2,
    contentPadding: PaddingValues = PaddingValues(ContentMargin),
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(ContentMargin),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ContentMargin),
            verticalAlignment = Alignment.Top,
        ) {
            SkeletonBox(
                modifier = Modifier
                    .width(coverWidth)
                    .aspectRatio(coverAspectRatio),
                shape = MaterialTheme.shapes.small,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            ) {
                SkeletonLine(height = 20.dp, fraction = 0.88f)
                SkeletonLine(height = 14.dp, fraction = 0.60f)
                Spacer(modifier = Modifier.height(ContentMarginHalf / 2))
                SkeletonLine(height = 12.dp, fraction = 0.72f)
                SkeletonLine(height = 12.dp, fraction = 0.56f)
                SkeletonLine(height = 12.dp, fraction = 0.44f)
            }
        }

        if (showChips) {
            SkeletonChipRow(
                contentPadding = PaddingValues(0.dp),
            )
        }

        repeat(sectionCount) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            ) {
                SkeletonSectionHeader(
                    showTrailing = false,
                    contentPadding = PaddingValues(0.dp),
                )
                SkeletonLine(height = 14.dp, fraction = 0.96f)
                SkeletonLine(height = 14.dp, fraction = 0.90f)
                SkeletonLine(height = 14.dp, fraction = 0.68f)
            }
        }
    }
}

/**
 * 聊天/私信气泡列表静态骨架，左右交替排列以匹配对话页面结构。
 *
 * @param modifier 外部修饰符
 * @param count 气泡数量
 * @param contentPadding 整体内边距
 * @param spacing 气泡行之间的垂直间距
 */
@Composable
fun SkeletonMessageBubbleList(
    modifier: Modifier = Modifier,
    count: Int = 6,
    contentPadding: PaddingValues = PaddingValues(horizontal = ContentMargin, vertical = ContentMarginHalf),
    spacing: Dp = ContentMargin,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(spacing),
    ) {
        repeat(count) { index ->
            val isOutgoing = index % 2 == 1
            val bubbleFraction = when (index % 3) {
                0 -> 0.62f
                1 -> 0.46f
                else -> 0.70f
            }
            val bubbleHeight = if (index % 3 == 2) 64.dp else 44.dp
            val bubbleColor = if (isOutgoing) {
                MaterialTheme.colorScheme.surfaceContainerHighest
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = if (isOutgoing) Arrangement.End else Arrangement.Start,
                verticalAlignment = Alignment.Top,
            ) {
                if (!isOutgoing) {
                    SkeletonCircle(size = 36.dp)
                    Spacer(modifier = Modifier.width(ContentMarginHalf))
                }
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = if (isOutgoing) Alignment.CenterEnd else Alignment.CenterStart,
                ) {
                    SkeletonBox(
                        modifier = Modifier
                            .fillMaxWidth(bubbleFraction)
                            .height(bubbleHeight),
                        shape = MaterialTheme.shapes.medium,
                        color = bubbleColor,
                    )
                }
                if (isOutgoing) {
                    Spacer(modifier = Modifier.width(ContentMarginHalf))
                    SkeletonCircle(size = 36.dp)
                }
            }
        }
    }
}
