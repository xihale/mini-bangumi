package top.xihale.bangumi.mini.features.subject.detail.page

import androidx.compose.runtime.Composable
import top.xihale.bangumi.mini.features.subject.detail.page.chart.SubjectDetailChartRoute


/**
 * 条目详情评分统计图表标签页。
 *
 * @param subjectId 条目 ID。
 */
@Composable
fun SubjectDetailChartScreen(subjectId: Long) {
    SubjectDetailChartRoute(subjectId)
}

