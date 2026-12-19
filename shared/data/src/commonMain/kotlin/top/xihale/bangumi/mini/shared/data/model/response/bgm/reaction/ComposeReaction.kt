package top.xihale.bangumi.mini.shared.data.model.response.bgm.reaction

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import top.xihale.bangumi.mini.shared.core.utils.defaultJson
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.manager.shared.currentUser
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.timeline.ComposeTimeline
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toPersistentList
import kotlinx.collections.immutable.toPersistentMap
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement


@Immutable
@Serializable
data class ComposeReaction(
    @SerialName("value") val value: String = "",
    @SerialName("users") val users: SerializeList<ComposeUser> = persistentListOf(),


    @SerialName("type") val type: Int = 0,
    @SerialName("main_id") val mainId: Long = 0,
    @SerialName("total") val total: Int = 0,
    @SerialName("emoji") val emoji: String = "",
) {
    val count get() = if (total != 0) total else users.size

    /**
     * 自己是否点过
     */
    val selected: Boolean
        @Composable
        get() {
            val self = currentUser()
            return remember(users, self) {
                users.any { it.username == self.username }
            }
        }

    companion object {
        /**
         * 解析贴贴表情数据
         */
        fun fromJson(json: String): PersistentMap<String, SerializeList<ComposeReaction>> {
            val element = defaultJson.parseToJsonElement(json)
            if (element !is JsonObject) return persistentMapOf()
            val result = mutableMapOf<String, SerializeList<ComposeReaction>>()
            for ((key, value) in element) {
                val reactions: List<ComposeReaction> = when (value) {
                    is JsonArray -> value.map { defaultJson.decodeFromJsonElement<ComposeReaction>(it) }
                    is JsonObject -> value.values.map { defaultJson.decodeFromJsonElement<ComposeReaction>(it) }
                    else -> emptyList()
                }
                result[key] = reactions.toPersistentList()
            }
            return result.toPersistentMap()
        }
    }
}


/**
 * 计算当前用户点击某条贴贴后的目标列表与接口参数（用于乐观更新与状态回滚）。
 *
 * 规则与 Bangumi 服务端一致：同一用户在同一条评论下最多保留一个贴贴；
 * - 若当前已点中同一表情，则取消点赞（返回 `null`）；
 * - 若未点中或点中了其他表情，则移除原记录并将当前用户添加到目标表情。
 *
 * @param reaction 用户点击的目标表情。
 * @param selfUser 当前登录用户。
 * @return  pair.first 为更新后的贴贴列表，pair.second 为需要提交给服务端的表情 value（`null` 表示取消）。
 */
fun Iterable<ComposeReaction>.toggleReaction(
    reaction: ComposeReaction,
    selfUser: ComposeUser,
): Pair<SerializeList<ComposeReaction>, String?> {
    val selfUsername = selfUser.username
    val isCurrentlySelected = any { it.value == reaction.value && it.users.any { user -> user.username == selfUsername } }
    val stripped = map { item ->
        val filteredUsers = item.users.filter { user -> user.username != selfUsername }
        if (filteredUsers.size == item.users.size) {
            item
        } else {
            item.copy(users = filteredUsers.toImmutableList())
        }
    }.toMutableList()

    val apiValue = if (isCurrentlySelected) null else reaction.value
    if (!isCurrentlySelected) {
        val targetIndex = stripped.indexOfFirst { it.value == reaction.value }
        if (targetIndex < 0) {
            stripped.add(reaction.copy(users = persistentListOf(selfUser)))
        } else {
            val target = stripped[targetIndex]
            stripped[targetIndex] = target.copy(users = (target.users + selfUser).toImmutableList())
        }
    }

    val nextList = stripped
        .filter { it.users.isNotEmpty() }
        .toImmutableList()
    return nextList to apiValue
}

fun ComposeReply.refreshReaction(
    userManager: UserManager,
    commentId: Long,
    reaction: ComposeReaction,
): ComposeReply {
    val self = userManager.userInfo.username
    val isLiked = reaction.users.any { it.username == userManager.userInfo.username }

    val updatedReplies = if (replies.isEmpty()) {
        replies
    } else {
        replies.refreshReaction(userManager, commentId, reaction)
    }

    return if (id == commentId) {
        // 先从全部的贴贴移除自己
        val reactionsList = reactions
            .map { it.copy(users = it.users.filter { user -> user.username != self }.toImmutableList()) }
            .toMutableList()

        // 评论没有该贴贴直接添加一个
        val newReactions = if (reactionsList.find { it.value == reaction.value } == null) {
            reactionsList.add(reaction.copy(users = persistentListOf(userManager.userInfo)))
            reactionsList
        } else {
            // 添加
            if (!isLiked) {
                reactionsList.map {
                    if (it.value == reaction.value) {
                        val users = it.users.toMutableList()
                        users.add(userManager.userInfo)
                        it.copy(users = users.toImmutableList())
                    } else {
                        it
                    }
                }
            } else {
                reactionsList
            }
        }

        copy(
            replies = updatedReplies,
            reactions = newReactions.filter { it.users.isNotEmpty() }.toImmutableList()
        )
    } else {
        copy(replies = updatedReplies)
    }
}

fun List<ComposeReply>.refreshReaction(
    userManager: UserManager,
    commentId: Long,
    reaction: ComposeReaction,
): ImmutableList<ComposeReply> {
    return map { it.refreshReaction(userManager, commentId, reaction) }.toImmutableList()
}

/**
 * 根据当前用户切换时间线的贴贴，并保证一个用户仅保留一个贴贴。
 *
 * @param userManager 当前用户信息提供者。
 * @param reaction 被点击的贴贴。
 * @return 更新贴贴后的时间线。
 */
fun ComposeTimeline.refreshReaction(
    userManager: UserManager,
    reaction: ComposeReaction,
): ComposeTimeline {
    val self = userManager.userInfo.username
    val isLiked = reaction.users.any { it.username == self }
    val reactionsList = reactions
        .map { it.copy(users = it.users.filter { user -> user.username != self }.toImmutableList()) }
        .toMutableList()

    val newReactions = if (reactionsList.none { it.value == reaction.value }) {
        reactionsList.add(reaction.copy(users = persistentListOf(userManager.userInfo)))
        reactionsList
    } else if (!isLiked) {
        reactionsList.map {
            if (it.value == reaction.value) {
                it.copy(users = (it.users + userManager.userInfo).toImmutableList())
            } else {
                it
            }
        }
    } else {
        reactionsList
    }

    return copy(reactions = newReactions.filter { it.users.isNotEmpty() }.toImmutableList())
}
