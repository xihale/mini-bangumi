package top.xihale.bangumi.mini.features.subject.detail.page.chart

import androidx.compose.runtime.Composable
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.mvi.reduceError
import top.xihale.bangumi.mini.shared.data.repository.SubjectRepository
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.orbitmvi.orbit.syntax.Syntax


@Composable
fun koinSubjectDetailChartViewModel(subjectId: Long): SubjectDetailChartViewModel {
    return koinViewModel(
        key = subjectId.toString(),
        parameters = { parametersOf(subjectId) }
    )
}

class SubjectDetailChartViewModel(
    private val subjectRepository: SubjectRepository,
    private val subjectId: Long,
) : BaseViewModel<SubjectDetailChartState, Any, SubjectDetailChartEvent.Action>() {
    override fun initBaseState(): UiState<SubjectDetailChartState> = initBaseLoadingState()

    override fun createInitialState() = SubjectDetailChartState()

    override fun onEvent(event: SubjectDetailChartEvent.Action) {
        when (event) {
            is SubjectDetailChartEvent.Action.OnRefresh -> refresh(contentLoading = event.loading)
        }
    }

    override suspend fun Syntax<UiState<SubjectDetailChartState>, UiSideEffect<Any>>.refreshSync() {
        subjectRepository.fetchSubjectStats(subjectId)
            .onFailure { reduceError { it } }
            .onSuccess {
                reduceData(forceRefresh = true) { state.copy(stats = it) }
            }
    }
}