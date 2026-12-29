package top.xihale.bangumi.mini.features.index.detail.business

import androidx.lifecycle.viewModelScope
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.collect_cancel_success
import top.xihale.bangumi.mini.core_resource.resources.collect_success
import top.xihale.bangumi.mini.core_resource.resources.global_all
import top.xihale.bangumi.mini.core_resource.resources.global_anime
import top.xihale.bangumi.mini.core_resource.resources.global_blog
import top.xihale.bangumi.mini.core_resource.resources.global_book
import top.xihale.bangumi.mini.core_resource.resources.global_character
import top.xihale.bangumi.mini.core_resource.resources.global_episode
import top.xihale.bangumi.mini.core_resource.resources.global_game
import top.xihale.bangumi.mini.core_resource.resources.global_group_topic
import top.xihale.bangumi.mini.core_resource.resources.global_music
import top.xihale.bangumi.mini.core_resource.resources.global_person
import top.xihale.bangumi.mini.core_resource.resources.global_real
import top.xihale.bangumi.mini.core_resource.resources.global_subject_topic
import top.xihale.bangumi.mini.core_resource.resources.index_detail_delete_success
import top.xihale.bangumi.mini.core_resource.resources.index_detail_tab_comments
import top.xihale.bangumi.mini.core_resource.resources.index_detail_update_success
import top.xihale.bangumi.mini.core_resource.resources.index_dialog_login_required
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.core.mvi.SingleFlightMutationGuard
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.mvi.postEffect
import top.xihale.bangumi.mini.shared.core.mvi.postToast
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.mvi.reduceError
import top.xihale.bangumi.mini.shared.core.mvi.reduceStatus
import top.xihale.bangumi.mini.shared.core.mvi.withActionLoading
import top.xihale.bangumi.mini.shared.core.network.ResourcePriorityCoordinator
import top.xihale.bangumi.mini.shared.core.types.IndexCatWebTabType
import top.xihale.bangumi.mini.shared.core.utils.toUiError
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.request.bgm.UpdateIndexParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.index.ComposeIndex
import top.xihale.bangumi.mini.shared.data.repository.IndexRepository
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.orbitmvi.orbit.syntax.Syntax
import kotlin.time.Clock

/**
 * [IndexDetailViewModel]
 *
 * @author why
 * @since 2025/1/12
 */
class IndexDetailViewModel(
    private val args: Screen.IndexDetail,
    private val indexRepository: IndexRepository,
    private val userManager: UserManager,
    private val personalStateStore: PersonalStateStore,
) : BaseViewModel<IndexDetailState, IndexDetailSideEffect, IndexDetailEvent.Action>() {

    private var pendingBroadcastUpdate = false
    private var secondaryJob: Job? = null
    private var refreshGeneration: Long = 0L
    private val updateIndexGuard = SingleFlightMutationGuard()
    internal var stringResolver: suspend (StringResource, Array<out Any>) -> String = { resource, formatArgs ->
        if (formatArgs.isEmpty()) getString(resource) else getString(resource, *formatArgs)
    }

    private suspend fun resolveString(resource: StringResource, vararg formatArgs: Any): String =
        stringResolver(resource, formatArgs)

    override fun initBaseState(): UiState<IndexDetailState> = initBaseLoadingState()

    override fun createInitialState() = IndexDetailState(id = args.id)

    override fun onEvent(event: IndexDetailEvent.Action) {
        when (event) {
            is IndexDetailEvent.Action.OnRefresh -> {
                if (event.broadcastUpdate) pendingBroadcastUpdate = true
                refresh(contentLoading = event.loading)
            }

            is IndexDetailEvent.Action.OnToggleBookmarkIndex -> onToggleBookmarkIndex()
            is IndexDetailEvent.Action.OnAppendComment -> onAppendComment()
            is IndexDetailEvent.Action.OnUpdateIndex -> onUpdateIndex(
                title = event.title,
                desc = event.desc,
                isPrivate = event.isPrivate,
            )

            is IndexDetailEvent.Action.OnDeleteIndex -> onDeleteIndex()
        }
    }

    override suspend fun Syntax<UiState<IndexDetailState>, UiSideEffect<IndexDetailSideEffect>>.refreshSync() {
        val generation = ++refreshGeneration
        secondaryJob?.cancel()

        secondaryJob = viewModelScope.launch(Dispatchers.IO) {
            indexRepository.fetchIndexComments(args.id)
                .onSuccess { comments ->
                    intent {
                        if (generation != refreshGeneration) return@intent
                        val replies = comments.toPersistentList()
                        val index = state.data.index
                        val tabs = if (index.id > 0L) createTabs(index, replies.size) else state.data.tabs
                        reduceData(forceRefresh = true) {
                            state.copy(
                                replies = replies,
                                tabs = tabs,
                            )
                        }
                        if (pendingBroadcastUpdate && index.id > 0L) {
                            pendingBroadcastUpdate = false
                            personalStateStore.emitIndexUpdated(index.id, index.copy(replies = replies.size))
                        }
                    }
                }
        }

        ResourcePriorityCoordinator.withCriticalTask {
            indexRepository.fetchIndexDetail(args.id)
        }
            .onFailure {
                if (generation != refreshGeneration) return@onFailure
                if (state.data.index.id == 0L) {
                    reduceError { it }
                } else {
                    postToast { it.toUiError().resolve() }
                }
            }
            .onSuccess { index ->
                if (generation != refreshGeneration) return@onSuccess
                val replies = state.data.replies
                val commentsCount = if (replies.isNotEmpty()) replies.size else index.replies
                val tabs = createTabs(index, commentsCount)
                val currentUsername = userManager.userInfo.username
                val isOwner = currentUsername.isNotBlank() && currentUsername == index.creator.username

                reduceData(forceRefresh = true) {
                    state.copy(
                        index = index,
                        tabs = tabs,
                        isOwner = isOwner,
                    )
                }
                if (state.status == PageStatus.Loading) {
                    reduceStatus { PageStatus.Idle }
                }
                if (pendingBroadcastUpdate) {
                    pendingBroadcastUpdate = false
                    personalStateStore.emitIndexUpdated(index.id, index.copy(replies = commentsCount))
                }
            }
    }

    override fun onCleared() {
        secondaryJob?.cancel()
        super.onCleared()
    }

    private fun onToggleBookmarkIndex() = intent {
        if (userManager.userInfo.username.isBlank()) {
            postToast { resolveString(Res.string.index_dialog_login_required) }
            return@intent
        }

        val isBookmarked = state.data.index.isBookmarked
        val toast = if (isBookmarked) resolveString(Res.string.collect_cancel_success) else resolveString(Res.string.collect_success)

        withActionLoading { indexRepository.submitBookmarkOrCancelIndex(args.id, !isBookmarked) }
            .onSuccess { bookmarked ->
                val delta = if (bookmarked) 1 else -1
                val updatedIndex = state.data.index.copy(
                    collectedAt = if (bookmarked) Clock.System.now().toEpochMilliseconds() else 0,
                    collects = (state.data.index.collects + delta).coerceAtLeast(0),
                )
                reduceData {
                    state.copy(index = updatedIndex)
                }
                personalStateStore.emitIndexUpdated(updatedIndex.id, updatedIndex)

                postToast { toast }
            }
    }

    private fun onAppendComment() = intent {
        indexRepository.fetchIndexComments(args.id)
            .onFailure { postToast { it.toUiError().resolve() } }
            .onSuccess { replies ->
                val updatedIndex = state.data.index.copy(replies = replies.size)
                val updatedTabs = createTabs(updatedIndex, replies.size)
                reduceData {
                    state.copy(
                        index = updatedIndex,
                        tabs = updatedTabs,
                        replies = replies.toPersistentList(),
                    )
                }
                personalStateStore.emitIndexUpdated(updatedIndex.id, updatedIndex)
            }
    }

    private fun onUpdateIndex(
        title: String,
        desc: String,
        isPrivate: Boolean,
    ) = intent {
        updateIndexGuard.runIfIdle {
            reduceData { state.copy(updatingIndex = true) }
            try {
                withActionLoading {
                    indexRepository.submitUpdateIndex(
                        indexId = args.id,
                        param = UpdateIndexParam(
                            title = title,
                            desc = desc,
                            isPrivate = isPrivate,
                        ),
                    )
                }.onSuccess {
                    val updatedIndex = state.data.index.copy(
                        title = title,
                        desc = desc,
                        private = isPrivate,
                    )
                    reduceData {
                        state.copy(index = updatedIndex)
                    }
                    personalStateStore.emitIndexUpdated(updatedIndex.id, updatedIndex)
                    postToast { resolveString(Res.string.index_detail_update_success) }
                    postEffect { IndexDetailSideEffect.OnUpdateIndexSuccess }
                }
            } finally {
                reduceData { state.copy(updatingIndex = false) }
            }
        }
    }

    private fun onDeleteIndex() = intent {
        withActionLoading { indexRepository.submitDeleteIndex(args.id) }
            .onSuccess {
                personalStateStore.emitIndexDeleted(args.id)
                postToast { resolveString(Res.string.index_detail_delete_success) }
                postEffect { IndexDetailSideEffect.OnNavUp }
            }
    }

    private suspend fun createTabs(
        index: ComposeIndex,
        commentsCount: Int,
    ): ImmutableList<ComposeTextTab<String>> {
        val stats = index.stats
        val items = mutableListOf<ComposeTextTab<String>>()

        if (stats.subject.anime > 0) {
            items.add(
                ComposeTextTab(
                    IndexCatWebTabType.SUBJECT_ANIME,
                    labelText = resolveString(Res.string.global_anime) + " " + stats.subject.anime
                )
            )
        }
        if (stats.subject.book > 0) {
            items.add(
                ComposeTextTab(
                    IndexCatWebTabType.SUBJECT_BOOK,
                    labelText = resolveString(Res.string.global_book) + " " + stats.subject.book
                )
            )
        }
        if (stats.subject.music > 0) {
            items.add(
                ComposeTextTab(
                    IndexCatWebTabType.SUBJECT_MUSIC,
                    labelText = resolveString(Res.string.global_music) + " " + stats.subject.music
                )
            )
        }
        if (stats.subject.game > 0) {
            items.add(
                ComposeTextTab(
                    IndexCatWebTabType.SUBJECT_GAME,
                    labelText = resolveString(Res.string.global_game) + " " + stats.subject.game
                )
            )
        }
        if (stats.subject.real > 0) {
            items.add(
                ComposeTextTab(
                    IndexCatWebTabType.SUBJECT_REAL,
                    labelText = resolveString(Res.string.global_real) + " " + stats.subject.real
                )
            )
        }

        if (stats.character > 0) {
            items.add(
                ComposeTextTab(
                    IndexCatWebTabType.CHARACTER,
                    labelText = resolveString(Res.string.global_character) + " " + stats.character
                )
            )
        }
        if (stats.person > 0) {
            items.add(
                ComposeTextTab(
                    IndexCatWebTabType.PERSON,
                    labelText = resolveString(Res.string.global_person) + " " + stats.person
                )
            )
        }
        if (stats.episode > 0) {
            items.add(
                ComposeTextTab(
                    IndexCatWebTabType.EP,
                    labelText = resolveString(Res.string.global_episode) + " " + stats.episode
                )
            )
        }
        if (stats.blog > 0) {
            items.add(
                ComposeTextTab(
                    IndexCatWebTabType.BLOG,
                    labelText = resolveString(Res.string.global_blog) + " " + stats.blog
                )
            )
        }
        if (stats.groupTopic > 0) {
            items.add(
                ComposeTextTab(
                    IndexCatWebTabType.TOPIC_GROUP,
                    labelText = resolveString(Res.string.global_group_topic) + " " + stats.groupTopic
                )
            )
        }
        if (stats.subjectTopic > 0) {
            items.add(
                ComposeTextTab(
                    IndexCatWebTabType.TOPIC_SUBJECT,
                    labelText = resolveString(Res.string.global_subject_topic) + " " + stats.subjectTopic
                )
            )
        }

        if (items.isEmpty() && index.total > 0) {
            items.add(
                ComposeTextTab(
                    IndexCatWebTabType.ALL,
                    labelText = resolveString(Res.string.global_all) + " " + index.total
                )
            )
        }

        items.add(
            ComposeTextTab(
                IndexCatWebTabType.COMMENTS,
                labelText = resolveString(Res.string.index_detail_tab_comments, commentsCount)
            )
        )

        return items.toImmutableList()
    }
}