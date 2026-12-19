package top.xihale.bangumi.mini.shared.data.model.request.list.tag

import androidx.compose.runtime.Immutable
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.list.ListTagType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable


@Immutable
@Serializable
data class ListTagParam(

    @field:ListTagType
    @SerialName("type")
    val type: Int = ListTagType.UNKNOWN,

    /**
     * [ListTagType.BROWSER] 浏览类似全部标签时使用
     */
    @SerialName("subjectType")
    val subjectType: Int = SubjectType.ANIME,

    /**
     * [ListTagType.SEARCH] 搜索标签
     */
    @SerialName("search")
    val search: TagSearchBody = TagSearchBody.Empty,
) {
    /**
     * 用于区分不同标签列表参数的稳定唯一键，直接拼接字段以避免每次实例化都计算 SHA-1。
     */
    val uniqueKey: String
        get() = "$type:$subjectType:${search.subjectType}:${search.keyword}"

    companion object {
        val Empty = ListTagParam()
    }
}