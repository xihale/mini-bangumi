@file:OptIn(ExperimentalMaterial3Api::class)

package top.xihale.bangumi.mini.shared.ui.view.zen

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.RangeSliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.ic_action_close
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_has_comment
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_personal_rating
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_pick_month
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_preset_2000s
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_preset_2010s
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_preset_2020s
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_preset_recent_3y
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_preset_this_year
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_preset_top_n
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_range_personal_pair
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_range_personal_single
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_range_rank_max
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_range_rank_min
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_range_rank_pair
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_range_score_max
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_range_score_min
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_range_score_pair
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_range_unlimited
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_range_year_month
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_range_year_pair
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_range_year_single
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_rating_unrated
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_year
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectFilterRange
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import kotlin.math.roundToInt

private val SlimTrackHeight = 3.5.dp
private val SliderThumbSlotSize = 22.dp
private val SliderThumbRestSize = 16.dp
private val SliderThumbActiveSize = 20.dp

/**
 * 连续区间滑块下方的快捷预设项模型。
 *
 * @param label 选项展示文案。
 * @param selected 当前滑块值是否匹配该预设。
 * @param onClick 点击应用该预设区间回调。
 */
@Immutable
data class ComposeZenRangePreset(
    val label: String,
    val selected: Boolean,
    val onClick: () -> Unit,
)

/**
 * 通用 Zen 风格双滑块连续区间筛选组件。
 *
 * 顶部右侧展示纯文本等宽数字实时区间读数（激活时高亮为主色，点击可一键重置为不限），
 * 中部提供纤细轨道（`3.5dp`）与克制圆点滑块的 [RangeSlider]，底部展示边界刻度与可选快捷预设。
 *
 * @param title 筛选维度标题。
 * @param valueLabel 当前区间实时展示文案（如 `2018 – 2026 年` 或 `不限`）。
 * @param isActive 当前是否已缩小至非默认全范围（影响文字着色与重置按钮显示）。
 * @param value 当前双滑块浮点区间。
 * @param valueRange 滑块总取值范围。
 * @param onValueChange 拖动过程中回调。
 * @param onValueChangeFinished 抬手完成拖动时回调。
 * @param onReset 点击已激活区间文字上的重置操作回调。
 * @param minLabel 轨道左端最小刻度文字。
 * @param maxLabel 轨道右端最大刻度文字。
 * @param modifier 外部修饰符。
 * @param steps 中间离散步进数（`0` 表示完全连续）。
 * @param presets 可选快捷预设列表。
 * @param extraContent 滑块下方额外扩展内容（如月份精调、未评分开关等）。
 */
@Composable
fun ZenRangeSliderSection(
    title: String,
    valueLabel: String,
    isActive: Boolean,
    value: ClosedFloatingPointRange<Float>,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (ClosedFloatingPointRange<Float>) -> Unit,
    onValueChangeFinished: () -> Unit,
    onReset: () -> Unit,
    minLabel: String,
    maxLabel: String,
    modifier: Modifier = Modifier,
    steps: Int = 0,
    presets: ImmutableList<ComposeZenRangePreset> = persistentListOf(),
    extraContent: (@Composable () -> Unit)? = null,
) {
    val startInteractionSource = remember { MutableInteractionSource() }
    val endInteractionSource = remember { MutableInteractionSource() }
    val startDragged by startInteractionSource.collectIsDraggedAsState()
    val endDragged by endInteractionSource.collectIsDraggedAsState()

    val coercedStart = value.start.coerceIn(valueRange.start, valueRange.endInclusive)
    val coercedEnd = value.endInclusive.coerceIn(coercedStart, valueRange.endInclusive)

    val rangeSliderState = remember(valueRange, steps) {
        RangeSliderState(
            startValue = coercedStart,
            endValue = coercedEnd,
            steps = steps,
            trackRange = valueRange,
        )
    }

    LaunchedEffect(coercedStart, coercedEnd, startDragged, endDragged) {
        if (!startDragged && !endDragged) {
            if (rangeSliderState.startValue != coercedStart) {
                rangeSliderState.startValue = coercedStart
            }
            if (rangeSliderState.endValue != coercedEnd) {
                rangeSliderState.endValue = coercedEnd
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.weight(1f))
            ZenRangeValueBadge(
                label = valueLabel,
                isActive = isActive,
                onClick = if (isActive) onReset else null,
            )
        }

        RangeSlider(
            state = rangeSliderState,
            onValueChange = { next ->
                rangeSliderState.startValue = next.start
                rangeSliderState.endValue = next.endInclusive
                onValueChange(next)
            },
            onValueChangeFinished = onValueChangeFinished,
            startThumbInteractionSource = startInteractionSource,
            endThumbInteractionSource = endInteractionSource,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            startThumb = {
                ZenSlimSliderThumb(interactionSource = startInteractionSource)
            },
            endThumb = {
                ZenSlimSliderThumb(interactionSource = endInteractionSource)
            },
            track = { rangeState ->
                ZenSlimRangeTrack(rangeState = rangeState)
            },
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = minLabel,
                style = MaterialTheme.typography.labelSmall.tabularNums(),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
            )
            Text(
                text = maxLabel,
                style = MaterialTheme.typography.labelSmall.tabularNums(),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
            )
        }

        if (presets.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = ContentMarginHalf)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            ) {
                presets.fastForEach { preset ->
                    ZenPresetPill(
                        label = preset.label,
                        selected = preset.selected,
                        onClick = preset.onClick,
                    )
                }
            }
        }

        if (extraContent != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = ContentMarginHalf),
            ) {
                extraContent()
            }
        }
    }
}

@Composable
private fun ZenSlimRangeTrack(rangeState: RangeSliderState) {
    val activeTrackColor = MaterialTheme.colorScheme.primary
    val inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val span = (rangeState.trackRange.endInclusive - rangeState.trackRange.start).coerceAtLeast(1e-4f)
    val startFraction = ((rangeState.startValue - rangeState.trackRange.start) / span).coerceIn(0f, 1f)
    val endFraction = ((rangeState.endValue - rangeState.trackRange.start) / span).coerceIn(startFraction, 1f)

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(SliderThumbSlotSize),
    ) {
        val strokePx = SlimTrackHeight.toPx()
        val centerY = size.height / 2f
        drawLine(
            color = inactiveTrackColor,
            start = Offset(0f, centerY),
            end = Offset(size.width, centerY),
            strokeWidth = strokePx,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = activeTrackColor,
            start = Offset(size.width * startFraction, centerY),
            end = Offset(size.width * endFraction, centerY),
            strokeWidth = strokePx,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun ZenSlimSliderThumb(interactionSource: MutableInteractionSource) {
    val pressed by interactionSource.collectIsPressedAsState()
    val dragged by interactionSource.collectIsDraggedAsState()
    val thumbSize by animateDpAsState(
        targetValue = if (pressed || dragged) SliderThumbActiveSize else SliderThumbRestSize,
        label = "zenSlimSliderThumbSize",
    )

    Box(
        modifier = Modifier.size(SliderThumbSlotSize),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(thumbSize)
                .background(MaterialTheme.colorScheme.primary, CircleShape)
                .border(
                    width = 2.dp,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = CircleShape,
                ),
        )
    }
}

/**
 * 连续双滑块年份区间筛选分组。
 *
 * 当拖动至单年（`start == end`）且提供 [onOpenMonthPicker] 时，会自动呈现「精细月份…」快捷选项。
 *
 * @param startYear 当前起始年份。
 * @param endYear 当前结束年份。
 * @param minYear 滑块最小年份。
 * @param maxYear 滑块最大年份。
 * @param currentYear 参考“今年”的年份值，用于生成快捷预设。
 * @param onRangeChange 区间变化回调；全范围时传入 `(minYear, maxYear)`。
 * @param modifier 外部修饰符。
 * @param title 标题文案，默认使用 `年份`。
 * @param month 单年精调月份（`0` 表示不限）。
 * @param onOpenMonthPicker 可选点击打开月份选择器回调。
 * @param commitOnFinish 为 `true` 时仅在抬手或点击预设后触发 [onRangeChange]（适用于本地大快照即时过滤）。
 */
@Composable
fun ZenYearRangeSection(
    startYear: Int,
    endYear: Int,
    minYear: Int,
    maxYear: Int,
    currentYear: Int,
    onRangeChange: (startYear: Int, endYear: Int) -> Unit,
    modifier: Modifier = Modifier,
    title: String = stringResource(Res.string.zen_filter_year),
    month: Int = 0,
    onOpenMonthPicker: (() -> Unit)? = null,
    commitOnFinish: Boolean = false,
) {
    if (minYear >= maxYear) return

    val clampedStart = startYear.coerceIn(minYear, maxYear)
    val clampedEnd = endYear.coerceIn(clampedStart, maxYear)
    var localRange by remember(clampedStart, clampedEnd, minYear, maxYear) {
        mutableStateOf(clampedStart.toFloat()..clampedEnd.toFloat())
    }

    val liveStart = localRange.start.roundToInt().coerceIn(minYear, maxYear)
    val liveEnd = localRange.endInclusive.roundToInt().coerceIn(liveStart, maxYear)
    val isActive = liveStart > minYear || liveEnd < maxYear

    val valueLabel = when {
        !isActive -> stringResource(Res.string.zen_filter_range_unlimited)
        liveStart == liveEnd && month in 1..12 -> stringResource(Res.string.zen_filter_range_year_month, liveStart, month)
        liveStart == liveEnd -> stringResource(Res.string.zen_filter_range_year_single, liveStart)
        else -> stringResource(Res.string.zen_filter_range_year_pair, liveStart, liveEnd)
    }

    val unlimitedLabel = stringResource(Res.string.zen_filter_range_unlimited)
    val thisYearLabel = stringResource(Res.string.zen_filter_preset_this_year)
    val recent3yLabel = stringResource(Res.string.zen_filter_preset_recent_3y)
    val p2020sLabel = stringResource(Res.string.zen_filter_preset_2020s)
    val p2010sLabel = stringResource(Res.string.zen_filter_preset_2010s)
    val p2000sLabel = stringResource(Res.string.zen_filter_preset_2000s)

    val presets = buildList {
        add(
            ComposeZenRangePreset(
                label = unlimitedLabel,
                selected = !isActive,
                onClick = {
                    localRange = minYear.toFloat()..maxYear.toFloat()
                    onRangeChange(minYear, maxYear)
                },
            )
        )
        if (currentYear in minYear..maxYear) {
            add(
                ComposeZenRangePreset(
                    label = thisYearLabel,
                    selected = liveStart == currentYear && liveEnd == currentYear,
                    onClick = {
                        localRange = currentYear.toFloat()..currentYear.toFloat()
                        onRangeChange(currentYear, currentYear)
                    },
                )
            )
        }
        val r3Start = (currentYear - 2).coerceAtLeast(minYear)
        val r3End = currentYear.coerceAtMost(maxYear)
        if (r3End > r3Start) {
            add(
                ComposeZenRangePreset(
                    label = recent3yLabel,
                    selected = liveStart == r3Start && liveEnd == r3End,
                    onClick = {
                        localRange = r3Start.toFloat()..r3End.toFloat()
                        onRangeChange(r3Start, r3End)
                    },
                )
            )
        }
        if (maxYear >= 2020 && minYear <= 2029) {
            val s = 2020.coerceAtLeast(minYear)
            val e = maxYear.coerceAtMost(2029)
            add(
                ComposeZenRangePreset(
                    label = p2020sLabel,
                    selected = liveStart == s && liveEnd == e,
                    onClick = {
                        localRange = s.toFloat()..e.toFloat()
                        onRangeChange(s, e)
                    },
                )
            )
        }
        if (maxYear >= 2010 && minYear <= 2019) {
            val s = 2010.coerceAtLeast(minYear)
            val e = 2019.coerceAtMost(maxYear)
            add(
                ComposeZenRangePreset(
                    label = p2010sLabel,
                    selected = liveStart == s && liveEnd == e,
                    onClick = {
                        localRange = s.toFloat()..e.toFloat()
                        onRangeChange(s, e)
                    },
                )
            )
        }
        if (maxYear >= 2000 && minYear <= 2009) {
            val s = 2000.coerceAtLeast(minYear)
            val e = 2009.coerceAtMost(maxYear)
            add(
                ComposeZenRangePreset(
                    label = p2000sLabel,
                    selected = liveStart == s && liveEnd == e,
                    onClick = {
                        localRange = s.toFloat()..e.toFloat()
                        onRangeChange(s, e)
                    },
                )
            )
        }
    }.let { list ->
        persistentListOf<ComposeZenRangePreset>().addAll(list)
    }

    ZenRangeSliderSection(
        title = title,
        valueLabel = valueLabel,
        isActive = isActive,
        value = localRange,
        valueRange = minYear.toFloat()..maxYear.toFloat(),
        steps = (maxYear - minYear - 1).coerceAtLeast(0),
        onValueChange = { next ->
            val s = next.start.roundToInt().coerceIn(minYear, maxYear)
            val e = next.endInclusive.roundToInt().coerceIn(s, maxYear)
            localRange = s.toFloat()..e.toFloat()
            if (!commitOnFinish) {
                onRangeChange(s, e)
            }
        },
        onValueChangeFinished = {
            if (commitOnFinish) {
                onRangeChange(liveStart, liveEnd)
            }
        },
        onReset = {
            localRange = minYear.toFloat()..maxYear.toFloat()
            onRangeChange(minYear, maxYear)
        },
        minLabel = minYear.toString(),
        maxLabel = maxYear.toString(),
        modifier = modifier,
        presets = presets,
        extraContent = if (isActive && liveStart == liveEnd && onOpenMonthPicker != null) {
            {
                ZenPresetPill(
                    label = if (month in 1..12) {
                        stringResource(Res.string.zen_filter_range_year_month, liveStart, month)
                    } else {
                        stringResource(Res.string.zen_filter_pick_month)
                    },
                    selected = month in 1..12,
                    onClick = onOpenMonthPicker,
                )
            }
        } else {
            null
        },
    )
}

/**
 * 连续双滑块评分筛选分组（`0.0..10.0`，步进 `0.5`）。
 *
 * 适用于条目浏览、搜索评分筛选以及个人收藏中的「全站评分」筛选。
 *
 * @param title 分组标题。
 * @param startScore 起始评分下限。
 * @param endScore 结束评分上限。
 * @param onRangeChange 区间变更回调。
 * @param modifier 外部修饰符。
 * @param commitOnFinish 为 `true` 时仅在抬手或点击预设后触发 [onRangeChange]。
 */
@Composable
fun ZenScoreRangeSection(
    title: String,
    startScore: Float,
    endScore: Float,
    onRangeChange: (startScore: Float, endScore: Float) -> Unit,
    modifier: Modifier = Modifier,
    commitOnFinish: Boolean = false,
) {
    val minBound = SubjectFilterRange.MIN_RATING
    val maxBound = SubjectFilterRange.MAX_RATING
    val safeStart = SubjectFilterRange.snapToStep(startScore.coerceIn(minBound, maxBound), SubjectFilterRange.RATING_STEP)
    val safeEnd = SubjectFilterRange.snapToStep(endScore.coerceIn(safeStart, maxBound), SubjectFilterRange.RATING_STEP)

    var localRange by remember(safeStart, safeEnd) {
        mutableStateOf(safeStart..safeEnd)
    }

    val liveStart = SubjectFilterRange.snapToStep(localRange.start.coerceIn(minBound, maxBound), SubjectFilterRange.RATING_STEP)
    val liveEnd = SubjectFilterRange.snapToStep(localRange.endInclusive.coerceIn(liveStart, maxBound), SubjectFilterRange.RATING_STEP)
    val hasMin = liveStart > minBound + 0.01f
    val hasMax = liveEnd < maxBound - 0.01f
    val isActive = hasMin || hasMax

    val valueLabel = when {
        !isActive -> stringResource(Res.string.zen_filter_range_unlimited)
        hasMin && hasMax -> stringResource(
            Res.string.zen_filter_range_score_pair,
            SubjectFilterRange.formatScore(liveStart),
            SubjectFilterRange.formatScore(liveEnd),
        )
        hasMin -> stringResource(Res.string.zen_filter_range_score_min, SubjectFilterRange.formatScore(liveStart))
        else -> stringResource(Res.string.zen_filter_range_score_max, SubjectFilterRange.formatScore(liveEnd))
    }

    val unlimitedLabel = stringResource(Res.string.zen_filter_range_unlimited)
    val presetScores = listOf(7f, 7.5f, 8f, 8.5f, 9f)
    val presets = buildList {
        add(
            ComposeZenRangePreset(
                label = unlimitedLabel,
                selected = !isActive,
                onClick = {
                    localRange = minBound..maxBound
                    onRangeChange(minBound, maxBound)
                },
            )
        )
        presetScores.fastForEach { score ->
            val label = "≥ ${SubjectFilterRange.formatScore(score)}"
            add(
                ComposeZenRangePreset(
                    label = label,
                    selected = kotlin.math.abs(liveStart - score) < 0.05f && !hasMax,
                    onClick = {
                        localRange = score..maxBound
                        onRangeChange(score, maxBound)
                    },
                )
            )
        }
    }.let { persistentListOf<ComposeZenRangePreset>().addAll(it) }

    ZenRangeSliderSection(
        title = title,
        valueLabel = valueLabel,
        isActive = isActive,
        value = localRange,
        valueRange = minBound..maxBound,
        steps = SubjectFilterRange.RATING_SLIDER_STEPS,
        onValueChange = { next ->
            val s = SubjectFilterRange.snapToStep(next.start.coerceIn(minBound, maxBound), SubjectFilterRange.RATING_STEP)
            val e = SubjectFilterRange.snapToStep(next.endInclusive.coerceIn(s, maxBound), SubjectFilterRange.RATING_STEP)
            localRange = s..e
            if (!commitOnFinish) {
                onRangeChange(s, e)
            }
        },
        onValueChangeFinished = {
            if (commitOnFinish) {
                onRangeChange(liveStart, liveEnd)
            }
        },
        onReset = {
            localRange = minBound..maxBound
            onRangeChange(minBound, maxBound)
        },
        minLabel = "0",
        maxLabel = "10",
        modifier = modifier,
        presets = presets,
    )
}

/**
 * 连续双滑块个人评分筛选分组（整数 `1..10` 星），附带「未评分」与「有吐槽」快捷开关。
 *
 * @param minRating 个人评分下限（为空或 `<=1` 表示无下限）。
 * @param maxRating 个人评分上限（为空或 `>=10` 表示无上限）。
 * @param unratedOnly 是否仅看未评分条目。
 * @param hasCommentOnly 是否仅看有吐槽条目。
 * @param onRangeChange 区间变化回调；全范围时传入 `(null, null)`。
 * @param onToggleUnratedOnly 切换「未评分」状态回调。
 * @param onToggleHasCommentOnly 切换「有吐槽」状态回调；为空时隐藏。
 * @param modifier 外部修饰符。
 */
@Composable
fun ZenPersonalRatingRangeSection(
    minRating: Int?,
    maxRating: Int?,
    unratedOnly: Boolean,
    hasCommentOnly: Boolean,
    onRangeChange: (minRating: Int?, maxRating: Int?) -> Unit,
    onToggleUnratedOnly: () -> Unit,
    modifier: Modifier = Modifier,
    onToggleHasCommentOnly: (() -> Unit)? = null,
) {
    val safeStart = (minRating ?: 1).coerceIn(1, 10)
    val safeEnd = (maxRating ?: 10).coerceIn(safeStart, 10)
    var localRange by remember(safeStart, safeEnd, unratedOnly) {
        mutableStateOf(safeStart.toFloat()..safeEnd.toFloat())
    }

    val liveStart = localRange.start.roundToInt().coerceIn(1, 10)
    val liveEnd = localRange.endInclusive.roundToInt().coerceIn(liveStart, 10)
    val isRangeActive = !unratedOnly && (liveStart > 1 || liveEnd < 10)

    val valueLabel = when {
        unratedOnly -> stringResource(Res.string.zen_filter_rating_unrated)
        !isRangeActive -> stringResource(Res.string.zen_filter_range_unlimited)
        liveStart == liveEnd -> stringResource(Res.string.zen_filter_range_personal_single, liveStart)
        else -> stringResource(Res.string.zen_filter_range_personal_pair, liveStart, liveEnd)
    }

    ZenRangeSliderSection(
        title = stringResource(Res.string.zen_filter_personal_rating),
        valueLabel = valueLabel,
        isActive = unratedOnly || isRangeActive,
        value = localRange,
        valueRange = 1f..10f,
        steps = 8,
        onValueChange = { next ->
            val s = next.start.roundToInt().coerceIn(1, 10)
            val e = next.endInclusive.roundToInt().coerceIn(s, 10)
            localRange = s.toFloat()..e.toFloat()
        },
        onValueChangeFinished = {
            if (liveStart <= 1 && liveEnd >= 10) {
                onRangeChange(null, null)
            } else {
                onRangeChange(
                    liveStart.takeIf { it > 1 },
                    liveEnd.takeIf { it < 10 },
                )
            }
        },
        onReset = {
            localRange = 1f..10f
            onRangeChange(null, null)
        },
        minLabel = "1★",
        maxLabel = "10★",
        modifier = modifier,
        extraContent = {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            ) {
                ZenSheetOptionPill(
                    label = stringResource(Res.string.zen_filter_rating_unrated),
                    selected = unratedOnly,
                    onClick = onToggleUnratedOnly,
                    height = 34.dp,
                )
                if (onToggleHasCommentOnly != null) {
                    ZenSheetOptionPill(
                        label = stringResource(Res.string.zen_filter_has_comment),
                        selected = hasCommentOnly,
                        onClick = onToggleHasCommentOnly,
                        height = 34.dp,
                    )
                }
            }
        },
    )
}

/**
 * 非线性刻度双滑块排名区间筛选分组（`#1 – #10000`）。
 *
 * 使用 [SubjectFilterRange.RANK_STOPS] 停靠点映射，使 Top 100 / Top 500 / Top 1000 区间拖动自然精确。
 *
 * @param title 分组标题。
 * @param startIndex 起始停靠点索引。
 * @param endIndex 结束停靠点索引。
 * @param onRangeChange 停靠点索引区间变化回调。
 * @param modifier 外部修饰符。
 */
@Composable
fun ZenRankRangeSection(
    title: String,
    startIndex: Int,
    endIndex: Int,
    onRangeChange: (startIndex: Int, endIndex: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val maxIdx = SubjectFilterRange.MAX_RANK_STOP_INDEX
    val safeStart = startIndex.coerceIn(0, maxIdx)
    val safeEnd = endIndex.coerceIn(safeStart, maxIdx)
    var localRange by remember(safeStart, safeEnd) {
        mutableStateOf(safeStart.toFloat()..safeEnd.toFloat())
    }

    val liveStart = localRange.start.roundToInt().coerceIn(0, maxIdx)
    val liveEnd = localRange.endInclusive.roundToInt().coerceIn(liveStart, maxIdx)
    val hasMin = liveStart > 0
    val hasMax = liveEnd < maxIdx
    val isActive = hasMin || hasMax
    val startRank = SubjectFilterRange.stopIndexToRank(liveStart)
    val endRank = SubjectFilterRange.stopIndexToRank(liveEnd)

    val valueLabel = when {
        !isActive -> stringResource(Res.string.zen_filter_range_unlimited)
        hasMin && hasMax -> stringResource(Res.string.zen_filter_range_rank_pair, startRank, endRank)
        hasMin -> stringResource(Res.string.zen_filter_range_rank_min, startRank)
        else -> stringResource(Res.string.zen_filter_range_rank_max, endRank)
    }

    val unlimitedLabel = stringResource(Res.string.zen_filter_range_unlimited)
    val presetRanks = listOf(100, 500, 1000, 3000)
    val presetLabels = presetRanks.map { stringResource(Res.string.zen_filter_preset_top_n, it) }

    val presets = buildList {
        add(
            ComposeZenRangePreset(
                label = unlimitedLabel,
                selected = !isActive,
                onClick = {
                    localRange = 0f..maxIdx.toFloat()
                    onRangeChange(0, maxIdx)
                },
            )
        )
        presetRanks.forEachIndexed { i, rank ->
            val targetIdx = SubjectFilterRange.nearestRankStopIndex(rank)
            add(
                ComposeZenRangePreset(
                    label = presetLabels[i],
                    selected = liveStart == 0 && liveEnd == targetIdx,
                    onClick = {
                        localRange = 0f..targetIdx.toFloat()
                        onRangeChange(0, targetIdx)
                    },
                )
            )
        }
    }.let { persistentListOf<ComposeZenRangePreset>().addAll(it) }

    ZenRangeSliderSection(
        title = title,
        valueLabel = valueLabel,
        isActive = isActive,
        value = localRange,
        valueRange = 0f..maxIdx.toFloat(),
        steps = (maxIdx - 1).coerceAtLeast(0),
        onValueChange = { next ->
            val s = next.start.roundToInt().coerceIn(0, maxIdx)
            val e = next.endInclusive.roundToInt().coerceIn(s, maxIdx)
            localRange = s.toFloat()..e.toFloat()
            onRangeChange(s, e)
        },
        onValueChangeFinished = {},
        onReset = {
            localRange = 0f..maxIdx.toFloat()
            onRangeChange(0, maxIdx)
        },
        minLabel = "#1",
        maxLabel = "#${SubjectFilterRange.RANK_STOPS.last()}+",
        modifier = modifier,
        presets = presets,
    )
}

@Composable
private fun ZenRangeValueBadge(
    label: String,
    isActive: Boolean,
    onClick: (() -> Unit)?,
) {
    val contentColor = if (isActive) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(MaterialTheme.shapes.extraSmall)
                        .clickable(onClick = onClick)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                } else {
                    Modifier.padding(vertical = 2.dp)
                },
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.tabularNums(),
            fontWeight = if (isActive) FontWeight.Medium else FontWeight.Normal,
            color = contentColor,
            maxLines = 1,
        )
        if (onClick != null) {
            Icon(
                modifier = Modifier.size(12.dp),
                imageVector = vectorResource(Res.drawable.ic_action_close),
                contentDescription = null,
                tint = contentColor,
            )
        }
    }
}

@Composable
private fun ZenPresetPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    ZenSheetOptionPill(
        label = label,
        selected = selected,
        onClick = onClick,
        useTabularNums = true,
        height = 32.dp,
        horizontalPadding = 12.dp,
    )
}
