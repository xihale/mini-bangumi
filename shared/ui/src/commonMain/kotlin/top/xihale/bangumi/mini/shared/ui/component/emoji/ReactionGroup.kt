package top.xihale.bangumi.mini.shared.ui.component.emoji

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import androidx.compose.ui.window.Popup
import top.xihale.bangumi.mini.shared.core.utils.bgmReactionKey
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.model.response.bgm.reaction.ComposeReaction
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.LocalReducedMotion
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.imageResource
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random


@Composable
fun ReactionGroup(
    reactions: SerializeList<ComposeReaction>,
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(ContentMarginHalf),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(ContentMarginHalf),
    itemVerticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
    onClick: (ComposeReaction) -> Unit = {},
) {
    val defaultContainer = MaterialTheme.colorScheme.surfaceContainer
    val selectedContainer = MaterialTheme.colorScheme.primaryContainer
    val defaultContent = MaterialTheme.colorScheme.onSurfaceVariant
    val selectedContent = MaterialTheme.colorScheme.onPrimaryContainer

    FlowRow(
        modifier = modifier,
        horizontalArrangement = horizontalArrangement,
        verticalArrangement = verticalArrangement,
        itemVerticalAlignment = itemVerticalAlignment,
    ) {
        reactions.fastForEach { item ->
            bgmReactionKey[item.value]?.let { image ->
                key(item.value) {
                    ReactionChip(
                        item = item,
                        image = image,
                        containerColor = if (item.selected) selectedContainer else defaultContainer,
                        contentColor = if (item.selected) selectedContent else defaultContent,
                        onClick = onClick,
                    )
                }
            }
        }
    }
}

/**
 * 判断点击贴贴表情芯片时是否应触发粒子爆开弹窗。
 * 仅在从未选中切换为选中且未开启减弱动态效果时展示。
 *
 * @param isCurrentlySelected 点击前该表情是否已处于选中状态。
 * @param reducedMotion 当前系统是否启用减弱动态效果。
 */
internal fun shouldTriggerReactionExplosion(
    isCurrentlySelected: Boolean,
    reducedMotion: Boolean,
): Boolean = !isCurrentlySelected && !reducedMotion

/**
 * 判断点击贴贴表情芯片时是否应播放弹性缩放动画。
 *
 * @param reducedMotion 当前系统是否启用减弱动态效果。
 */
internal fun shouldAnimateReactionBounce(reducedMotion: Boolean): Boolean = !reducedMotion

/**
 * 单个贴贴表情芯片，采用无边框色调胶囊样式并隔离点击动画状态。
 *
 * @param item 表情统计数据
 * @param image 表情图标资源
 * @param containerColor 胶囊容器色
 * @param contentColor 计数文本颜色
 * @param onClick 点击回调
 */
@Composable
private fun ReactionChip(
    item: ComposeReaction,
    image: DrawableResource,
    containerColor: Color,
    contentColor: Color,
    onClick: (ComposeReaction) -> Unit,
) {
    val reducedMotion = LocalReducedMotion.current
    val scale = remember { Animatable(1f) }
    var bounceTrigger by remember { mutableIntStateOf(0) }
    var showExplosion by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val bitmap = imageResource(image)
    val painter = remember(bitmap) {
        BitmapPainter(image = bitmap, filterQuality = FilterQuality.None)
    }

    LaunchedEffect(bounceTrigger, reducedMotion) {
        if (reducedMotion) {
            showExplosion = false
            scale.snapTo(1f)
        } else if (bounceTrigger > 0) {
            scale.animateTo(
                targetValue = 1.4f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessHigh,
                ),
            )
            scale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }

    val isCurrentlySelected = item.selected

    Box {
        Surface(
            shape = MaterialTheme.shapes.extraSmall,
            color = containerColor,
            contentColor = contentColor,
            border = if (isCurrentlySelected) {
                null
            } else {
                BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
            },
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                val shouldBounce = shouldAnimateReactionBounce(reducedMotion = reducedMotion)
                val shouldExplode = shouldTriggerReactionExplosion(
                    isCurrentlySelected = isCurrentlySelected,
                    reducedMotion = reducedMotion,
                )
                onClick(item)
                if (shouldBounce) {
                    bounceTrigger++
                }
                if (shouldExplode) {
                    showExplosion = true
                }
            },
        ) {
            Row(
                modifier = Modifier
                    .height(30.dp)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Image(
                    modifier = Modifier
                        .size(18.dp)
                        .graphicsLayer {
                            scaleX = scale.value
                            scaleY = scale.value
                        },
                    painter = painter,
                    contentDescription = null,
                )

                if (showExplosion && !reducedMotion) {
                    ParticleExplosionPopup(
                        onFinished = { showExplosion = false }
                    )
                }

                Text(
                    text = item.count.toString(),
                    style = MaterialTheme.typography.labelMedium.tabularNums(),
                    fontWeight = if (item.selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = contentColor,
                )
            }
        }
    }
}

@Composable
private fun ParticleExplosionPopup(
    duration: Int = 600,
    minDistanceDp: Dp = 30.dp,
    maxDistanceDp: Dp = 80.dp,
    minSizeDp: Dp = 4.dp,
    maxSizeDp: Dp = 8.dp,
    onFinished: () -> Unit,
) {
    Popup(alignment = Alignment.Center) {
        val density = LocalDensity.current
        val particles = remember {
            List(20) {
                Particle.random(
                    density = density,
                    minDistanceDp = minDistanceDp,
                    maxDistanceDp = maxDistanceDp,
                    minSizeDp = minSizeDp,
                    maxSizeDp = maxSizeDp
                )
            }
        }
        val progress = remember { Animatable(0f) }

        // 使用 Animatable 并将 progress.value 读取下沉至 Canvas 绘制阶段，避免 600ms 持续重组。
        LaunchedEffect(Unit) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(duration, easing = LinearOutSlowInEasing)
            )
            onFinished()
        }

        Canvas(modifier = Modifier.size(maxDistanceDp * 2)) { // 给内缩留空间
            val t = progress.value
            translate(size.width / 2, size.height / 2) {
                val interpolation = explosionInterpolation(t)
                particles.forEach { p ->
                    val x = p.start.x + (p.end.x - p.start.x) * interpolation
                    val y = p.start.y + (p.end.y - p.start.y) * interpolation
                    drawCircle(
                        color = p.color,
                        radius = p.size * (1 - t), // 半径按原始进度缩小
                        center = Offset(x, y)
                    )
                }
            }
        }

    }
}

// 定义“爆开再内缩”的插值
fun explosionInterpolation(t: Float): Float {
    return if (t < 0.8f) {
        // 前 80% 正常往外飞
        t / 0.8f
    } else {
        // 后 20% 开始内缩 (回收 30%)
        val shrinkT = (t - 0.8f) / 0.2f // [0..1]
        1f - 0.3f * shrinkT
    }
}


data class Particle(
    val start: Offset,
    val end: Offset,
    val size: Float,
    val color: Color,
) {
    companion object {
        fun random(
            density: Density,
            minDistanceDp: Dp = 50.dp,
            maxDistanceDp: Dp = 100.dp,
            minSizeDp: Dp = 4.dp,
            maxSizeDp: Dp = 8.dp,
        ): Particle {
            val minDistPx = with(density) { minDistanceDp.toPx() }
            val maxDistPx = with(density) { maxDistanceDp.toPx() }
            val minSizePx = with(density) { minSizeDp.toPx() }
            val maxSizePx = with(density) { maxSizeDp.toPx() }

            val angle = Random.nextFloat() * 2 * PI
            val distance = Random.nextFloat() * (maxDistPx - minDistPx) + minDistPx

            val end = Offset(
                (cos(angle) * distance).toFloat(),
                (sin(angle) * distance).toFloat()
            )

            val size = Random.nextFloat() * (maxSizePx - minSizePx) + minSizePx

            return Particle(
                start = Offset.Zero,
                end = end,
                size = size,
                color = Color(
                    red = Random.nextFloat(),
                    green = Random.nextFloat(),
                    blue = Random.nextFloat()
                )
            )
        }
    }
}


@Preview
@Composable
fun ReactionGroupPreview() {
    val reactions = persistentListOf(
        ComposeReaction(
            type = 0,
            mainId = 0L,
            value = "44",
            total = 0,
            emoji = "emoji"
        ), ComposeReaction(
            type = 0,
            mainId = 0L,
            value = "45",
            total = 0,
            emoji = "emoji"
        ), ComposeReaction(
            type = 0,
            mainId = 0L,
            value = "46",
            total = 0,
            emoji = "emoji"
        ), ComposeReaction(
            type = 0,
            mainId = 0L,
            value = "47",
            total = 0,
            emoji = "emoji"
        )
    )

    PreviewColumn {
        ReactionGroup(
            modifier = Modifier.padding(16.dp),
            reactions = reactions
        )
    }
}
