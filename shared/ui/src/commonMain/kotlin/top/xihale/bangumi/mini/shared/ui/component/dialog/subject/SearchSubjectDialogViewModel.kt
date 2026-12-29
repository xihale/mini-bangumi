package top.xihale.bangumi.mini.shared.ui.component.dialog.subject

import androidx.compose.ui.text.input.TextFieldValue
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.types.list.ListSubjectType
import top.xihale.bangumi.mini.shared.core.utils.toUiError
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.ListSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectSearchBody
import top.xihale.bangumi.mini.shared.data.repository.SubjectRepository

internal const val SEARCH_SUBJECT_DEBOUNCE_MS = 300L
private const val SEARCH_SUBJECT_PAGE_SIZE = 20

/**
 * 条目搜索弹窗的状态管理。
 *
 * @param subjectRepository 条目数据仓库
 */
class SearchSubjectDialogViewModel(
    private val subjectRepository: SubjectRepository,
) : BaseViewModel<SearchSubjectDialogState, SearchSubjectDialogSideEffect, SearchSubjectDialogEvent>() {
    private var searchJob: Job? = null
    private var latestQueryText: String = ""
    private var pendingKeyword: String? = null
    private var lastQueriedKeyword: String = ""

    override fun createInitialState() = SearchSubjectDialogState()

    override fun onEvent(event: SearchSubjectDialogEvent) {
        when (event) {
            is SearchSubjectDialogEvent.OnQueryChange -> onQueryChange(event.query)
            SearchSubjectDialogEvent.OnSearch,
            SearchSubjectDialogEvent.OnRetry -> onSearchImmediate()
            SearchSubjectDialogEvent.OnClear -> onClear()
        }
    }

    private fun onQueryChange(query: TextFieldValue) {
        latestQueryText = query.text
        intent {
            reduceData { state.copy(query = query) }
        }

        val trimmed = query.text.trim()
        if (trimmed.isEmpty()) {
            cancelSearchAndResetToIdle()
            return
        }

        if (trimmed == pendingKeyword) {
            return
        }

        if (pendingKeyword == null && trimmed == lastQueriedKeyword) {
            return
        }

        searchJob?.cancel()
        if (trimmed == lastQueriedKeyword) {
            pendingKeyword = null
            return
        }

        scheduleSearch(keyword = trimmed, debounce = true)
    }

    private fun onSearchImmediate() {
        val trimmed = latestQueryText.trim()
        if (trimmed.isEmpty()) {
            cancelSearchAndResetToIdle()
            return
        }

        searchJob?.cancel()
        scheduleSearch(keyword = trimmed, debounce = false)
    }

    private fun onClear() {
        latestQueryText = ""
        searchJob?.cancel()
        pendingKeyword = null
        lastQueriedKeyword = ""
        intent {
            reduceData {
                state.copy(
                    query = TextFieldValue(),
                    subjects = persistentListOf(),
                    status = SearchSubjectDialogStatus.Idle,
                )
            }
        }
    }

    private fun cancelSearchAndResetToIdle() {
        searchJob?.cancel()
        pendingKeyword = null
        lastQueriedKeyword = ""
        intent {
            reduceData {
                state.copy(
                    subjects = persistentListOf(),
                    status = SearchSubjectDialogStatus.Idle,
                )
            }
        }
    }

    private fun scheduleSearch(keyword: String, debounce: Boolean) {
        pendingKeyword = keyword
        searchJob = intent {
            if (debounce) {
                delay(SEARCH_SUBJECT_DEBOUNCE_MS)
            }

            lastQueriedKeyword = keyword
            reduceData {
                state.copy(status = SearchSubjectDialogStatus.Loading)
            }

            val result = subjectRepository.fetchSubjectList(
                param = ListSubjectParam(
                    type = ListSubjectType.SEARCH,
                    search = SubjectSearchBody(keyword = keyword),
                ),
                offset = 0,
                pageSize = SEARCH_SUBJECT_PAGE_SIZE,
            )
            currentCoroutineContext().ensureActive()

            if (pendingKeyword == keyword) {
                pendingKeyword = null
            }

            result.onFailure { throwable ->
                reduceData {
                    state.copy(
                        subjects = persistentListOf(),
                        status = SearchSubjectDialogStatus.Error(throwable.toUiError()),
                    )
                }
            }.onSuccess { items ->
                val subjects = items.map { it.subject }.toPersistentList()
                reduceData {
                    state.copy(
                        subjects = subjects,
                        status = if (subjects.isEmpty()) {
                            SearchSubjectDialogStatus.Empty(keyword = keyword)
                        } else {
                            SearchSubjectDialogStatus.Success
                        },
                    )
                }
            }
        }
    }
}
