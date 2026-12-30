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
import top.xihale.bangumi.mini.shared.core.mvi.reduceStatus
import top.xihale.bangumi.mini.shared.core.mvi.withActionLoading
import top.xihale.bangumi.mini.shared.core.network.ResourcePriorityCoordinator
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.LoadingState
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.cache.CacheNamespace
import top.xihale.bangumi.mini.shared.core.types.cache.CacheScope
import top.xihale.bangumi.mini.shared.core.utils.ResultZip2
import top.xihale.bangumi.mini.shared.core.utils.awaitAll
import top.xihale.bangumi.mini.shared.core.utils.toUiError
import top.xihale.bangumi.mini.shared.data.cache.CacheKey
import top.xihale.bangumi.mini.shared.data.cache.CacheOptions
import top.xihale.bangumi.mini.shared.data.cache.MultiLevelCache
import top.xihale.bangumi.mini.shared.data.cache.loadMultiLevelCacheIntoState
import top.xihale.bangumi.mini.shared.data.cache.peekMemory
import top.xihale.bangumi.mini.shared.data.cache.writeMultiLevelCache
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectProgressParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectWebInfo
import top.xihale.bangumi.mini.shared.data.model.response.db.ComposeDoubanPhoto
import top.xihale.bangumi.mini.shared.data.repository.CollectionRepository
import top.xihale.bangumi.mini.shared.data.repository.SubjectRepository
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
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

    private var secondaryJob: Job? = null
    private var refreshGeneration: Long = 0L

    init {
        loadMultiLevelCacheIntoState(
            multiLevelCache = multiLevelCache,
            cacheKey = cacheKey,
            options = cacheOptions,
            enable = userManager.settings.ui.cacheState,
            canApply = { it.data.subject == ComposeSubject.Empty },
            transform = { it.copy(selectedTab = args.selectedTab) },
        )

        // 条目更新：安全合并，避免外部事件携带空的 episodes/webInfo 覆盖本地已加载的数据，并跳过无变化的自回显
        viewModelScope.launch {
            personalStateStore.onSubjectUpdated
                .filter { it.id == args.subjectId }
                .collect { event ->
                    intent {
                        val incoming = event.data
                        val current = state.data.subject
                        val merged = mergeUpdatedSubject(current = current, incoming = incoming)
                        if (merged == current) return@intent
                        reduceData {
                            val latestMerged = mergeUpdatedSubject(current = state.subject, incoming = incoming)
                            if (latestMerged == state.subject) state else state.copy(subject = latestMerged)
                        }
                        saveCache()
                    }
                }
        }
    }


    override fun initBaseState(): UiState<SubjectDetailState> {
        if (userManager.settings.ui.cacheState) {
            val cached = multiLevelCache.peekMemory<SubjectDetailState>(
                key = cacheKey,
                options = cacheOptions,
            )
            if (cached != null && cached.data.subject != ComposeSubject.Empty) {
                return UiState(
                    data = cached.data.copy(selectedTab = args.selectedTab),
                    status = PageStatus.Idle,
                )
            }
        }
        return UiState(
            data = createInitialState(),
            status = PageStatus.Loading,
        )
    }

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
            is SubjectDetailEvent.Action.OnUpdateSubjectCollection -> onUpdateSubjectCollection(
                update = event.update,
                showLoadingDialog = event.showLoadingDialog,
                progressUpdate = event.progressUpdate,
            )
            is SubjectDetailEvent.Action.OnUpdateSubjectProgress -> onUpdateSubjectProgress(event.update)
        }
    }

    /**
     * 并行触发条目主体与不依赖主体字段的次要请求。
     *
     * 主体接口成功后立即切换页面状态为 [PageStatus.Idle] 并落盘缓存，确保收藏信息与骨架屏退出
     * 不被任何次要接口或图片加载阻塞；章节列表在缓存未知类型或属于动画/三次元/音乐时直接并行拉取，
     * 避免首屏多等一个往返，巡礼与豆瓣预览则等待主体结果以确认条目类型与检索标题。
     */
    override suspend fun Syntax<UiState<SubjectDetailState>, UiSideEffect<SubjectDetailSideEffect>>.refreshSync() {
        val generation = ++refreshGeneration
        secondaryJob?.cancel()

        val detailDeferred = CompletableDeferred<ComposeSubject?>()
        val knownSubject = state.data.subject.takeIf { it.id == args.subjectId && it != ComposeSubject.Empty }
        val knownType = knownSubject?.type
        val shouldFetchEpisodes = knownType == null ||
            knownType == SubjectType.ANIME ||
            knownType == SubjectType.REAL ||
            knownType == SubjectType.MUSIC

        launchSecondaryData(
            generation = generation,
            detailDeferred = detailDeferred,
            shouldFetchEpisodes = shouldFetchEpisodes,
        )

        ResourcePriorityCoordinator.withCriticalTask {
            subjectRepository.fetchSubjectDetail(args.subjectId)
        }
            .onFailure { error ->
                detailDeferred.complete(null)
                if (generation != refreshGeneration) return@onFailure
                if (state.data.subject == ComposeSubject.Empty) {
                    reduceError { error }
                } else {
                    postToast { error.toUiError().resolve() }
                }
            }
            .onSuccess { detail ->
                detailDeferred.complete(detail)
                if (generation != refreshGeneration) return@onSuccess
                reduce {
                    val canPreserveLoadedFields = state.data.subject.id == 0L || state.data.subject.id == detail.id
                    val mergedSubject = detail.copy(
                        episodes = if (canPreserveLoadedFields) {
                            state.data.subject.episodes.ifEmpty { detail.episodes }
                        } else {
                            detail.episodes
                        },
                        webInfo = if (canPreserveLoadedFields && state.data.subject.webInfo != ComposeSubjectWebInfo.Empty) {
                            state.data.subject.webInfo
                        } else {
                            detail.webInfo
                        },
                    )
                    state.copy(
                        data = state.data.copy(subject = mergedSubject),
                        status = if (state.status == PageStatus.Loading) PageStatus.Idle else state.status,
                    )
                }
                saveCache()
            }
    }

    /**
     * 在独立协程中并发加载次要区块数据，并按独立请求与主体依赖请求分两批合并提交状态，
     * 减少重组次数同时不阻塞首屏主体与收藏信息渲染。
     *
     * @param generation 本次刷新代次，用于丢弃过期响应。
     * @param detailDeferred 主体接口结果，供依赖条目类型与标题的巡礼/预览请求等待。
     * @param shouldFetchEpisodes 是否立即并行拉取章节列表。
     */
    private fun launchSecondaryData(
        generation: Long,
        detailDeferred: CompletableDeferred<ComposeSubject?>,
        shouldFetchEpisodes: Boolean,
    ) {
        secondaryJob = viewModelScope.launch(Dispatchers.IO) {
            intent {
                if (generation != refreshGeneration) return@intent
                if (state.data.previewLoading != LoadingState.Loading) {
                    reduceData { state.copy(previewLoading = LoadingState.Loading) }
                }
            }

            supervisorScope {
                launch {
                    val episodesDeferred = if (shouldFetchEpisodes) {
                        async {
                            runSecondaryRequest {
                                subjectRepository.fetchSubjectAllEpisodes(args.subjectId, type = null)
                            }
                        }
                    } else {
                        null
                    }
                    val webInfoDeferred = async {
                        runSecondaryRequest {
                            subjectRepository.fetchSubjectWebInfoAndTags(args.subjectId)
                        }
                    }
                    val charactersDeferred = async {
                        runSecondaryRequest {
                            subjectRepository.fetchSubjectCharacter(args.subjectId, limit = 12)
                        }
                    }
                    val relatedDeferred = async {
                        runSecondaryRequest {
                            subjectRepository.fetchSubjectRelated(args.subjectId)
                        }
                    }
                    val recommendationsDeferred = async {
                        runSecondaryRequest {
                            subjectRepository.fetchSubjectRecommendations(args.subjectId)
                        }
                    }

                    val episodes = episodesDeferred?.await()?.getOrNull()
                    val webInfoAndTags = webInfoDeferred.await().getOrNull()
                    val characters = charactersDeferred.await().getOrNull()
                    val related = relatedDeferred.await().getOrNull()
                    val recommendations = recommendationsDeferred.await().getOrNull()

                    if (
                        episodes == null &&
                        webInfoAndTags == null &&
                        characters == null &&
                        related == null &&
                        recommendations == null
                    ) {
                        return@launch
                    }

                    intent {
                        if (generation != refreshGeneration) return@intent
                        reduceData {
                            val updatedSubject = state.subject.copy(
                                episodes = episodes?.toPersistentList() ?: state.subject.episodes,
                                webInfo = webInfoAndTags?.first ?: state.subject.webInfo,
                            )
                            state.copy(
                                subject = updatedSubject,
                                myTags = webInfoAndTags?.second?.toPersistentList() ?: state.myTags,
                                characters = characters?.toPersistentList() ?: state.characters,
                                related = related?.toPersistentList() ?: state.related,
                                recommendations = recommendations?.toPersistentList() ?: state.recommendations,
                            )
                        }
                    }
                }

                launch {
                    val detail = detailDeferred.await()
                    if (generation != refreshGeneration) return@launch
                    if (detail == null || (detail.type != SubjectType.ANIME && detail.type != SubjectType.REAL)) {
                        intent {
                            if (generation != refreshGeneration) return@intent
                            if (state.data.previewLoading != LoadingState.NotLoading) {
                                reduceData { state.copy(previewLoading = LoadingState.NotLoading) }
                            }
                        }
                        return@launch
                    }

                    val paradeDeferred = async {
                        runSecondaryRequest { subjectRepository.fetchSubjectParade(args.subjectId) }
                    }
                    val previewDeferred = async {
                        runSecondaryRequest { subjectRepository.fetchSubjectPreview(detail) }
                    }
                    val parade = paradeDeferred.await().getOrNull()
                    val previewResult = previewDeferred.await()

                    intent {
                        if (generation != refreshGeneration) return@intent
                        reduceData {
                            state.copy(
                                parade = parade ?: state.parade,
                                photo = previewResult.getOrNull() ?: state.photo,
                                previewLoading = previewResult.fold(
                                    onSuccess = { LoadingState.NotLoading },
                                    onFailure = { LoadingState.Error(it) },
                                ),
                            )
                        }
                    }
                }
            }

            if (generation == refreshGeneration) {
                saveCache()
            }
        }
    }

    private fun mergeUpdatedSubject(
        current: ComposeSubject,
        incoming: ComposeSubject,
    ): ComposeSubject = if (current.id == incoming.id) {
        incoming.copy(
            episodes = incoming.episodes.ifEmpty { current.episodes },
            webInfo = if (incoming.webInfo == ComposeSubjectWebInfo.Empty) current.webInfo else incoming.webInfo,
        )
    } else {
        incoming
    }

    private suspend inline fun <T> runSecondaryRequest(
        crossinline block: suspend () -> Result<T>,
    ): Result<T> = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        Result.failure(e)
    }

    override fun onCleared() {
        secondaryJob?.cancel()
        super.onCleared()
    }


    /**
     * 更新收藏；若同时携带书籍阅读进度更新，则在收藏保存成功后顺次提交进度。
     *
     * 当收藏已保存但进度提交失败时，通过提示条上报进度错误且保留已保存的收藏状态。
     *
     * @param update 要提交的收藏元数据参数。
     * @param showLoadingDialog 是否展示全局阻塞加载弹窗。
     * @param progressUpdate 可选的书籍章节/卷数进度更新参数。
     */
    private fun onUpdateSubjectCollection(
        update: CollectionSubjectParam,
        showLoadingDialog: Boolean,
        progressUpdate: CollectionSubjectProgressParam? = null,
    ) = intent {
        reduceData { state.copy(loading = LoadingState.Loading) }

        withActionLoading(enable = showLoadingDialog) { collectionRepository.submitUpdateSubjectCollection(args.subjectId, update) }
            .onFailure {
                reduceData { state.copy(loading = LoadingState.Error(it)) }
            }
            .onSuccess {
                var updatedSubject = state.data.subject.copy(interest = state.data.subject.interest.updateFrom(update))
                reduceData { state.copy(subject = updatedSubject) }

                if (progressUpdate != null) {
                    withActionLoading(enable = showLoadingDialog) {
                        collectionRepository.submitUpdateSubjectProgress(args.subjectId, progressUpdate)
                    }.onSuccess {
                        updatedSubject = updatedSubject.copy(
                            interest = updatedSubject.interest.updateFrom(progressUpdate),
                        )
                        reduceData {
                            state.copy(
                                subject = updatedSubject,
                                loading = LoadingState.NotLoading,
                            )
                        }
                        postToast { getString(Res.string.collect_success) }
                    }.onFailure {
                        reduceData { state.copy(loading = LoadingState.NotLoading) }
                    }
                } else {
                    postToast { getString(Res.string.collect_success) }
                    reduceData { state.copy(loading = LoadingState.NotLoading) }
                }

                saveCache()
                personalStateStore.emitSubjectUpdated(
                    id = args.subjectId,
                    data = updatedSubject,
                    isMutation = true,
                )
                personalStateStore.emitUpdateTrackingSuccess(args.subjectId)
            }
    }

    /**
     * 更新进度
     *
     * 未收藏条目时拒绝请求并提示先收藏。
     *
     * @param update 要提交的章节或卷数进度参数。
     */
    private fun onUpdateSubjectProgress(update: CollectionSubjectProgressParam) = intent {
        if (state.data.subject.interest.type == CollectionType.UNKNOWN) {
            postToast { getString(Res.string.collect_firstly) }
            return@intent
        }

        val isBook = state.data.subject.type == SubjectType.BOOK
        withActionLoading {
            collectionRepository.submitUpdateSubjectProgress(args.subjectId, update)
                .mapCatching {
                    if (isBook) {
                        val detail = subjectRepository.fetchSubjectDetail(args.subjectId).getOrThrow()
                        ResultZip2(detail, state.subject.episodes)
                    } else {
                        onRefreshTrackingData().getOrThrow()
                    }
                }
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
            saveCache()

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
