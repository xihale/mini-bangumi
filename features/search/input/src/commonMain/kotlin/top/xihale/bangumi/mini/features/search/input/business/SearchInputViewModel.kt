package top.xihale.bangumi.mini.features.search.input.business

import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.viewModelScope
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.mvi.postEffect
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.utils.asTextFieldValue
import top.xihale.bangumi.mini.shared.core.utils.limit
import top.xihale.bangumi.mini.shared.core.utils.mutableStateFlowOf
import top.xihale.bangumi.mini.shared.data.repository.DatabaseRepository
import top.xihale.bangumi.mini.shared.data.repository.SubjectRepository
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import org.orbitmvi.orbit.syntax.Syntax
import kotlin.time.Clock

/**
 * [SearchInputViewModel]
 *
 * @param args 搜索输入页路由参数
 * @param subjectRepository 条目数据仓储
 * @param databaseRepository 本地数据库仓储
 * @author why
 * @since 2025/1/12
 */
class SearchInputViewModel(
    private val args: Screen.SearchInput,
    private val subjectRepository: SubjectRepository,
    private val databaseRepository: DatabaseRepository,
) : BaseViewModel<SearchInputState, SearchInputSideEffect, SearchInputEvent.Action>() {
    private val search = mutableStateFlowOf(args.query)
    private var searchSubmitted = false

    init {
        search
            .debounce(100)
            .flatMapLatest { query -> subjectRepository.fetchSearchSuggestion(query) }
            .onEach {
                it.onSuccess { suggestion ->
                    intent {
                        reduceData { state.copy(suggestions = suggestion.words.orEmpty()) }
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    override fun createInitialState() =
        SearchInputState(query = args.query.asTextFieldValue())

    override suspend fun Syntax<UiState<SearchInputState>, UiSideEffect<SearchInputSideEffect>>.refreshSync() {
        refreshHistory()
    }

    private fun refreshHistory() = intent {
        val histories = databaseRepository.querySearchHistory()
        reduceData { state.copy(histories = histories) }
    }

    override fun onEvent(event: SearchInputEvent.Action) {
        when (event) {
            is SearchInputEvent.Action.OnRefresh -> refresh(false)
            is SearchInputEvent.Action.OnQueryChange -> onQueryChange(event.query)
            is SearchInputEvent.Action.OnSearch -> onSearch()
            is SearchInputEvent.Action.OnClearHistory -> onClearHistory()
            is SearchInputEvent.Action.OnDeleteHistory -> onDeleteHistory(event.keyword)
        }
    }

    private fun onClearHistory() = intent {
        databaseRepository.clearSearchHistory()
        refreshHistory()
    }

    private fun onDeleteHistory(keyword: String) = intent {
        databaseRepository.deleteSearchHistory(keyword)
        refreshHistory()
    }

    private fun onQueryChange(value: TextFieldValue) = intent {
        val previousQuery = state.data.query.text
        val fieldValue = value.limit(50)
        reduceData { state.copy(query = fieldValue) }

        search.update { fieldValue.text.trim() }

        // 仅在输入从非空变为空白时刷新历史，避免空白状态下光标变化重复查库
        if (previousQuery.isNotBlank() && fieldValue.text.isBlank()) {
            refreshHistory()
        }
    }

    private fun onSearch() = intent {
        if (searchSubmitted) return@intent

        val text = state.data.query.text.trim()
        if (text.isNotBlank()) {
            searchSubmitted = true
            databaseRepository.saveSearchHistory(
                keyword = text,
                timestamp = Clock.System.now().toEpochMilliseconds(),
            )

            postEffect { SearchInputSideEffect.OnSearchResult(text) }
        }
    }
}
