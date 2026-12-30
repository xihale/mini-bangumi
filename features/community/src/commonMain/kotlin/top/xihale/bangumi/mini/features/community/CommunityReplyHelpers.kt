package top.xihale.bangumi.mini.features.community

import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.toImmutableList
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.reaction.ComposeReaction
import top.xihale.bangumi.mini.shared.data.model.response.bgm.reaction.toggleReaction
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser

/**
 * 评论贴贴乐观切换结果，包含更新后的评论树、待提交给服务端的表情值以及目标评论切换前的表情快照。
 *
 * @param comments 更新后的评论树。
 * @param apiValue 待提交给服务端的表情值（取消时为 `null`）。
 * @param previousReactions 目标评论在本次切换前的贴贴表情列表快照，用于请求失败时回滚。
 */
internal data class ReactionToggleResult(
    val comments: SerializeList<ComposeReply>,
    val apiValue: String?,
    val previousReactions: SerializeList<ComposeReaction>,
)

/**
 * 递归统计评论树中的全部回复总数（包含当前层与所有子回复层级）。
 *
 * @return 评论树节点总数。
 */
internal fun List<ComposeReply>.countAllReplies(): Int {
    var count = 0
    for (reply in this) {
        count += 1 + reply.replies.countAllReplies()
    }
    return count
}

/**
 * 在评论树中查找目标 [commentId] 并乐观切换当前用户的贴贴表情，找到目标后立即短路停止遍历。
 *
 * @param commentId 目标评论或子回复 ID。
 * @param reaction 用户点击的贴贴表情。
 * @param selfUser 当前登录用户。
 * @param onVisitNode 可选节点访问回调，仅用于测试验证短路遍历边界。
 * @return 若找到目标评论则返回 [ReactionToggleResult]；未找到时返回 `null`。
 */
internal fun SerializeList<ComposeReply>.applyReactionToggle(
    commentId: Long,
    reaction: ComposeReaction,
    selfUser: ComposeUser,
    onVisitNode: ((ComposeReply) -> Unit)? = null,
): ReactionToggleResult? {
    var apiValue: String? = null
    var previousReactions: SerializeList<ComposeReaction>? = null

    val (updatedList, found) = replaceReplyById(
        commentId = commentId,
        onVisitNode = onVisitNode,
    ) { node ->
        previousReactions = node.reactions
        val (updatedReactions, nextValue) = node.reactions.toggleReaction(reaction, selfUser)
        apiValue = nextValue
        node.copy(reactions = updatedReactions)
    }

    val capturedPrevious = previousReactions
    return if (found && capturedPrevious != null) {
        ReactionToggleResult(
            comments = updatedList,
            apiValue = apiValue,
            previousReactions = capturedPrevious,
        )
    } else {
        null
    }
}

/**
 * 在评论树中查找目标 [commentId] 当前的贴贴表情列表。
 *
 * @param commentId 目标评论或子回复 ID。
 * @return 找到时返回该评论当前的贴贴表情列表，未找到时返回 `null`。
 */
internal fun SerializeList<ComposeReply>.findCommentReactions(
    commentId: Long,
): SerializeList<ComposeReaction>? {
    for (reply in this) {
        if (reply.id == commentId) return reply.reactions
        if (reply.replies.isNotEmpty()) {
            val nested = reply.replies.findCommentReactions(commentId)
            if (nested != null) return nested
        }
    }
    return null
}

/**
 * 在最新评论树中仅将目标 [commentId] 的贴贴表情恢复为指定快照，找到目标后立即短路停止遍历。
 *
 * @param commentId 需要回滚的目标评论或子回复 ID。
 * @param reactions 回滚目标贴贴表情列表。
 * @param onVisitNode 可选节点访问回调，仅用于测试验证短路遍历边界。
 * @return 仅替换目标评论贴贴表情后的评论树；若未找到目标评论或表情未变化则返回原列表引用。
 */
internal fun SerializeList<ComposeReply>.restoreCommentReactions(
    commentId: Long,
    reactions: SerializeList<ComposeReaction>,
    onVisitNode: ((ComposeReply) -> Unit)? = null,
): SerializeList<ComposeReply> {
    val (updatedList, _) = replaceReplyById(
        commentId = commentId,
        onVisitNode = onVisitNode,
    ) { node ->
        if (node.reactions == reactions) node else node.copy(reactions = reactions)
    }
    return updatedList
}

private fun SerializeList<ComposeReply>.replaceReplyById(
    commentId: Long,
    onVisitNode: ((ComposeReply) -> Unit)? = null,
    transform: (ComposeReply) -> ComposeReply,
): Pair<SerializeList<ComposeReply>, Boolean> {
    var found = false

    fun updateList(list: SerializeList<ComposeReply>): SerializeList<ComposeReply> {
        for (index in 0 until list.size) {
            val node = list[index]
            onVisitNode?.invoke(node)
            val updatedNode = if (node.id == commentId) {
                found = true
                transform(node)
            } else if (node.replies.isNotEmpty()) {
                val updatedChildren = updateList(node.replies)
                if (updatedChildren === node.replies) {
                    node
                } else {
                    node.copy(replies = updatedChildren)
                }
            } else {
                node
            }

            if (found) {
                if (updatedNode === node) {
                    return list
                }
                if (list is PersistentList<ComposeReply>) {
                    return list.replacingAt(index, updatedNode)
                }
                val mutable = ArrayList<ComposeReply>(list.size)
                mutable.addAll(list)
                mutable[index] = updatedNode
                return mutable.toImmutableList()
            }
        }
        return list
    }

    val updated = updateList(this)
    return updated to found
}
