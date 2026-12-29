package top.xihale.bangumi.mini.features.community

import kotlinx.collections.immutable.toImmutableList
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.reaction.ComposeReaction
import top.xihale.bangumi.mini.shared.data.model.response.bgm.reaction.toggleReaction
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser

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
 * 在评论树中查找目标 [commentId] 并乐观切换当前用户的贴贴表情。
 *
 * @param commentId 目标评论或子回复 ID。
 * @param reaction 用户点击的贴贴表情。
 * @param selfUser 当前登录用户。
 * @return 若找到目标评论则返回更新后的评论树与待提交给服务端的表情值（取消时为 `null`）；未找到时返回 `null`。
 */
internal fun SerializeList<ComposeReply>.applyReactionToggle(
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
