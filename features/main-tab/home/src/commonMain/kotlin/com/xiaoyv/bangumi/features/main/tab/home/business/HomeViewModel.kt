package com.xiaoyv.bangumi.features.main.tab.home.business

import androidx.lifecycle.viewModelScope
import com.xiaoyv.bangumi.core_resource.resources.Res
import com.xiaoyv.bangumi.core_resource.resources.home_recent_featured_prefix
import com.xiaoyv.bangumi.shared.core.mvi.BaseViewModel
import com.xiaoyv.bangumi.shared.core.mvi.PageStatus
import com.xiaoyv.bangumi.shared.core.mvi.UiSideEffect
import com.xiaoyv.bangumi.shared.core.mvi.UiState
import com.xiaoyv.bangumi.shared.core.mvi.reduceData
import com.xiaoyv.bangumi.shared.core.mvi.reduceError
import com.xiaoyv.bangumi.shared.core.types.SubjectSortBrowserType
import com.xiaoyv.bangumi.shared.core.types.SubjectType
import com.xiaoyv.bangumi.shared.core.types.list.ListSubjectType
import com.xiaoyv.bangumi.shared.core.types.cache.CacheNamespace
import com.xiaoyv.bangumi.shared.core.types.cache.CacheScope
import com.xiaoyv.bangumi.shared.core.utils.awaitAll
import com.xiaoyv.bangumi.shared.core.utils.currentWeekDay
import com.xiaoyv.bangumi.shared.core.utils.tomorrowWeekDay
import com.xiaoyv.bangumi.shared.data.cache.CacheKey
import com.xiaoyv.bangumi.shared.data.cache.CacheOptions
import com.xiaoyv.bangumi.shared.data.cache.MultiLevelCache
import com.xiaoyv.bangumi.shared.data.cache.loadMultiLevelCacheIntoState
import com.xiaoyv.bangumi.shared.data.cache.writeMultiLevelCache
import com.xiaoyv.bangumi.shared.data.manager.app.PersonalStateStore
import com.xiaoyv.bangumi.shared.data.model.request.list.subject.ListSubjectParam
import com.xiaoyv.bangumi.shared.data.model.request.list.subject.SubjectBrowserBody
import com.xiaoyv.bangumi.shared.data.model.response.bgm.ComposeHomeSection
import com.xiaoyv.bangumi.shared.data.model.response.bgm.ComposeHomepageCard
import com.xiaoyv.bangumi.shared.data.repository.SignRepository
import com.xiaoyv.bangumi.shared.data.repository.SubjectRepository
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.orbitmvi.orbit.syntax.Syntax

/**
 * [HomeViewModel]
 *
 * @author why
 * @since 2025/1/12
 */
class HomeViewModel(
    private val subjectRepository: SubjectRepository,
    private val signRepository: SignRepository,
    private val multiLevelCache: MultiLevelCache,
    personalStateStore: PersonalStateStore,
) : BaseViewModel<HomeState, HomeSideEffect, HomeEvent.Action>() {

    private val cacheKey = CacheKey.build(CacheNamespace.HOME, "main")
    private val cacheOptions = CacheOptions(
        namespace = CacheNamespace.HOME,
        scope = CacheScope.USER,
    )

    init {
        loadCacheAsync()
        personalStateStore.state
            .drop(1)
            .onEach {
                saveCache()
            }
            .launchIn(viewModelScope)
    }

    /**
     * 在后台线程读取并反序列化首页缓存，避免冷启动阻塞主线程
     */
    private fun loadCacheAsync() {
        loadMultiLevelCacheIntoState(
            multiLevelCache = multiLevelCache,
            cacheKey = cacheKey,
            options = cacheOptions,
            canApply = { it.data.hotSubjects.isEmpty() },
        )
    }

    private fun saveCache() {
        writeMultiLevelCache(
            multiLevelCache = multiLevelCache,
            cacheKey = cacheKey,
            options = cacheOptions,
            saveCondition = { it.hotSubjects.isNotEmpty() },
        )
    }

    override fun initBaseState() = UiState(
        data = createInitialState(),
        status = PageStatus.Loading,
    )

    override fun createInitialState() = HomeState()

    override suspend fun Syntax<UiState<HomeState>, UiSideEffect<HomeSideEffect>>.refreshSync() {
        onFetchAboveFold()
        coroutineScope {
            launch { onFetchTrendsSections() }
            launch { onFetchOnlineCount() }
        }
        saveCache()
    }

    override fun onEvent(event: HomeEvent.Action) {
        when (event) {
            is HomeEvent.Action.OnRefresh -> refresh(contentLoading = event.loading)
        }
    }

    private suspend fun onFetchOnlineCount() = subIntent {
        signRepository.fetchOnlineCount()
            .onSuccess {
                reduceData { state.copy(onlineCount = it) }
            }
    }

    /**
     * 优先请求首屏可见的热门轮播与每日放送数据，加快首页首屏可用速度
     */
    private suspend fun onFetchAboveFold() = subIntent {
        awaitAll(
            block1 = {
                subjectRepository.fetchSubjectList(
                    param = ListSubjectParam(
                        type = ListSubjectType.BROWSER,
                        browser = SubjectBrowserBody(
                            sort = SubjectSortBrowserType.TRENDS,
                            subjectType = SubjectType.ANIME,
                        )
                    ),
                    offset = 0, pageSize = 20
                )
            },
            block2 = { subjectRepository.fetchCalendar() },
        ).onFailure {
            reduceError { it }
        }.onSuccess {
            val weekDay = currentWeekDay().toString()
            val tomorrowWeekDay = tomorrowWeekDay().toString()
            val todayItems = it.data2[weekDay].orEmpty()
            val tomorrowItems = it.data2[tomorrowWeekDay].orEmpty()

            reduceData(forceRefresh = true) {
                state.copy(
                    hotSubjects = it.data1.toPersistentList(),
                    todayCalendar = todayItems.toPersistentList(),
                    todayTotal = tomorrowItems.sumOf { section -> section.watchers },
                    tomorrowCalendar = tomorrowItems.toPersistentList(),
                    tomorrow = tomorrowItems.sumOf { section -> section.watchers },
                )
            }
        }
    }

    /**
     * 在首屏数据就绪后再并行请求各分类趋势列表
     */
    private suspend fun onFetchTrendsSections() = subIntent {
        awaitAll(
            block1 = { subjectRepository.fetchTrends(SubjectType.ANIME, 20) },
            block2 = { subjectRepository.fetchTrends(SubjectType.BOOK, 20) },
            block3 = { subjectRepository.fetchTrends(SubjectType.MUSIC, 20) },
            block4 = { subjectRepository.fetchTrends(SubjectType.GAME, 20) },
            block5 = { subjectRepository.fetchTrends(SubjectType.REAL, 20) },
        ).onSuccess {
            val sections = persistentListOf(
                it.data1.toHomeSectionCard(SubjectType.ANIME),
                it.data2.toHomeSectionCard(SubjectType.BOOK),
                it.data3.toHomeSectionCard(SubjectType.MUSIC),
                it.data4.toHomeSectionCard(SubjectType.GAME),
                it.data5.toHomeSectionCard(SubjectType.REAL),
            )
            reduceData {
                state.copy(sections = sections)
            }
        }
    }

    private suspend fun List<ComposeHomeSection>.toHomeSectionCard(@SubjectType type: Int): ComposeHomepageCard {
        return ComposeHomepageCard(
            type = type,
            title = getString(Res.string.home_recent_featured_prefix) + getString(SubjectType.string(type)),
            subjects = map { it.subject }.toPersistentList()
        )
    }
}
