package com.xiaoyv.bangumi.shared.ui.component.design

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.xiaoyv.bangumi.shared.ui.theme.BgmMotion
import com.xiaoyv.bangumi.shared.ui.theme.ContentMargin
import com.xiaoyv.bangumi.shared.ui.theme.ContentMarginHalf
import com.xiaoyv.bangumi.shared.ui.theme.LocalReducedMotion
import com.xiaoyv.bangumi.shared.ui.theme.PillShape
import com.xiaoyv.bangumi.shared.ui.theme.bgmColors
import com.xiaoyv.bangumi.shared.ui.theme.rememberBgmHaptics

/**
 * 分组卡片容器
 *
 * 遵循 `DESIGN.md`：使用 `14.dp` 圆角、`cardSurface` 表面、`0.5.dp` `cardBorder` 边框与 `0.dp` 阴影；
 * 当提供 [onClick] 时可选启用基于 [BgmMotion.PressScaleSpec] 的轻盈按压缩放反馈。
 *
 * @param modifier 修饰符
 * @param shape 卡片形状，默认使用 `MaterialTheme.shapes.large`（`14.dp`）
 * @param containerColor 卡片背景色，默认使用 `bgmColors.cardSurface`
 * @param borderColor 卡片边框色，默认使用 `bgmColors.cardBorder`
 * @param onClick 点击回调；为空时仅作为静态分组容器
 * @param enablePressScale 是否在可点击时启用按压缩放动效
 * @param content 卡片内部纵向内容
 */
@Composable
fun BgmGroupedCard(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    containerColor: Color = bgmColors.cardSurface,
    borderColor: Color = bgmColors.cardBorder,
    onClick: (() -> Unit)? = null,
    enablePressScale: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val reducedMotion = LocalReducedMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val shouldScale = onClick != null && enablePressScale && !reducedMotion
    val scale by animateFloatAsState(
        targetValue = if (shouldScale && isPressed) 0.985f else 1f,
        animationSpec = BgmMotion.PressScaleSpec,
        label = "BgmGroupedCardPressScale",
    )

    val cardModifier = modifier.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }

    if (onClick != null) {
        Surface(
            modifier = cardModifier,
            onClick = onClick,
            interactionSource = interactionSource,
            shape = shape,
            color = containerColor,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            border = BorderStroke(0.5.dp, borderColor),
        ) {
            Column(content = content)
        }
    } else {
        Surface(
            modifier = cardModifier,
            shape = shape,
            color = containerColor,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            border = BorderStroke(0.5.dp, borderColor),
        ) {
            Column(content = content)
        }
    }
}

/**
 * 低饱和语义状态胶囊
 *
 * 用于展示收藏状态（想看/在看/看过/搁置/抛弃）或放送状态（放送中/已放送/未放送）。
 *
 * @param text 胶囊文字
 * @param containerColor 胶囊底色
 * @param contentColor 文字与圆点前景色
 * @param modifier 修饰符
 * @param showDot 是否在文字左侧显示 `6.dp` 语义圆点
 */
@Composable
fun BgmStatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    showDot: Boolean = false,
) {
    Row(
        modifier = modifier
            .background(color = containerColor, shape = PillShape)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (showDot) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(color = contentColor, shape = CircleShape)
            )
        }
        Text(
            text = text,
            color = contentColor,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * 内部极细割线
 *
 * 使用 `0.5.dp` 高度与 `bgmColors.hairline` 颜色，用于分隔分组卡片或列表内部行。
 *
 * @param modifier 修饰符
 * @param startIndent 左侧内缩距离
 * @param endIndent 右侧内缩距离
 * @param color 割线颜色，默认使用 `bgmColors.hairline`
 */
@Composable
fun BgmHairlineDivider(
    modifier: Modifier = Modifier,
    startIndent: Dp = 0.dp,
    endIndent: Dp = 0.dp,
    color: Color = bgmColors.hairline,
) {
    HorizontalDivider(
        modifier = modifier.padding(start = startIndent, end = endIndent),
        thickness = 0.5.dp,
        color = color,
    )
}

/**
 * 分段切换控件
 *
 * 遵循 `DESIGN.md`：`38.dp` 高度、`segmentedTrack` 轨道与 `segmentedActive` 激活胶囊，
 * 切换时自动触发语义触觉反馈 [com.xiaoyv.bangumi.shared.ui.theme.BgmHaptics.segmentTick]。
 *
 * @param options 分段选项文案列表
 * @param selectedIndex 当前选中项下标
 * @param onSelect 选中项变更回调
 * @param modifier 修饰符
 */
@Composable
fun BgmSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBgmHaptics()
    Row(
        modifier = modifier
            .height(38.dp)
            .background(color = bgmColors.segmentedTrack, shape = PillShape)
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(PillShape)
                    .background(
                        color = if (selected) bgmColors.segmentedActive else Color.Transparent,
                        shape = PillShape,
                    )
                    .clickable {
                        if (!selected) {
                            haptics.segmentTick()
                            onSelect(index)
                        }
                    }
                    .padding(horizontal = ContentMarginHalf),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = if (selected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * 区块标题栏
 *
 * 使用 `titleLarge` 排版与可选右侧操作区，保持标题与操作控件之间的安静间距。
 *
 * @param title 区块主标题
 * @param modifier 修饰符
 * @param action 右侧可选操作内容
 */
@Composable
fun BgmSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            modifier = Modifier.weight(1f),
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        action?.invoke()
    }
}

/**
 * 克制型顶部同步进度条
 *
 * 使用 `2.dp` 高度与主色，用于无干扰地指示页面数据刷新或网络同步状态。
 *
 * @param modifier 修饰符
 * @param progress 可选确定进度（`0f..1f`）；为空时显示不确定动画
 */
@Composable
fun BgmSyncProgressBar(
    modifier: Modifier = Modifier,
    progress: Float? = null,
) {
    if (progress != null) {
        LinearProgressIndicator(
            modifier = modifier
                .fillMaxWidth()
                .height(2.dp),
            progress = { progress.coerceIn(0f, 1f) },
            color = MaterialTheme.colorScheme.primary,
            trackColor = Color.Transparent,
            strokeCap = StrokeCap.Butt,
            gapSize = 0.dp,
            drawStopIndicator = {},
        )
    } else {
        LinearProgressIndicator(
            modifier = modifier
                .fillMaxWidth()
                .height(2.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = Color.Transparent,
            strokeCap = StrokeCap.Butt,
        )
    }
}
