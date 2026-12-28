package top.xihale.bangumi.mini.features.subject.detail.page.rant

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewModelScope
import androidx.paging.cachedIn
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.postToast
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.utils.toUiError
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.reaction.ComposeReaction
import top.xihale.bangumi.mini.shared.data.model.response.bgm.reaction.toggleReaction
import top.xihale.bangumi.mini.shared.data.repository.SubjectRepository
import top.xihale.bangumi.mini.shared.data.repository.TopicRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun koinSubjectDetailRantViewModel(subjectId: Long, @CollectionType type: Int): SubjectDetailRantViewModel {
    return koinViewModel(
        key = "$subjectId-$type",
        parameters = { parametersOf(subjectId, type) }
    )
}

class SubjectDetailRantViewModel(
    subjectId: Long,
    @CollectionType collectionType: Int,
    subjectRepository: SubjectRepository,
    private val topicRepository: TopicRepository,
    private val userManager: UserManager
) : BaseViewModel<Any, Any, SubjectDetailRantEvent>() {
    private val subjectCommentController = subjectRepository.fetchSubjectCommentPager(subjectId, collectionType)

    internal val subjectComments = subjectCommentController.flow.cachedIn(viewModelScope)

    private val _pendingReactions = MutableStateFlow<Map<Long, SerializeList<ComposeReaction>>>(emptyMap())
    internal val pendingReactions: StateFlow<Map<Long, SerializeList<ComposeReaction>>> = _pendingReactions.asStateFlow()

    private val reactionJobs = mutableMapOf<Long, Job>()

    override fun createInitialState() = Unit

    override fun onEvent(event: SubjectDetailRantEvent) {
        when (event) {
            is SubjectDetailRantEvent.OnReactionClick -> onReactionClick(event.comment, event.reaction)
        }
    }

    /**
     * 执行贴贴乐观更新：立即写入 [_pendingReactions] 叠加层响应 UI（0ms，不阻塞、不触发整表 diff），
     * 同评论连点自动取消前序在途请求；成功时固化进分页 Store，失败时回滚叠加层并提示。
     *
     * @param comment 目标评论。
     * @param reaction 用户点击的目标表情。
     */
    private fun onReactionClick(comment: ComposeReply, reaction: ComposeReaction) {
        val currentReactions = _pendingReactions.value[comment.id] ?: comment.reactions
        val (nextReactions, apiValue) = currentReactions.toggleReaction(reaction, userManager.userInfo)

        _pendingReactions.update { it + (comment.id to nextReactions) }
        reactionJobs[comment.id]?.cancel()

        val job = viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    topicRepository.submitSubjectCommentReaction(comment.id, apiValue)
                }
                if (reactionJobs[comment.id] !== coroutineContext[Job]) return@launch
                result.onSuccess {
                    subjectCommentController.replaceById(comment.id, comment.copy(reactions = nextReactions))
                    _pendingReactions.update { it - comment.id }
                }.onFailure { error ->
                    _pendingReactions.update { it - comment.id }
                    intent { postToast { error.toUiError().resolve() } }
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                if (reactionJobs[comment.id] === coroutineContext[Job]) {
                    reactionJobs.remove(comment.id)
                }
            }
        }
        reactionJobs[comment.id] = job
    }
}
