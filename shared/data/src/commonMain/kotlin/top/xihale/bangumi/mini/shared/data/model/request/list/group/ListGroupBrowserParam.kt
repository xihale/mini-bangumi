package top.xihale.bangumi.mini.shared.data.model.request.list.group

import androidx.compose.runtime.Immutable
import top.xihale.bangumi.mini.shared.data.model.emnu.GroupFilterMode
import top.xihale.bangumi.mini.shared.data.model.emnu.GroupSortType
import kotlinx.serialization.Serializable

@Immutable
@Serializable
data class ListGroupBrowserParam(
    val mode: GroupFilterMode = GroupFilterMode.All,
    @field:GroupSortType val sort: String = GroupSortType.TOPICS,
) {
    companion object {
        val Empty = ListGroupBrowserParam()
    }
}