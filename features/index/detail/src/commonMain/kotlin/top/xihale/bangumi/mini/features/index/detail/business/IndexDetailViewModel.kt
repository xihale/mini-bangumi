package top.xihale.bangumi.mini.features.index.detail.business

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
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.mvi.postEffect
import top.xihale.bangumi.mini.shared.core.mvi.postToast
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.mvi.reduceError
import top.xihale.bangumi.mini.shared.core.mvi.withActionLoading
import top.xihale.bangumi.mini.shared.core.types.IndexCatWebTabType
import top.xihale.bangumi.mini.shared.core.utils.errMsg
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.request.bgm.UpdateIndexParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.index.ComposeIndex
import top.xihale.bangumi.mini.shared.data.repository.IndexRepository
import top.xihale.bangumi.mini.shared.libnative.System
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import org.jetbrains.compose.resources.getString
import org.orbitmvi.orbit.syntax.Syntax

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

    override fun initBaseState(): UiState<IndexDetailState> = initBaseLoadingState()

    override fun createInitialState() = IndexDetailState()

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
        val (detailResult, commentsResult) = coroutineScope {
            val detailDeferred = async { indexRepository.fetchIndexDetail(args.id) }
            val commentsDeferred = async { indexRepository.fetchIndexComments(args.id) }
            detailDeferred.await() to commentsDeferred.await()
        }

        detailResult
            .onFailure {
                reduceError { it }
            }.onSuccess { index ->
                val replies = commentsResult.getOrNull()?.toPersistentList() ?: state.data.replies
                val commentsCount = if (commentsResult.isSuccess) replies.size else index.replies
                val tabs = createTabs(index, commentsCount)
                val currentUsername = userManager.userInfo.username
                val isOwner = currentUsername.isNotBlank() && currentUsername == index.creator.username

                reduceData(forceRefresh = true) {
                    state.copy(
                        index = index,
                        tabs = tabs,
                        replies = replies,
                        isOwner = isOwner,
                    )
                }

                if (pendingBroadcastUpdate) {
                    pendingBroadcastUpdate = false
                    personalStateStore.emitIndexUpdated(index.id, index.copy(replies = commentsCount))
                }
            }
    }

    private fun onToggleBookmarkIndex() = intent {
        if (userManager.userInfo.username.isBlank()) {
            postToast { getString(Res.string.index_dialog_login_required) }
            return@intent
        }

        val isBookmarked = state.data.index.isBookmarked
        val toast = if (isBookmarked) getString(Res.string.collect_cancel_success) else getString(Res.string.collect_success)

        withActionLoading { indexRepository.submitBookmarkOrCancelIndex(args.id, !isBookmarked) }
            .onFailure { postToast { it.errMsg } }
            .onSuccess { bookmarked ->
                val delta = if (bookmarked) 1 else -1
                val updatedIndex = state.data.index.copy(
                    collectedAt = if (bookmarked) System.currentTimeMillis() else 0,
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
            .onFailure { postToast { it.errMsg } }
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
        withActionLoading {
            indexRepository.submitUpdateIndex(
                indexId = args.id,
                param = UpdateIndexParam(
                    title = title,
                    desc = desc,
                    isPrivate = isPrivate,
                ),
            )
        }.onFailure {
            postToast { it.errMsg }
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
            postToast { getString(Res.string.index_detail_update_success) }
        }
    }

    private fun onDeleteIndex() = intent {
        withActionLoading { indexRepository.submitDeleteIndex(args.id) }
            .onFailure { postToast { it.errMsg } }
            .onSuccess {
                personalStateStore.emitIndexDeleted(args.id)
                postToast { getString(Res.string.index_detail_delete_success) }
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
                    labelText = getString(Res.string.global_anime) + " " + stats.subject.anime
                )
            )
        }
        if (stats.subject.book > 0) {
            items.add(
                ComposeTextTab(
                    IndexCatWebTabType.SUBJECT_BOOK,
                    labelText = getString(Res.string.global_book) + " " + stats.subject.book
                )
            )
        }
        if (stats.subject.music > 0) {
            items.add(
                ComposeTextTab(
                    IndexCatWebTabType.SUBJECT_MUSIC,
                    labelText = getString(Res.string.global_music) + " " + stats.subject.music
                )
            )
        }
        if (stats.subject.game > 0) {
            items.add(
                ComposeTextTab(
                    IndexCatWebTabType.SUBJECT_GAME,
                    labelText = getString(Res.string.global_game) + " " + stats.subject.game
                )
            )
        }
        if (stats.subject.real > 0) {
            items.add(
                ComposeTextTab(
                    IndexCatWebTabType.SUBJECT_REAL,
                    labelText = getString(Res.string.global_real) + " " + stats.subject.real
                )
            )
        }

        if (stats.character > 0) {
            items.add(
                ComposeTextTab(
                    IndexCatWebTabType.CHARACTER,
                    labelText = getString(Res.string.global_character) + " " + stats.character
                )
            )
        }
        if (stats.person > 0) {
            items.add(
                ComposeTextTab(
                    IndexCatWebTabType.PERSON,
                    labelText = getString(Res.string.global_person) + " " + stats.person
                )
            )
        }
        if (stats.episode > 0) {
            items.add(
                ComposeTextTab(
                    IndexCatWebTabType.EP,
                    labelText = getString(Res.string.global_episode) + " " + stats.episode
                )
            )
        }
        if (stats.blog > 0) {
            items.add(
                ComposeTextTab(
                    IndexCatWebTabType.BLOG,
                    labelText = getString(Res.string.global_blog) + " " + stats.blog
                )
            )
        }
        if (stats.groupTopic > 0) {
            items.add(
                ComposeTextTab(
                    IndexCatWebTabType.TOPIC_GROUP,
                    labelText = getString(Res.string.global_group_topic) + " " + stats.groupTopic
                )
            )
        }
        if (stats.subjectTopic > 0) {
            items.add(
                ComposeTextTab(
                    IndexCatWebTabType.TOPIC_SUBJECT,
                    labelText = getString(Res.string.global_subject_topic) + " " + stats.subjectTopic
                )
            )
        }

        if (items.isEmpty() && index.total > 0) {
            items.add(
                ComposeTextTab(
                    IndexCatWebTabType.ALL,
                    labelText = getString(Res.string.global_all) + " " + index.total
                )
            )
        }

        items.add(
            ComposeTextTab(
                IndexCatWebTabType.COMMENTS,
                labelText = getString(Res.string.index_detail_tab_comments, commentsCount)
            )
        )

        return items.toImmutableList()
    }
}