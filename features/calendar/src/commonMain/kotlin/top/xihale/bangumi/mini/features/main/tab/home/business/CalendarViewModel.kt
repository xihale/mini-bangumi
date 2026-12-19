package top.xihale.bangumi.mini.features.main.tab.home.business

import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.mvi.reduceError
import top.xihale.bangumi.mini.shared.core.types.cache.CacheNamespace
import top.xihale.bangumi.mini.shared.core.types.cache.CacheScope
import top.xihale.bangumi.mini.shared.data.cache.CacheKey
import top.xihale.bangumi.mini.shared.data.cache.CacheOptions
import top.xihale.bangumi.mini.shared.data.cache.MultiLevelCache
import top.xihale.bangumi.mini.shared.data.cache.loadMultiLevelCacheIntoState
import top.xihale.bangumi.mini.shared.data.cache.writeMultiLevelCache
import top.xihale.bangumi.mini.shared.data.repository.AniListRepository
import top.xihale.bangumi.mini.shared.data.repository.SubjectRepository
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlinx.collections.immutable.toPersistentMap
import org.orbitmvi.orbit.syntax.Syntax

/**
 * [CalendarViewModel]
 *
 * @author why
 * @since 2025/1/12
 */
class CalendarViewModel(
    private val args: Screen.Calendar,
    private val multiLevelCache: MultiLevelCache,
    private val subjectRepository: SubjectRepository,
    private val aniListRepository: AniListRepository
) : BaseViewModel<CalendarState, CalendarSideEffect, CalendarEvent.Action>() {

    private val cacheKey = CacheKey.build(CacheNamespace.CALENDAR, args.isToday)
    private val cacheOptions = CacheOptions(
        namespace = CacheNamespace.CALENDAR,
        scope = CacheScope.GLOBAL,
    )

    init {
        loadMultiLevelCacheIntoState(
            multiLevelCache = multiLevelCache,
            cacheKey = cacheKey,
            options = cacheOptions,
            canApply = { it.data.calendarMap.isEmpty() },
            transform = { it.copy(isToday = args.isToday) },
        )
    }

    override fun initBaseState() = UiState(
        data = createInitialState(),
        status = PageStatus.Loading,
    )

    override fun createInitialState() = CalendarState(
        isToday = args.isToday
    )

    private fun saveCache() {
        writeMultiLevelCache(
            multiLevelCache = multiLevelCache,
            cacheKey = cacheKey,
            options = cacheOptions,
            saveCondition = { it.calendarMap.isNotEmpty() },
        )
    }

    override fun onEvent(event: CalendarEvent.Action) {
        when (event) {
            is CalendarEvent.Action.OnRefresh -> refresh(contentLoading = event.loading)
            CalendarEvent.Action.OnChangeLayoutMode -> onChangeLayoutMode()
        }
    }

    override suspend fun Syntax<UiState<CalendarState>, UiSideEffect<CalendarSideEffect>>.refreshSync() {
        subjectRepository.fetchCalendar()
            .onFailure { reduceError { it } }
            .onSuccess {
                reduceData { state.copy(calendarMap = it.toPersistentMap()) }
            }

        saveCache()

    }

    private fun onChangeLayoutMode() = intent {
        reduceData { state.copy(isGrid = !state.isGrid) }

        saveCache()
    }
}
