package top.xihale.bangumi.mini.features.community.topic.business

import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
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
import top.xihale.bangumi.mini.shared.data.model.response.bgm.reaction.toggleReaction
import top.xihale.bangumi.mini.shared.data.model.response.bgm.topic.ComposeTopicDetail
import top.xihale.bangumi.mini.shared.data.repository.TopicRepository
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

/**
 * 小组或条目话题详情页状态控制器，负责加载话题详情、切换贴贴表情与删除回复。
 *
 * @param args 路由参数，包含话题 ID 与话题类型。
 * @param topicRepository 话题数据仓库。
 * @param userManager 当前登录用户管理器。
 */
class TopicDetailViewModel(
    private val args: Screen.TopicDetail,
    private val topicRepository: TopicRepository,
    private val userManager: UserManager,
) : BaseViewModel<TopicDetailState, TopicDetailSideEffect, TopicDetailEvent.Action>() {

    private val reactionGuard = KeyedMutationGuard<Long>()

    override fun initBaseState(): UiState<TopicDetailState> = UiState(
        data = createInitialState(),
        status = PageStatus.Loading,
    )

    override fun createInitialState(): TopicDetailState = TopicDetailState(
        topicId = args.topicId,
        topicType = args.type,
        currentUsername = userManager.userInfo.username,
    )

    override fun onEvent(event: TopicDetailEvent.Action) {
        when (event) {
            is TopicDetailEvent.Action.OnRefresh -> refresh(contentLoading = event.loading)
            TopicDetailEvent.Action.OnAppendComment -> reloadTopicDetail()
            is TopicDetailEvent.Action.OnClickReaction -> onClickReaction(event.commentId, event.reaction)
            is TopicDetailEvent.Action.OnDeleteComment -> onDeleteComment(event.commentId)
        }
    }

    override suspend fun Syntax<UiState<TopicDetailState>, UiSideEffect<TopicDetailSideEffect>>.refreshSync() {
        topicRepository.fetchTopicDetail(args.topicId, args.type)
            .onFailure { error -> reduceError { error } }
            .onSuccess { detail ->
                reduceData { mapDetailToState(state, detail) }
            }
    }

    private fun reloadTopicDetail() = intent {
        topicRepository.fetchTopicDetail(args.topicId, args.type)
            .onFailure { error -> postToast { error.toUiError().resolve() } }
            .onSuccess { detail ->
                reduceData { mapDetailToState(state, detail) }
            }
    }

    private fun mapDetailToState(
        current: TopicDetailState,
        detail: ComposeTopicDetail,
    ): TopicDetailState {
        val op = detail.replies.firstOrNull()
        val replyList = if (detail.replies.size > 1) {
            detail.replies.drop(1).toImmutableList()
        } else {
            persistentListOf()
        }
        return current.copy(
            topic = detail,
            originalPost = op,
            comments = replyList,
            currentUsername = userManager.userInfo.username,
        )
    }

    private fun onClickReaction(commentId: Long, reaction: ComposeReaction) = intent {
        if (!userManager.isLogin) {
            postRequireLogin()
            return@intent
        }

        reactionGuard.runIfIdle(commentId) {
            val selfUser = userManager.userInfo
            var isOriginalPostTarget = false
            var apiValue: String? = null
            var previousReactions: SerializeList<ComposeReaction>? = null

            reduceData {
                val currentOriginalPost = state.originalPost
                if (currentOriginalPost != null && currentOriginalPost.id == commentId) {
                    isOriginalPostTarget = true
                    previousReactions = currentOriginalPost.reactions
                    val (nextReactions, nextValue) = currentOriginalPost.reactions.toggleReaction(reaction, selfUser)
                    apiValue = nextValue
                    state.copy(originalPost = currentOriginalPost.copy(reactions = nextReactions))
                } else {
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
            }

            val rollbackReactions = previousReactions ?: return@runIfIdle

            val submitResult = when (args.type) {
                TopicType.TYPE_GROUP -> topicRepository.submitGroupReaction(commentId, apiValue)
                TopicType.TYPE_SUBJECT -> topicRepository.submitSubjectReaction(commentId, apiValue)
                else -> Result.failure(IllegalArgumentException("Unsupported topic type: ${args.type}"))
            }

            submitResult.onFailure { error ->
                reduceData {
                    if (isOriginalPostTarget) {
                        val currentOriginalPost = state.originalPost
                        if (currentOriginalPost != null && currentOriginalPost.id == commentId) {
                            state.copy(originalPost = currentOriginalPost.copy(reactions = rollbackReactions))
                        } else {
                            state
                        }
                    } else {
                        state.copy(
                            comments = state.comments.restoreCommentReactions(
                                commentId = commentId,
                                reactions = rollbackReactions,
                            ),
                        )
                    }
                }
                postToast { error.toUiError().resolve() }
            }
        }
    }

    private fun onDeleteComment(commentId: Long) = intent {
        withActionLoading {
            topicRepository.deleteComment(args.type, commentId)
        }.onSuccess {
            reloadTopicDetail()
        }
    }
}
