package top.xihale.bangumi.mini.features.subject.detail.page.chart

import androidx.compose.runtime.Immutable
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectStats
import kotlinx.serialization.SerialName

@Immutable
data class SubjectDetailChartState(
    @SerialName("stats") val stats: ComposeSubjectStats = ComposeSubjectStats.Empty,
)