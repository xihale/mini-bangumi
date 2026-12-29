package top.xihale.bangumi.mini.shared.ui.component.dialog.comment

import androidx.compose.ui.text.input.TextFieldValue
import top.xihale.bangumi.mini.shared.core.mvi.BaseMviViewModel
import top.xihale.bangumi.mini.shared.core.mvi.SingleFlightMutationGuard
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.types.TopicType
import top.xihale.bangumi.mini.shared.core.utils.BBCode
import top.xihale.bangumi.mini.shared.core.utils.extractHtmlText
import top.xihale.bangumi.mini.shared.core.utils.insertBBCode
import top.xihale.bangumi.mini.shared.core.utils.onCompletion
import top.xihale.bangumi.mini.shared.core.utils.sanitizeImageUrl
import top.xihale.bangumi.mini.shared.core.utils.toUiError
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.repository.BlogRepository
import top.xihale.bangumi.mini.shared.data.repository.ChoreRepository
import top.xihale.bangumi.mini.shared.data.repository.IndexRepository
import top.xihale.bangumi.mini.shared.data.repository.MonoRepository
import top.xihale.bangumi.mini.shared.data.repository.TimelineRepository
import top.xihale.bangumi.mini.shared.data.repository.TopicRepository
import io.github.vinceglb.filekit.PlatformFile
import kotlin.time.Clock


class CommentViewModel(
    private val dialogAnchor: CommentDialogAnchor,
    private val choreRepository: ChoreRepository,
    private val topicRepository: TopicRepository,
    private val monoRepository: MonoRepository,
    private val blogRepository: BlogRepository,
    private val indexRepository: IndexRepository,
    private val timelineRepository: TimelineRepository,
) : BaseMviViewModel<CommentState, CommentSideEffect, CommentEvent>() {

    private val mutationGuard = SingleFlightMutationGuard()

    override fun createInitialState(): CommentState {
        return CommentState(anchor = dialogAnchor)
    }

    override fun onEvent(event: CommentEvent) {
        when (event) {
            is CommentEvent.OnTextChange -> onTextChange(event.value)
            is CommentEvent.SendComment -> onSendComment()
            is CommentEvent.OnImagePickResult -> onImagePickResult(event.file)
            is CommentEvent.OnReceiveTurnstileToken -> onReceiveTurnstileToken(event.token)
            is CommentEvent.DismissError -> onDismissError()
        }
    }

    private fun onDismissError() = intent {
        reduce { state.copy(errorMessage = null) }
    }

    private fun onReceiveTurnstileToken(token: String) = intent {
        reduce { state.copy(turnstile = token) }
    }

    private fun onTextChange(value: TextFieldValue) = intent {
        reduce {
            state.copy(
                comment = value,
                errorMessage = if (value.text != state.comment.text) null else state.errorMessage,
            )
        }
    }

    private fun onImagePickResult(file: PlatformFile) = intent {
        mutationGuard.runIfIdle {
            if (state.sending) return@runIfIdle
            reduce { state.copy(sending = true, errorMessage = null) }
            try {
                choreRepository.compressImageAndUpload(file)
                    .onFailure {
                        val errorMessage = it.toUiError().resolve()
                        reduce { state.copy(errorMessage = errorMessage) }
                    }
                    .onSuccess {
                        val imageUrl = it.thumbUrl.sanitizeImageUrl()
                        val code = BBCode(hint = imageUrl, code = "img")

                        reduce { state.copy(comment = state.comment.insertBBCode(code, suffix = "\n")) }
                    }
            } finally {
                reduce { state.copy(sending = false) }
            }
        }
    }

    /**
     * 发表评论
     */
    private fun onSendComment() = intent {
        mutationGuard.runIfIdle {
            if (state.sending) return@runIfIdle
            reduce { state.copy(sending = true, errorMessage = null) }

            val comment = state.comment.text.trim()
            val payload = state.anchor.createSubmitPayload(comment)

            try {
                val result = when (val target = state.anchor.target) {
                    is CommentTarget.Topic -> when (target.type) {
                        TopicType.TYPE_GROUP -> topicRepository.submitGroupComment(
                            topicId = target.id,
                            content = payload.content,
                            turnstile = state.turnstile,
                            replyTo = payload.replyTo,
                        )

                        TopicType.TYPE_SUBJECT -> topicRepository.submitSubjectComment(
                            topicId = target.id,
                            content = payload.content,
                            turnstile = state.turnstile,
                            replyTo = payload.replyTo,
                        )

                        TopicType.TYPE_EP -> topicRepository.submitSubjectEpisodeComment(
                            episodeId = target.id,
                            content = payload.content,
                            turnstile = state.turnstile,
                            replyTo = payload.replyTo,
                        )

                        TopicType.TYPE_PERSON -> monoRepository.submitMonoComment(
                            type = MonoType.PERSON,
                            monoId = target.id,
                            content = payload.content,
                            turnstile = state.turnstile,
                            replyTo = payload.replyTo,
                        )

                        TopicType.TYPE_CRT -> monoRepository.submitMonoComment(
                            type = MonoType.CHARACTER,
                            monoId = target.id,
                            content = payload.content,
                            turnstile = state.turnstile,
                            replyTo = payload.replyTo,
                        )

                        TopicType.TYPE_INDEX -> indexRepository.submitIndexComment(
                            indexId = target.id,
                            content = payload.content,
                            turnstile = state.turnstile,
                            replyTo = payload.replyTo,
                        )

                        TopicType.TYPE_BLOG -> blogRepository.submitBlogComment(
                            blogId = target.id,
                            content = payload.content,
                            turnstile = state.turnstile,
                            replyTo = payload.replyTo,
                        )

                        else -> Result.failure(IllegalStateException())
                    }

                    is CommentTarget.Timeline -> timelineRepository.submitTimelineReply(
                        timelineId = target.id,
                        content = payload.content,
                        turnstile = state.turnstile,
                        replyTo = payload.replyTo,
                    )
                }

                result
                    .onFailure {
                        val errorMessage = it.toUiError().resolve()
                        reduce {
                            state.copy(
                                sending = false,
                                errorMessage = errorMessage,
                                turnstile = "",
                                turnstileRefreshKey = nextTurnstileRefreshKey(state.turnstileRefreshKey),
                            )
                        }
                    }
                    .onSuccess {
                        reduce { state.copy(sending = false, comment = TextFieldValue(), errorMessage = null) }
                        postSideEffect(CommentSideEffect.OnSendCommentSuccess(it.id))
                    }
            } finally {
                if (state.sending) {
                    reduce { state.copy(sending = false) }
                }
            }
        }
    }
}

/**
 * 生成严格递增的 Turnstile 刷新键，避免同一毫秒内连续失败导致 key 不变。
 *
 * @param currentKey 当前的刷新键
 */
internal fun nextTurnstileRefreshKey(
    currentKey: Long,
    nowMillis: Long = Clock.System.now().toEpochMilliseconds(),
): Long = maxOf(nowMillis, currentKey + 1L)

private data class CommentSubmitPayload(
    val content: String,
    val replyTo: Long?,
)

private fun CommentDialogAnchor.createSubmitPayload(comment: String): CommentSubmitPayload {
    val reply = this.reply
    if (target is CommentTarget.Timeline) {
        val username = reply.user.username.trim()
        return CommentSubmitPayload(
            content = if (reply == ComposeReply.Empty || username.isEmpty()) {
                comment
            } else {
                "[user=${reply.user.username}]${reply.user.nickname}[/user] $comment"
            },
            replyTo = 0,
        )
    }

    if (reply == ComposeReply.Empty) return CommentSubmitPayload(content = comment, replyTo = null)
    if (reply.relatedID == 0L) return CommentSubmitPayload(content = comment, replyTo = reply.id)

    // ComposeReply content is normalized HTML. Submit only plain text inside the new BBCode quote.
    val quote = reply.content
        .extractHtmlText(excludeQuoteBlocks = true)
        .trim()
        .replace("[/quote]", "[/ quote]", ignoreCase = true)
        .let { content ->
            if (content.length > REPLY_QUOTE_MAX_LENGTH) {
                content.take(REPLY_QUOTE_MAX_LENGTH) + "..."
            } else {
                content
            }
        }

    return CommentSubmitPayload(
        content = "[quote]${quote}[/quote]\n$comment",
        replyTo = reply.relatedID,
    )
}

private const val REPLY_QUOTE_MAX_LENGTH = 100
