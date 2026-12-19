package com.xiaoyv.bangumi.features.index.detail.business

import com.xiaoyv.bangumi.core_resource.resources.Res
import com.xiaoyv.bangumi.core_resource.resources.collect_cancel_success
import com.xiaoyv.bangumi.core_resource.resources.collect_success
import com.xiaoyv.bangumi.core_resource.resources.global_all
import com.xiaoyv.bangumi.core_resource.resources.global_anime
import com.xiaoyv.bangumi.core_resource.resources.global_blog
import com.xiaoyv.bangumi.core_resource.resources.global_book
import com.xiaoyv.bangumi.core_resource.resources.global_character
import com.xiaoyv.bangumi.core_resource.resources.global_episode
import com.xiaoyv.bangumi.core_resource.resources.global_game
import com.xiaoyv.bangumi.core_resource.resources.global_group_topic
import com.xiaoyv.bangumi.core_resource.resources.global_music
import com.xiaoyv.bangumi.core_resource.resources.global_person
import com.xiaoyv.bangumi.core_resource.resources.global_real
import com.xiaoyv.bangumi.core_resource.resources.global_subject_topic
import com.xiaoyv.bangumi.core_resource.resources.index_detail_delete_success
import com.xiaoyv.bangumi.core_resource.resources.index_detail_tab_comments
import com.xiaoyv.bangumi.core_resource.resources.index_detail_update_success
import com.xiaoyv.bangumi.core_resource.resources.index_dialog_login_required
import com.xiaoyv.bangumi.shared.core.mvi.BaseViewModel
import com.xiaoyv.bangumi.shared.core.mvi.UiSideEffect
import com.xiaoyv.bangumi.shared.core.mvi.UiState
import com.xiaoyv.bangumi.shared.core.mvi.postEffect
import com.xiaoyv.bangumi.shared.core.mvi.postToast
import com.xiaoyv.bangumi.shared.core.mvi.reduceData
import com.xiaoyv.bangumi.shared.core.mvi.reduceError
import com.xiaoyv.bangumi.shared.core.mvi.withActionLoading
import com.xiaoyv.bangumi.shared.core.types.IndexCatWebTabType
import com.xiaoyv.bangumi.shared.core.utils.errMsg
import com.xiaoyv.bangumi.shared.data.manager.app.PersonalStateStore
import com.xiaoyv.bangumi.shared.data.manager.app.UserManager
import com.xiaoyv.bangumi.shared.data.model.request.bgm.UpdateIndexParam
import com.xiaoyv.bangumi.shared.data.model.response.bgm.index.ComposeIndex
import com.xiaoyv.bangumi.shared.data.repository.IndexRepository
import com.xiaoyv.bangumi.shared.libnative.System
import com.xiaoyv.bangumi.shared.ui.component.navigation.Screen
import com.xiaoyv.bangumi.shared.ui.component.tab.ComposeTextTab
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