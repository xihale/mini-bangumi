package top.xihale.bangumi.mini.features.community.topic.business

import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import org.orbitmvi.orbit.syntax.Syntax
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.mvi.postToast
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.mvi.reduceError
import top.xihale.bangumi.mini.shared.core.mvi.withActionLoading
import top.xihale.bangumi.mini.shared.core.types.TopicType
import top.xihale.bangumi.mini.shared.core.utils.toUiError
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.reaction.ComposeReaction
import top.xihale.bangumi.mini.shared.data.model.response.bgm.reaction.toggleReaction
import top.xihale.bangumi.mini.shared.data.model.response.bgm.topic.ComposeTopicDetail
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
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
        val selfUser = userManager.userInfo
        val previousOriginalPost = state.data.originalPost
        val previousComments = state.data.comments

        val apiValue: String?
        if (previousOriginalPost != null && previousOriginalPost.id == commentId) {
            val (nextReactions, nextValue) = previousOriginalPost.reactions.toggleReaction(reaction, selfUser)
            apiValue = nextValue
            reduceData {
                state.copy(originalPost = previousOriginalPost.copy(reactions = nextReactions))
            }
        } else {
            val result = previousComments.applyReactionToggle(
                commentId = commentId,
                reaction = reaction,
                selfUser = selfUser,
            ) ?: return@intent
            apiValue = result.second
            reduceData { state.copy(comments = result.first) }
        }

        val submitResult = when (args.type) {
            TopicType.TYPE_GROUP -> topicRepository.submitGroupReaction(commentId, apiValue)
            TopicType.TYPE_SUBJECT -> topicRepository.submitSubjectReaction(commentId, apiValue)
            else -> Result.failure(IllegalArgumentException("Unsupported topic type: ${args.type}"))
        }

        submitResult.onFailure { error ->
            reduceData {
                state.copy(
                    originalPost = previousOriginalPost,
                    comments = previousComments,
                )
            }
            postToast { error.toUiError().resolve() }
        }
    }

    private fun onDeleteComment(commentId: Long) = intent {
        withActionLoading {
            topicRepository.deleteComment(args.type, commentId)
        }.onFailure { error ->
            postToast { error.toUiError().resolve() }
        }.onSuccess {
            reloadTopicDetail()
        }
    }

    private fun SerializeList<ComposeReply>.applyReactionToggle(
        commentId: Long,
        reaction: ComposeReaction,
        selfUser: ComposeUser,
    ): Pair<SerializeList<ComposeReply>, String?>? {
        var found = false
        var apiValue: String? = null

        fun updateNode(node: ComposeReply): ComposeReply {
            if (node.id == commentId) {
                found = true
                val (updatedReactions, nextValue) = node.reactions.toggleReaction(reaction, selfUser)
                apiValue = nextValue
                return node.copy(reactions = updatedReactions)
            }
            if (node.replies.isEmpty()) return node
            val updatedChildren = node.replies.map(::updateNode).toImmutableList()
            return if (updatedChildren == node.replies) node else node.copy(replies = updatedChildren)
        }

        val updatedList = map(::updateNode).toImmutableList()
        return if (found) updatedList to apiValue else null
    }
}
