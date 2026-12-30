package top.xihale.bangumi.mini.shared.data.model.request.list.group

import androidx.compose.runtime.Immutable
import com.appmattus.crypto.Algorithm
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import top.xihale.bangumi.mini.shared.core.types.list.ListGroupType
import top.xihale.bangumi.mini.shared.data.model.ui.PageUI

/**
 * 小组列表分页请求参数。
 *
 * @param ui 列表展示 UI 配置。
 * @param type 列表类型，取值为 [ListGroupType.BROWSER] 或 [ListGroupType.USER]。
 * @param username 目标用户名，仅 [ListGroupType.USER] 有效。
 * @param browser 全站小组浏览筛选参数，仅 [ListGroupType.BROWSER] 有效。
 */
@Immutable
@Serializable
data class ListGroupParam(
    @SerialName("ui") val ui: PageUI = PageUI(),

    @field:ListGroupType
    @SerialName("type")
    val type: Int = ListGroupType.UNKNOWN,

    @SerialName("username")
    val username: String = "",

    val browser: ListGroupBrowserParam = ListGroupBrowserParam.Empty,
) {
    val uniqueKey = Algorithm.SHA_1.hash(toString().encodeToByteArray()).toHexString()

    companion object {
        val Empty = ListGroupParam()
    }
}
