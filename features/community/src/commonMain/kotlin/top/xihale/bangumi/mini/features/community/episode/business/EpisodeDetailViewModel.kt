package top.xihale.bangumi.mini.features.community.episode.business

import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import org.orbitmvi.orbit.syntax.Syntax
import top.xihale.bangumi.mini.features.community.applyReactionToggle
import top.xihale.bangumi.mini.features.community.findCommentReactions
import top.xihale.bangumi.mini.features.community.restoreCommentReactions
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.KeyedMutationGuard
import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.mvi.postRequireLogin
import top.xihale.bangumi.mini.shared.core.mvi.postToast
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.mvi.reduceError
import top.xihale.bangumi.mini.shared.core.mvi.withActionLoading
import top.xihale.bangumi.mini.shared.core.types.TopicType
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.core.utils.toUiError
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.response.bgm.reaction.ComposeReaction
import top.xihale.bangumi.mini.shared.data.repository.SubjectRepository
import top.xihale.bangumi.mini.shared.data.repository.TopicRepository
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

/**
 * 剧集讨论详情页状态控制器，负责并行拉取剧集信息与评论、处理贴贴和删除回复。
 *
 * @param args 路由参数，包含目标剧集 ID。
 * @param subjectRepository 条目与剧集仓库。
 * @param topicRepository 话题与通用评论删除仓库。
 * @param userManager 当前登录用户管理器。
 */
class EpisodeDetailViewModel(
    private val args: Screen.EpisodeDetail,
    private val subjectRepository: SubjectRepository,
    private val topicRepository: TopicRepository,
    private val userManager: UserManager,
) : BaseViewModel<EpisodeDetailState, EpisodeDetailSideEffect, EpisodeDetailEvent.Action>() {

    private val reactionGuard = KeyedMutationGuard<Long>()

    override fun initBaseState(): UiState<EpisodeDetailState> = UiState(
        data = createInitialState(),
        status = PageStatus.Loading,
    )

    override fun createInitialState(): EpisodeDetailState = EpisodeDetailState(
        episodeId = args.episodeId,
        currentUsername = userManager.userInfo.username,
    )

    override fun onEvent(event: EpisodeDetailEvent.Action) {
        when (event) {
            is EpisodeDetailEvent.Action.OnRefresh -> refresh(contentLoading = event.loading)
            EpisodeDetailEvent.Action.OnAppendComment -> reloadComments()
            is EpisodeDetailEvent.Action.OnClickReaction -> onClickReaction(event.commentId, event.reaction)
            is EpisodeDetailEvent.Action.OnDeleteComment -> onDeleteComment(event.commentId)
        }
    }

    override suspend fun Syntax<UiState<EpisodeDetailState>, UiSideEffect<EpisodeDetailSideEffect>>.refreshSync() {
        val (episodeResult, commentsResult) = coroutineScope {
            val episodeDeferred = async { subjectRepository.fetchSubjectEpisode(args.episodeId) }
            val commentsDeferred = async { subjectRepository.fetchSubjectEpisodeComments(args.episodeId) }
            episodeDeferred.await() to commentsDeferred.await()
        }

        episodeResult
            .onFailure { error -> reduceError { error } }
            .onSuccess { episode ->
                val comments = commentsResult
                    .onFailure { error -> postToast { error.toUiError().resolve() } }
                    .getOrNull()
                reduceData {
                    state.copy(
                        episode = episode,
                        comments = comments?.toImmutableList() ?: state.comments,
                        currentUsername = userManager.userInfo.username,
                    )
                }
            }
    }

    private fun reloadComments() = intent {
        subjectRepository.fetchSubjectEpisodeComments(args.episodeId)
            .onFailure { error -> postToast { error.toUiError().resolve() } }
            .onSuccess { comments ->
                reduceData {
                    state.copy(
                        comments = comments.toImmutableList(),
                        currentUsername = userManager.userInfo.username,
                    )
                }
            }
    }

    private fun onClickReaction(commentId: Long, reaction: ComposeReaction) = intent {
        if (!userManager.isLogin) {
            postRequireLogin()
            return@intent
        }

        reactionGuard.runIfIdle(commentId) {
            val selfUser = userManager.userInfo
            var apiValue: String? = null
            var previousReactions: SerializeList<ComposeReaction>? = null

            reduceData {
                val prev = state.comments.findCommentReactions(commentId) ?: return@reduceData state
                val toggled = state.comments.applyReactionToggle(
                    commentId = commentId,
                    reaction = reaction,
                    selfUser = selfUser,
                ) ?: return@reduceData state
                previousReactions = prev
                apiValue = toggled.second
                state.copy(comments = toggled.first)
            }

            val rollbackReactions = previousReactions ?: return@runIfIdle

            subjectRepository.submitEpisodeCommentReaction(commentId, apiValue)
                .onFailure { error ->
                    reduceData {
                        state.copy(
                            comments = state.comments.restoreCommentReactions(
                                commentId = commentId,
                                reactions = rollbackReactions,
                            ),
                        )
                    }
                    postToast { error.toUiError().resolve() }
                }
        }
    }

    private fun onDeleteComment(commentId: Long) = intent {
        withActionLoading {
            topicRepository.deleteComment(TopicType.TYPE_EP, commentId)
        }.onSuccess {
            reloadComments()
        }
    }
}
