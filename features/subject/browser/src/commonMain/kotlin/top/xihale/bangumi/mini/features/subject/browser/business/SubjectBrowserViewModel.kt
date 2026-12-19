package top.xihale.bangumi.mini.features.subject.browser.business

import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.types.SubjectSortBrowserType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.cache.CacheNamespace
import top.xihale.bangumi.mini.shared.core.types.cache.CacheScope
import top.xihale.bangumi.mini.shared.core.types.list.ListSubjectType
import top.xihale.bangumi.mini.shared.data.cache.CacheKey
import top.xihale.bangumi.mini.shared.data.cache.CacheOptions
import top.xihale.bangumi.mini.shared.data.cache.MultiLevelCache
import top.xihale.bangumi.mini.shared.data.cache.loadMultiLevelCacheIntoState
import top.xihale.bangumi.mini.shared.data.cache.writeMultiLevelCache
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.ListSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectBrowserBody
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

/**
 * [SubjectBrowserViewModel]
 *
 * @author why
 * @since 2025/1/12
 */
class SubjectBrowserViewModel(
    private val args: Screen.SubjectBrowser,
    private val multiLevelCache: MultiLevelCache,
) : BaseViewModel<SubjectBrowserState, SubjectBrowserSideEffect, SubjectBrowserEvent.Action>() {

    private val cacheKey = CacheKey.build(CacheNamespace.BROWSER, args.body.uniqueKey)
    private val cacheOptions = CacheOptions(
        namespace = CacheNamespace.BROWSER,
        scope = CacheScope.GLOBAL,
    )

    init {
        loadMultiLevelCacheIntoState(
            multiLevelCache = multiLevelCache,
            cacheKey = cacheKey,
            options = cacheOptions,
            canApply = { it.data == createInitialState() },
        )
    }

    override fun initBaseState() = UiState(
        data = createInitialState(),
        status = PageStatus.Idle,
    )

    private fun saveCache() {
        writeMultiLevelCache(
            multiLevelCache = multiLevelCache,
            cacheKey = cacheKey,
            options = cacheOptions,
        )
    }

    override fun createInitialState() = SubjectBrowserState(
        title = args.title,
        param = ListSubjectParam(
            type = ListSubjectType.BROWSER,
            browser = if (args.body != SubjectBrowserBody.Empty) args.body else {
                SubjectBrowserBody(
                    subjectType = SubjectType.ANIME,
                    sort = SubjectSortBrowserType.COLLECTS,
                )
            }
        )
    )

    override fun onEvent(event: SubjectBrowserEvent.Action) {
        when (event) {
            is SubjectBrowserEvent.Action.OnRefresh -> refresh(contentLoading = event.loading)
            is SubjectBrowserEvent.Action.OnUpdateBrowserSubjectParam -> onUpdateBrowserSubjectParam(event.body)
            SubjectBrowserEvent.Action.OnChangeLayoutMode -> onChangeLayoutMode()
        }
    }

    private fun onChangeLayoutMode() = intent {
        reduceData {
            state.copy(
                param = state.param.copy(
                    ui = state.param.ui.copy(
                        gridLayout = !state.param.ui.gridLayout
                    )
                )
            )
        }

        saveCache()
    }

    private fun onUpdateBrowserSubjectParam(body: SubjectBrowserBody) = intent {
        reduceData { state.copy(param = state.param.copy(browser = body)) }
        saveCache()
    }
}
