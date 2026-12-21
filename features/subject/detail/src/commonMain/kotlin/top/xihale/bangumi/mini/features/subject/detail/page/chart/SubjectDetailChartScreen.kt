package top.xihale.bangumi.mini.features.subject.detail.page.chart

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.patrykandpatrick.vico.multiplatform.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.multiplatform.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.multiplatform.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.multiplatform.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.multiplatform.cartesian.data.columnSeries
import com.patrykandpatrick.vico.multiplatform.cartesian.layer.CartesianLayerPadding
import com.patrykandpatrick.vico.multiplatform.cartesian.layer.ColumnCartesianLayer
import com.patrykandpatrick.vico.multiplatform.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.multiplatform.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.multiplatform.cartesian.rememberVicoZoomState
import com.patrykandpatrick.vico.multiplatform.common.Fill
import com.patrykandpatrick.vico.multiplatform.common.component.rememberLineComponent
import com.patrykandpatrick.vico.multiplatform.common.data.ExtraStore
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.utils.clickWithoutRipped
import top.xihale.bangumi.mini.shared.core.utils.parseHtmlHexColor
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeMap
import top.xihale.bangumi.mini.shared.core.utils.toFixed
import top.xihale.bangumi.mini.shared.core.utils.withSpanStyle
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectStats
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectStats.GridState
import top.xihale.bangumi.mini.shared.ui.component.layout.adaptive.AdaptiveGrid
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonBox
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonSectionHeader
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyListState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.kts.isExtraSmallScreen
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenEditorialCard
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSectionHeader
import kotlinx.collections.immutable.persistentListOf
import org.orbitmvi.orbit.compose.collectAsState
import kotlin.math.roundToInt

private const val CONTENT_CHART_ITEM = "CONTENT_CHART_ITEM"

private val LegendLabelKey = ExtraStore.Key<Set<String>>()

/**
 * 基于当前 [MaterialTheme.colorScheme] 生成和谐的图表系列色调，避免硬编码彩虹色。
 *
 * @return 最多 8 组主题和谐的系列配色列表。
 */
@Composable
private fun rememberChartSeriesColors(): List<Color> {
    val scheme = MaterialTheme.colorScheme
    return remember(scheme) {
        listOf(
            scheme.primary,
            scheme.primary.copy(alpha = 0.72f),
            scheme.secondary,
            scheme.secondary.copy(alpha = 0.72f),
            scheme.tertiary,
            scheme.tertiary.copy(alpha = 0.72f),
            scheme.primaryContainer,
            scheme.surfaceContainerHighest,
        )
    }
}

@Composable
fun SubjectDetailChartRoute(subjectId: Long) {
    val viewModel = koinSubjectDetailChartViewModel(subjectId)
    val baseState by viewModel.collectAsState()

    SubjectDetailChartScreen(
        uiState = baseState,
        onActionEvent = viewModel::onEvent
    )
}

@Composable
fun SubjectDetailChartScreen(
    uiState: UiState<SubjectDetailChartState>,
    onActionEvent: (SubjectDetailChartEvent.Action) -> Unit,
) {
    StateLayout(
        modifier = Modifier.fillMaxSize(),
        uiState = uiState,
        onRefresh = { onActionEvent(SubjectDetailChartEvent.Action.OnRefresh(it)) },
        enablePullRefresh = true,
        loadingContent = { SubjectDetailChartSkeleton() },
    ) {
        SubjectDetailChartContent(state = it)
    }
}

/**
 * 条目统计图表页加载时的静态骨架占位，匹配分区标题、指标卡片与柱状图区域。
 */
@Composable
private fun SubjectDetailChartSkeleton() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(ContentMargin),
        verticalArrangement = Arrangement.spacedBy(ContentMargin),
    ) {
        repeat(2) { sectionIndex ->
            SkeletonSectionHeader(
                titleWidth = 108.dp,
                showTrailing = false,
                contentPadding = PaddingValues(0.dp),
            )
            if (sectionIndex == 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                ) {
                    repeat(3) {
                        SkeletonBox(
                            modifier = Modifier
                                .weight(1f)
                                .height(64.dp),
                            shape = MaterialTheme.shapes.small,
                        )
                    }
                }
            }
            SkeletonBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
                shape = MaterialTheme.shapes.medium,
            )
        }
    }
}


@Composable
private fun SubjectDetailChartContent(state: SubjectDetailChartState) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = rememberScrollUpLazyListState(),
        verticalArrangement = Arrangement.spacedBy(ContentMargin),
        contentPadding = PaddingValues(top = ContentMargin, bottom = zenContentBottomPadding())
    ) {
        item(key = "1", contentType = CONTENT_CHART_ITEM) {
            SubjectDetailChartContentItem(
                modifier = Modifier.fillMaxWidth(),
                stats = state.stats.interestType,
                gridState = state.stats.interestGridState
            )
        }
        item(key = "2", contentType = CONTENT_CHART_ITEM) {
            SubjectDetailChartContentItem(
                modifier = Modifier.fillMaxWidth(),
                stats = state.stats.airDate,
            )
        }
        item(key = "3", contentType = CONTENT_CHART_ITEM) {
            SubjectDetailChartContentItem(
                modifier = Modifier.fillMaxWidth(),
                stats = state.stats.totalCollects,
            )
        }
        item(key = "4", contentType = CONTENT_CHART_ITEM) {
            SubjectDetailChartContentItem(
                modifier = Modifier.fillMaxWidth(),
                stats = state.stats.regDate,
            )
        }
        item(key = "5", contentType = CONTENT_CHART_ITEM) {
            SubjectDetailChartContentItem(
                modifier = Modifier.fillMaxWidth(),
                stats = state.stats.relativeRegdate,
            )
        }
        item(key = "6", contentType = CONTENT_CHART_ITEM) {
            SubjectDetailChartContentItem(
                modifier = Modifier.fillMaxWidth(),
                stats = state.stats.vib,
                gridState = state.stats.vibGridState
            )
        }
    }
}

@Composable
private fun SubjectDetailChartContentItem(
    modifier: Modifier = Modifier,
    stats: ComposeSubjectStats.TypeData,
    gridState: SerializeList<GridState> = persistentListOf(),
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf)
    ) {
        ZenSectionHeader(title = stats.title)
        if (stats.desc.isNotBlank()) {
            Text(
                modifier = Modifier.padding(horizontal = ContentMargin),
                text = stats.desc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (gridState.isNotEmpty()) {
            SubjectDetailGridInfo(
                modifier = Modifier.padding(horizontal = ContentMargin, vertical = ContentMarginHalf / 2),
                gridState = gridState
            )
        }

        ZenEditorialCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ContentMargin),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            ComposeMultiplatformDailyDigitalMediaUse(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .padding(ContentMargin),
                stats = stats,
            )
        }
    }
}


@Composable
private fun SubjectDetailGridInfo(
    modifier: Modifier = Modifier,
    gridState: SerializeList<GridState>,
) {
    val useThreeColumns = isExtraSmallScreen
    val primaryColor = MaterialTheme.colorScheme.primary

    AdaptiveGrid(
        minColumnWidth = 100.dp,
        horizontalSpacing = ContentMarginHalf,
        fixedColumnCount = if (useThreeColumns) 3 else null,
        modifier = modifier,
    ) {
        gridState.forEach {
            val accentColor = remember(it.color, primaryColor) {
                parseHtmlHexColor(it.color) ?: primaryColor
            }
            ZenEditorialCard(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ContentMargin, vertical = ContentMarginHalf + 2.dp),
                    verticalArrangement = Arrangement.spacedBy(ContentMarginHalf / 2)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(accentColor)
                        )
                        Text(
                            text = it.title,
                            style = MaterialTheme.typography.titleMedium.tabularNums().copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        text = it.desc,
                        style = MaterialTheme.typography.bodySmall.tabularNums(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun ComposeMultiplatformDailyDigitalMediaUse(
    modifier: Modifier = Modifier,
    stats: ComposeSubjectStats.TypeData,
) {
    val modelProducer = remember { CartesianChartModelProducer() }
    var averageInfo by remember { mutableStateOf(0 to 0.0) }
    val showSeriesKeys = remember(stats) {
        mutableStateListOf(*stats.seriesSet.values.toTypedArray())
    }

    val showSeriesSet by remember(stats.seriesSet, showSeriesKeys) {
        derivedStateOf {
            stats.seriesSet.filter {
                showSeriesKeys.contains(it.value)
            }
        }
    }

    LaunchedEffect(showSeriesSet) {
        averageInfo = computeAverage(stats.dataMap, showSeriesSet)

        modelProducer.runTransaction {
            columnSeries {
                if (showSeriesSet.values.isNotEmpty()) {
                    showSeriesSet.values.forEach { key ->
                        series(stats.dataMap.map { it[key] ?: 0 })
                    }
                } else {
                    series(buildList { repeat(10) { add(0) } })
                }
            }
            extras { it[LegendLabelKey] = showSeriesSet.keys }
        }
    }

    val seriesColors = rememberChartSeriesColors()
    val primaryColor = MaterialTheme.colorScheme.primary
    val averageText = remember(averageInfo, primaryColor) {
        buildAnnotatedString {
            withSpanStyle(
                color = primaryColor,
                fontWeight = FontWeight.SemiBold,
                fontSize = 24.sp
            ) {
                append(averageInfo.second.toFixed(1).toString())
            }
            append(" ${averageInfo.first} votes")
        }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf)
    ) {
        Text(
            text = averageText,
            style = MaterialTheme.typography.bodyLarge.tabularNums(),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        CartesianChartHost(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            chart = rememberCartesianChart(
                rememberColumnCartesianLayer(
                    columnProvider = ColumnCartesianLayer.ColumnProvider.series(
                        seriesColors.map { color ->
                            rememberLineComponent(fill = Fill(color), thickness = 16.dp)
                        }
                    ),
                    columnCollectionSpacing = ContentMarginHalf,
                    mergeMode = { ColumnCartesianLayer.MergeMode.Stacked },
                ),
                startAxis = VerticalAxis.rememberStart(),
                bottomAxis = HorizontalAxis.rememberBottom(
                    itemPlacer = remember { HorizontalAxis.ItemPlacer.segmented() },
                    valueFormatter = { _, value, _ ->
                        (10 - value.roundToInt()).toString()
                    }
                ),
                layerPadding = { CartesianLayerPadding(scalableStart = 0.dp, scalableEnd = 0.dp) },
            ),
            modelProducer = modelProducer,
            zoomState = rememberVicoZoomState(zoomEnabled = false),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf, Alignment.End)
        ) {
            stats.seriesSet.onEachIndexed { index, entry ->
                val isSelected = showSeriesKeys.contains(entry.value)
                val seriesColor = seriesColors[index % seriesColors.size]
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    modifier = Modifier.clickWithoutRipped {
                        if (isSelected) {
                            showSeriesKeys.remove(entry.value)
                        } else {
                            showSeriesKeys.add(entry.value)
                        }
                    },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) seriesColor else MaterialTheme.colorScheme.outlineVariant)
                        )
                        Text(
                            text = entry.key,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            style = MaterialTheme.typography.labelSmall.tabularNums()
                        )
                    }
                }
            }
        }
    }
}

/**
 * 计算平均值
 *
 * @return 总人数/平均分
 */
private fun computeAverage(
    valueMapList: SerializeList<SerializeMap<String, Int>>,
    seriesSet: Map<String, String>,
): Pair<Int, Double> {
    val empty = (0 to 0.0)

    // 分数-人数 对应的 Map
    val scoreMap = mutableMapOf<Int, MutableList<Int>>()

    seriesSet.values.forEach {
        valueMapList.forEachIndexed { index, map ->
            val itemCountY = map[it] ?: 0
            val score = 10 - index
            scoreMap.getOrPut(score) { arrayListOf() }.add(itemCountY)
        }
    }

    val averageMap = scoreMap.entries.associate { it.key to it.value.sum() }
    val totalCount = averageMap.values.sum()
    val totalScore = averageMap.entries.sumOf { it.key * it.value }
    return if (totalCount == 0) empty else totalCount to totalScore / totalCount.toDouble()
}