package top.xihale.bangumi.mini.features.user.page

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Grid
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState as rememberComposeScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.patrykandpatrick.vico.multiplatform.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.multiplatform.cartesian.CartesianMeasuringContext
import com.patrykandpatrick.vico.multiplatform.cartesian.axis.Axis
import com.patrykandpatrick.vico.multiplatform.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.multiplatform.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.multiplatform.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.multiplatform.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.multiplatform.cartesian.data.columnSeries
import com.patrykandpatrick.vico.multiplatform.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.multiplatform.cartesian.rememberCartesianChart
import org.jetbrains.compose.resources.stringResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_all
import top.xihale.bangumi.mini.core_resource.resources.global_empty_content
import top.xihale.bangumi.mini.core_resource.resources.ic_action_checklist
import top.xihale.bangumi.mini.core_resource.resources.ic_action_star
import top.xihale.bangumi.mini.core_resource.resources.ic_bookmark_added
import top.xihale.bangumi.mini.core_resource.resources.ic_comment_count
import top.xihale.bangumi.mini.core_resource.resources.ic_done
import top.xihale.bangumi.mini.core_resource.resources.ic_process
import top.xihale.bangumi.mini.core_resource.resources.user_stat_average_score
import top.xihale.bangumi.mini.core_resource.resources.user_stat_collect
import top.xihale.bangumi.mini.core_resource.resources.user_stat_completion_rate
import top.xihale.bangumi.mini.core_resource.resources.user_stat_done
import top.xihale.bangumi.mini.core_resource.resources.user_stat_score_count
import top.xihale.bangumi.mini.core_resource.resources.user_stat_standard_deviation
import top.xihale.bangumi.mini.features.user.business.UserEvent
import top.xihale.bangumi.mini.features.user.business.UserState
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.utils.toFixed
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptyState
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpScrollState as rememberScrollState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.semanticColors
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenMetricTile
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenPillHeight
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSectionCard
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSegmentedBar
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSegmentedDivider
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSegmentedItem
import kotlin.math.roundToInt

/**
 * 用户空间“统计” Tab 页面，采用统一胶囊维度切换、色调 [ZenMetricTile] 指标网格与空态兜底评分柱状图。
 *
 * @param state 当前用户主页状态。
 * @param onUiEvent UI 导航事件回调。
 * @param onActionEvent 业务动作事件回调。
 */
@Composable
fun UserStateScreen(
    state: UserState,
    onUiEvent: (UserEvent.UI) -> Unit,
    onActionEvent: (UserEvent.Action) -> Unit,
) {
    var current by remember { mutableStateOf(SubjectType.UNKNOWN) }
    val allLabel = stringResource(Res.string.global_all)
    val filterTypes = remember(allLabel) {
        buildList {
            add(SubjectType.UNKNOWN)
            TabTokens.subjectTypeFilters.forEach { add(it.type) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = ContentMargin,
                end = ContentMargin,
                top = ContentMarginHalf,
                bottom = zenContentBottomPadding(),
            ),
        verticalArrangement = Arrangement.spacedBy(ContentMargin),
    ) {
        ZenSegmentedBar(
            modifier = Modifier.fillMaxWidth(),
            height = ZenPillHeight,
        ) {
            filterTypes.forEachIndexed { index, subjectType ->
                if (index > 0) {
                    ZenSegmentedDivider()
                }
                val label = if (subjectType == SubjectType.UNKNOWN) {
                    allLabel
                } else {
                    stringResource(SubjectType.string(subjectType))
                }
                ZenSegmentedItem(
                    modifier = Modifier.weight(1f),
                    label = label,
                    selected = current == subjectType,
                    onClick = { current = subjectType },
                    horizontalPadding = 4.dp,
                )
            }
        }

        val (collection, rating) = when (current) {
            SubjectType.ANIME -> state.user.stats.subject.anime to state.user.stats.rating.anime
            SubjectType.REAL -> state.user.stats.subject.real to state.user.stats.rating.real
            SubjectType.MUSIC -> state.user.stats.subject.music to state.user.stats.rating.music
            SubjectType.GAME -> state.user.stats.subject.game to state.user.stats.rating.game
            SubjectType.BOOK -> state.user.stats.subject.book to state.user.stats.rating.book
            else -> state.user.stats.subject.all to state.user.stats.rating.all
        }

        val semantic = MaterialTheme.semanticColors
        val completionPercent = if (collection.total > 0) {
            (collection.collect / collection.total.toFloat() * 100f).toFixed(2).toString() + "%"
        } else {
            "0.00%"
        }

        val gridGap = ContentMarginHalf
        Grid(
            config = {
                repeat(2) { column(minmax(0.dp, 1.fr)) }
                gap(gridGap)
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            ZenMetricTile(
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(Res.string.user_stat_collect),
                value = collection.total.toString(),
                icon = Res.drawable.ic_bookmark_added,
                accentColor = MaterialTheme.colorScheme.primary,
            )
            ZenMetricTile(
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(Res.string.user_stat_done),
                value = collection.collect.toString(),
                icon = Res.drawable.ic_done,
                accentColor = semantic.statusDone,
            )
            ZenMetricTile(
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(Res.string.user_stat_completion_rate),
                value = completionPercent,
                icon = Res.drawable.ic_process,
                accentColor = semantic.statusDoing,
            )
            ZenMetricTile(
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(Res.string.user_stat_average_score),
                value = rating.averageScore.toFixed(2).toString(),
                icon = Res.drawable.ic_action_star,
                accentColor = semantic.starGold,
            )
            ZenMetricTile(
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(Res.string.user_stat_standard_deviation),
                value = rating.standardDeviation.toFixed(2).toString(),
                icon = Res.drawable.ic_action_checklist,
                accentColor = MaterialTheme.colorScheme.tertiary,
            )
            ZenMetricTile(
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(Res.string.user_stat_score_count),
                value = rating.ratingCount.toString(),
                icon = Res.drawable.ic_comment_count,
                accentColor = MaterialTheme.colorScheme.secondary,
            )
        }

        val hasChartData = rating.infos.isNotEmpty() && rating.infos.any { it.count > 0 }
        ZenSectionCard(
            contentPadding = PaddingValues(ContentMargin),
        ) {
            if (hasChartData) {
                val modelProducer = remember { CartesianChartModelProducer() }
                LaunchedEffect(rating) {
                    modelProducer.runTransaction {
                        columnSeries { series(rating.infos.map { it.count }) }
                    }
                }
                CartesianChartHost(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    chart = rememberCartesianChart(
                        rememberColumnCartesianLayer(),
                        startAxis = VerticalAxis.rememberStart(),
                        bottomAxis = HorizontalAxis.rememberBottom(
                            valueFormatter = remember(rating.infos) {
                                object : CartesianValueFormatter {
                                    override fun format(
                                        context: CartesianMeasuringContext,
                                        value: Double,
                                        verticalAxisPosition: Axis.Position.Vertical?,
                                    ): CharSequence {
                                        return (10 - value).roundToInt().toString()
                                    }
                                }
                            }
                        ),
                    ),
                    modelProducer = modelProducer,
                )
            } else {
                ZenEmptyState(
                    modifier = Modifier.padding(vertical = ContentMargin),
                    title = stringResource(Res.string.global_empty_content),
                    onAction = null,
                )
            }
        }
    }
}
