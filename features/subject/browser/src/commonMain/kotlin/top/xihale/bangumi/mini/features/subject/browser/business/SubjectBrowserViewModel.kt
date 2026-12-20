package top.xihale.bangumi.mini.features.subject.browser.business

import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.types.CollectionViewMode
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
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenViewMode

/**
 * 条目浏览页 ViewModel，负责维护筛选参数、Zen 视图偏好与 [MultiLevelCache] 持久化。
 *
 * @param args 路由入参
 * @param multiLevelCache 多级缓存实例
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
        ),
        viewMode = CollectionViewMode.MINIMAL,
    )

    override fun onEvent(event: SubjectBrowserEvent.Action) {
        when (event) {
            is SubjectBrowserEvent.Action.OnRefresh -> refresh(contentLoading = event.loading)
            is SubjectBrowserEvent.Action.OnUpdateBrowserSubjectParam -> onUpdateBrowserSubjectParam(event.body)
            SubjectBrowserEvent.Action.OnChangeLayoutMode -> onChangeLayoutMode()
            is SubjectBrowserEvent.Action.OnUpdateViewMode -> onUpdateViewMode(event.viewMode)
            is SubjectBrowserEvent.Action.OnUpdateDisplayOptions -> onUpdateDisplayOptions(event)
            is SubjectBrowserEvent.Action.OnApplyPreferences -> onApplyPreferences(event)
        }
    }

    private fun onChangeLayoutMode() = intent {
        reduceData {
            state.copy(viewMode = ZenViewMode.next(state.viewMode))
        }
        saveCache()
    }

    private fun onUpdateViewMode(@CollectionViewMode viewMode: Int) = intent {
        reduceData { state.copy(viewMode = viewMode) }
        saveCache()
    }

    private fun onUpdateDisplayOptions(event: SubjectBrowserEvent.Action.OnUpdateDisplayOptions) = intent {
        reduceData {
            state.copy(
                showRank = event.showRank,
                showScore = event.showScore,
                showDate = event.showDate,
                showComment = event.showComment,
                showTags = event.showTags,
            )
        }
        saveCache()
    }

    private fun onApplyPreferences(event: SubjectBrowserEvent.Action.OnApplyPreferences) = intent {
        reduceData {
            state.copy(
                param = state.param.copy(browser = event.body),
                viewMode = event.viewMode,
                showRank = event.showRank,
                showScore = event.showScore,
                showDate = event.showDate,
                showComment = event.showComment,
                showTags = event.showTags,
            )
        }
        saveCache()
    }

    private fun onUpdateBrowserSubjectParam(body: SubjectBrowserBody) = intent {
        reduceData { state.copy(param = state.param.copy(browser = body)) }
        saveCache()
    }
}
