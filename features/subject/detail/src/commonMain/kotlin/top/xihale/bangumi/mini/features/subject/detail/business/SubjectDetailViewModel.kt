package top.xihale.bangumi.mini.features.subject.detail.business

import androidx.lifecycle.viewModelScope
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.collect_firstly
import top.xihale.bangumi.mini.core_resource.resources.collect_success
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.mvi.postToast
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.mvi.reduceError
import top.xihale.bangumi.mini.shared.core.mvi.withActionLoading
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.LoadingState
import top.xihale.bangumi.mini.shared.core.types.cache.CacheNamespace
import top.xihale.bangumi.mini.shared.core.types.cache.CacheScope
import top.xihale.bangumi.mini.shared.core.utils.ResultZip2
import top.xihale.bangumi.mini.shared.core.utils.awaitAll
import top.xihale.bangumi.mini.shared.core.utils.errMsg
import top.xihale.bangumi.mini.shared.data.cache.CacheKey
import top.xihale.bangumi.mini.shared.data.cache.CacheOptions
import top.xihale.bangumi.mini.shared.data.cache.MultiLevelCache
import top.xihale.bangumi.mini.shared.data.cache.loadMultiLevelCacheIntoState
import top.xihale.bangumi.mini.shared.data.cache.writeMultiLevelCache
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectProgressParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.db.ComposeDoubanPhoto
import top.xihale.bangumi.mini.shared.data.repository.CollectionRepository
import top.xihale.bangumi.mini.shared.data.repository.SubjectRepository
import top.xihale.bangumi.mini.shared.data.repository.TopicRepository
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import org.jetbrains.compose.resources.getString
import org.orbitmvi.orbit.syntax.Syntax

/**
 * [SubjectDetailViewModel]
 *
 * @author why
 * @since 2025/1/12
 */
class SubjectDetailViewModel(
    private val args: Screen.SubjectDetail,
    private val subjectRepository: SubjectRepository,
    private val topicRepository: TopicRepository,
    private val multiLevelCache: MultiLevelCache,
    private val collectionRepository: CollectionRepository,
    private val personalStateStore: PersonalStateStore,
    private val userManager: UserManager,
) : BaseViewModel<SubjectDetailState, SubjectDetailSideEffect, SubjectDetailEvent.Action>() {

    private val cacheKey = CacheKey.build(CacheNamespace.SUBJECT, args.subjectId)
    private val cacheOptions = CacheOptions(
        namespace = CacheNamespace.SUBJECT,
        scope = CacheScope.USER,
        tags = setOf("subject:${args.subjectId}"),
    )

    init {
        loadMultiLevelCacheIntoState(
            multiLevelCache = multiLevelCache,
            cacheKey = cacheKey,
            options = cacheOptions,
            enable = userManager.settings.ui.cacheState,
            canApply = { it.data.subject == ComposeSubject.Empty },
            transform = { it.copy(selectedTab = args.selectedTab) },
        )

        // 条目更新
        viewModelScope.launch {
            personalStateStore.onSubjectUpdated
                .filter { it.id == args.subjectId }
                .collect { event ->
                    intent {
                        reduceData { state.copy(subject = event.data) }
                        saveCache()
                    }
                }
        }
    }


    override fun initBaseState() = UiState(
        data = createInitialState(),
        status = PageStatus.Loading,
    )

    override fun createInitialState(): SubjectDetailState {
        return SubjectDetailState(
            id = args.subjectId,
            selectedTab = args.selectedTab,
            subject = ComposeSubject.Empty,
        )
    }

    private fun saveCache() {
        writeMultiLevelCache(
            multiLevelCache = multiLevelCache,
            cacheKey = cacheKey,
            options = cacheOptions,
            enable = userManager.settings.ui.cacheState,
            saveCondition = { it.subject != ComposeSubject.Empty },
        )
    }

    override fun onEvent(event: SubjectDetailEvent.Action) {
        when (event) {
            is SubjectDetailEvent.Action.OnRefresh -> refresh(event.loading)
            is SubjectDetailEvent.Action.DeleteCollection -> onDeleteCollection()
            is SubjectDetailEvent.Action.OnUpdateEpisodeCollection -> onUpdateEpisodeCollection(event.episodes, event.type)
            is SubjectDetailEvent.Action.OnUpdateSubjectCollection -> onUpdateSubjectCollection(event.update, event.showLoadingDialog)
            is SubjectDetailEvent.Action.OnUpdateSubjectProgress -> onUpdateSubjectProgress(event.update)
        }
    }

    override suspend fun Syntax<UiState<SubjectDetailState>, UiSideEffect<SubjectDetailSideEffect>>.refreshSync() {
        subjectRepository.fetchSubjectDetail(args.subjectId)
            .onFailure {
                reduceError { it }
            }
            .onSuccess { detail ->
                reduceData {
                    val isSameSubject = state.subject.id == detail.id
                    state.copy(
                        subject = detail.copy(
                            episodes = if (isSameSubject) state.subject.episodes else detail.episodes,
                            webInfo = if (isSameSubject) state.subject.webInfo else detail.webInfo,
                        )
                    )
                }

                onRefreshSecondaryData(detail)
            }
    }


    /**
     * 首屏主体渲染完成后，并发回填章节、Web 详情与我的标签、角色、关联条目、豆瓣预览和巡礼数据。
     *
     * @param detail 首屏已拉取的条目主体数据。
     */
    private suspend fun onRefreshSecondaryData(detail: ComposeSubject) = subIntent {
        reduceData { state.copy(previewLoading = LoadingState.Loading) }

        supervisorScope {
            launch {
                subjectRepository.fetchSubjectAllEpisodes(args.subjectId, type = null)
                    .onSuccess { episodes ->
                        reduceData {
                            state.copy(subject = state.subject.copy(episodes = episodes.toPersistentList()))
                        }
                    }
            }
            launch {
                subjectRepository.fetchSubjectWebInfoAndTags(args.subjectId)
                    .onSuccess { (webInfo, myTags) ->
                        reduceData {
                            state.copy(
                                subject = state.subject.copy(webInfo = webInfo),
                                myTags = myTags.toPersistentList(),
                            )
                        }
                    }
            }
            launch {
                subjectRepository.fetchSubjectCharacter(args.subjectId, limit = 12)
                    .onSuccess { characters ->
                        reduceData { state.copy(characters = characters.toPersistentList()) }
                    }
            }
            launch {
                subjectRepository.fetchSubjectRelated(args.subjectId)
                    .onSuccess { related ->
                        reduceData { state.copy(related = related.toPersistentList()) }
                    }
            }
            launch {
                subjectRepository.fetchSubjectParade(args.subjectId)
                    .onSuccess { parade ->
                        reduceData { state.copy(parade = parade) }
                    }
            }
            launch {
                val preview = subjectRepository.fetchSubjectPreview(detail)
                    .getOrDefault(ComposeDoubanPhoto.Empty)
                reduceData {
                    state.copy(
                        photo = preview,
                        previewLoading = LoadingState.NotLoading,
                    )
                }
            }
        }

        personalStateStore.emitSubjectUpdated(args.subjectId, state.data.subject)
    }


    /**
     * 更新收藏
     */
    private fun onUpdateSubjectCollection(update: CollectionSubjectParam, showLoadingDialog: Boolean) = intent {
        reduceData { state.copy(loading = LoadingState.Loading) }

        withActionLoading(enable = showLoadingDialog) { collectionRepository.submitUpdateSubjectCollection(args.subjectId, update) }
            .onFailure {
                postToast { it.errMsg }

                reduceData { state.copy(loading = LoadingState.Error(it)) }
            }
            .onSuccess {
                postToast { getString(Res.string.collect_success) }
                reduceData { state.copy(loading = LoadingState.NotLoading) }

                personalStateStore.emitSubjectUpdated(
                    id = args.subjectId,
                    data = state.data.subject.copy(interest = state.data.subject.interest.updateFrom(update)),
                    isMutation = true,
                )
                personalStateStore.emitUpdateTrackingSuccess(args.subjectId)
            }
    }

    /**
     * 更新进度
     */
    private fun onUpdateSubjectProgress(update: CollectionSubjectProgressParam) = intent {
        withActionLoading {
            collectionRepository.submitUpdateSubjectProgress(args.subjectId, update)
                .mapCatching { onRefreshTrackingData().getOrThrow() }
        }.onFailure {
            postToast { it.errMsg }
        }.onSuccess {
            val updatedSubject = state.data.subject.copy(
                episodes = it.data2.toPersistentList(),
                eps = it.data1.eps,
                volumes = it.data1.volumes,
                interest = it.data1.interest,
                collection = it.data1.collection,
                rating = it.data1.rating,
            )
            reduceData {
                state.copy(subject = updatedSubject)
            }

            personalStateStore.emitSubjectUpdated(
                id = args.subjectId,
                data = updatedSubject,
                isMutation = true,
            )
            personalStateStore.emitUpdateTrackingSuccess(args.subjectId)
        }
    }

    /**
     * 更新EP的进度
     */
    private fun onUpdateEpisodeCollection(episodes: List<ComposeEpisode>, type: Int) = intent {
        if (state.data.subject.interest.type == CollectionType.UNKNOWN) {
            postToast { getString(Res.string.collect_firstly) }
            return@intent
        }

        withActionLoading {
            collectionRepository.submitUpdateUserEpisode(args.subjectId, episodes, type)
                .mapCatching { onRefreshTrackingData().getOrThrow() }
        }.onFailure {
            postToast { it.errMsg }
        }.onSuccess {
            val updatedSubject = state.data.subject.copy(
                episodes = it.data2.toPersistentList(),
                eps = it.data1.eps,
                volumes = it.data1.volumes,
                interest = it.data1.interest,
                collection = it.data1.collection,
                rating = it.data1.rating,
            )
            reduceData {
                state.copy(subject = updatedSubject)
            }

            personalStateStore.emitSubjectUpdated(
                id = args.subjectId,
                data = updatedSubject,
                isMutation = true,
            )
            personalStateStore.emitUpdateTrackingSuccess(args.subjectId)
        }
    }

    /**
     * 删除收藏
     */
    private fun onDeleteCollection() = intent {
        withActionLoading { collectionRepository.submitRemoveSubjectCollection(args.subjectId) }
            .onFailure { postToast { it.errMsg } }
            .onSuccess {
                personalStateStore.emitSubjectUpdated(
                    id = args.subjectId,
                    data = state.data.run {
                        subject.copy(interest = subject.interest.copy(type = CollectionType.UNKNOWN))
                    },
                    isMutation = true,
                )
                personalStateStore.emitUpdateTrackingSuccess(args.subjectId)
            }
    }

    private suspend fun onRefreshTrackingData(): Result<ResultZip2<ComposeSubject, List<ComposeEpisode>>> {
        return awaitAll(
            block1 = { subjectRepository.fetchSubjectDetail(args.subjectId) },
            block2 = { subjectRepository.fetchSubjectAllEpisodes(args.subjectId, type = null) }
        )
    }
}
