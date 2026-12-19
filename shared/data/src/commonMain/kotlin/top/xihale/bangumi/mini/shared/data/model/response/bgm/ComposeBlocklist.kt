package top.xihale.bangumi.mini.shared.data.model.response.bgm

import androidx.compose.runtime.Immutable
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * 当前用户的屏蔽用户 ID 列表。
 *
 * @param blocklist 被屏蔽的用户 ID 列表
 */
@Immutable
@Serializable
data class ComposeBlocklist(
    @SerialName("blocklist") val blocklist: SerializeList<Long> = persistentListOf(),
) {
    companion object {
        val Empty = ComposeBlocklist()
    }
}
