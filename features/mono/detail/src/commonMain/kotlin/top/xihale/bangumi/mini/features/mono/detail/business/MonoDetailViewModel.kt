package top.xihale.bangumi.mini.features.mono.detail.business

import androidx.lifecycle.viewModelScope
import androidx.paging.cachedIn
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.collect_cancel_success
import top.xihale.bangumi.mini.core_resource.resources.collect_success
import top.xihale.bangumi.mini.core_resource.resources.mono_detail_tietie_not_available
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.mvi.postToast
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.mvi.reduceError
import top.xihale.bangumi.mini.shared.core.mvi.withActionLoading
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.types.PublishPostType
import top.xihale.bangumi.mini.shared.core.types.cache.CacheNamespace
import top.xihale.bangumi.mini.shared.core.types.cache.CacheScope
import top.xihale.bangumi.mini.shared.core.utils.awaitAll
import top.xihale.bangumi.mini.shared.core.utils.mutableStateFlowOf
import top.xihale.bangumi.mini.shared.data.cache.CacheKey
import top.xihale.bangumi.mini.shared.data.cache.CacheOptions
import top.xihale.bangumi.mini.shared.data.cache.MultiLevelCache
import top.xihale.bangumi.mini.shared.data.cache.loadMultiLevelCacheIntoState
import top.xihale.bangumi.mini.shared.data.cache.writeMultiLevelCache
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMono
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.reaction.ComposeReaction
import top.xihale.bangumi.mini.shared.data.repository.CollectionRepository
import top.xihale.bangumi.mini.shared.data.repository.ImageRepository
import top.xihale.bangumi.mini.shared.data.repository.MonoRepository
import top.xihale.bangumi.mini.shared.data.usecase.MonoRepoUseCase
import top.xihale.bangumi.mini.shared.libnative.System
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.orbitmvi.orbit.syntax.Syntax

/**
 * [MonoDetailViewModel]
 *
 * @author why
 * @since 2025/1/12
 */
class MonoDetailViewModel(
    private val args: Screen.MonoDetail,
    private val monoRepoUseCase: MonoRepoUseCase,
    private val multiLevelCache: MultiLevelCache,
    private val imageRepository: ImageRepository,
    private val monoRepository: MonoRepository,
    private val collectionRepository: CollectionRepository,
    private val personalStateStore: PersonalStateStore,
    private val userManager: UserManager,
) : BaseViewModel<MonoDetailState, MonoDetailSideEffect, MonoDetailEvent.Action>() {

    private val cacheKey = CacheKey.build(CacheNamespace.MONO, args.type, args.id)
    private val cacheOptions = CacheOptions(
        namespace = CacheNamespace.MONO,
        scope = CacheScope.USER,
        tags = setOf("mono:${args.type}:${args.id}"),
    )

    /**
     * 来自 anime-pictures.net 的图片数据
     */
    private val animePicTag = mutableStateFlowOf<String?>(null)
    internal val animePicImages = animePicTag
        .filterNotNull()
        .flatMapLatest { tags ->
            imageRepository.fetchAnimePictures(searchTags = tags).flow
        }
        .cachedIn(viewModelScope)

    init {
        loadMultiLevelCacheIntoState(
            multiLevelCache = multiLevelCache,
            cacheKey = cacheKey,
            options = cacheOptions,
            canApply = { it.data.mono == ComposeMono.Empty },
        )

        viewModelScope.launch {
            personalStateStore.onMonoUpdated
                .filter { it.id == args.id }
                .collect { event ->
                    intent {
                        reduceData { state.copy(mono = event.data) }
                        saveCache()
                    }
                }
        }

        viewModelScope.launch {
            personalStateStore.publishSuccess
                .filter {
                    it.type == PublishPostType.COMMENT_CHARACTER && args.type == MonoType.CHARACTER && it.publishAttachId.toLongOrNull() == args.id
                            || it.type == PublishPostType.COMMENT_PERSON && args.type == MonoType.PERSON && it.publishAttachId.toLongOrNull() == args.id
                }
                .collect {
                    onRefreshComments()
                }
        }
    }

    override fun initBaseState() = UiState(
        data = createInitialState(),
        status = PageStatus.Loading,
    )

    override fun createInitialState() = MonoDetailState(
        id = args.id,
        type = args.type,
    )

    private fun saveCache() = writeMultiLevelCache(
        multiLevelCache = multiLevelCache,
        cacheKey = cacheKey,
        options = cacheOptions,
        saveCondition = { it.mono != ComposeMono.Empty },
    )


    override fun onEvent(event: MonoDetailEvent.Action) {
        when (event) {
            is MonoDetailEvent.Action.OnRefresh -> refresh(event.loading)
            is MonoDetailEvent.Action.OnToggleBookmarkMono -> onToggleBookmarkMono()
            is MonoDetailEvent.Action.OnReactionClick -> onReactionClick(event.comment, event.reaction)
        }
    }

    override suspend fun Syntax<UiState<MonoDetailState>, UiSideEffect<MonoDetailSideEffect>>.refreshSync() {
        if (args.type == MonoType.CHARACTER) {
            awaitAll(
                block1 = { monoRepoUseCase.fetchMonoDetail(args.id, args.type) },
                block2 = { monoRepository.fetchCharacterCasts(args.id) },
                block3 = { monoRepository.fetchMonoComments(args.id, MonoType.CHARACTER) },
            ).onFailure {
                reduceError { it }
            }.onSuccess {
                reduceData {
                    state.copy(
                        mono = it.data1,
                        casts = it.data2.toPersistentList(),
                        comments = it.data3.toPersistentList()
                    )
                }
            }
        } else {
            awaitAll(
                block1 = { monoRepoUseCase.fetchMonoDetail(args.id, args.type) },
                block2 = { monoRepository.fetchPersonCast(args.id, limit = 5) },
                block3 = { monoRepository.fetchMonoComments(args.id, MonoType.PERSON) },
                block4 = { monoRepository.fetchPersonWorks(args.id, limit = 5) },
            ).onFailure {
                reduceError { it }
            }.onSuccess {
                reduceData {
                    state.copy(
                        mono = it.data1,
                        casts = it.data2.toPersistentList(),
                        comments = it.data3.toPersistentList(),
                        works = it.data4.toPersistentList()
                    )
                }
            }
        }

        personalStateStore.emitMonoUpdated(args.id, state.data.mono)

        fetchSearchImageTags(state.data.mono)

        // 获取作品 TAB 下的职位过滤选项的菜单
        if (args.type == MonoType.PERSON) fetchPersonWorkPosition()
    }

    private fun onToggleBookmarkMono() = intent {
        val isBookmarked = state.data.mono.collectedAt > 0
        val toast = if (isBookmarked) getString(Res.string.collect_cancel_success) else getString(Res.string.collect_success)

        withActionLoading { collectionRepository.submitBookmarkOrCancelMono(args.id, args.type, !isBookmarked) }
            .onSuccess {
                postToast { toast }

                // 更新
                personalStateStore.emitMonoUpdated(args.id, state.data.mono.copy(collectedAt = if (it) System.currentTimeMillis() else 0))
                personalStateStore.emitMonoBookmarkChanged(args.id, it)
            }
    }

    private fun fetchPersonWorkPosition() = intent {
        monoRepository.fetchPersonWorkPosition(args.id)
            .onSuccess {
                reduceData { state.copy(positions = it.toPersistentList()) }
            }
    }

    /**
     * 获取搜索TAG
     */
    private fun fetchSearchImageTags(data: ComposeMono) = intent {
        imageRepository.fetchAnimePictureTag(data)
            .onSuccess { tags ->
                animePicTag.update { tags.joinToString("||") }
            }
    }

    private fun onRefreshComments() = intent {
        if (args.type == MonoType.CHARACTER) {
            monoRepository.fetchMonoComments(args.id, MonoType.CHARACTER)
        } else {
            monoRepository.fetchMonoComments(args.id, MonoType.PERSON)
        }.onSuccess {
            reduceData { state.copy(comments = it.toPersistentList()) }
        }
    }


    private fun onReactionClick(comment: ComposeReply, reaction: ComposeReaction) = intent {
        val isLiked = reaction.users.any { it.username == userManager.userInfo.username }
        val self = userManager.userInfo.username

        postToast { getString(Res.string.mono_detail_tietie_not_available) }
    }
}
