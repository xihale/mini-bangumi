package top.xihale.bangumi.mini.shared.data.model.request.bgm

import androidx.compose.runtime.Immutable
import top.xihale.bangumi.mini.shared.core.types.MagnetGardenSort
import top.xihale.bangumi.mini.shared.core.types.MagnetGardenTeam
import top.xihale.bangumi.mini.shared.core.types.MagnetGardenType
import kotlinx.serialization.Serializable

/**
 * 磁力资源搜索请求参数。
 *
 * @param keyword 搜索关键词
 * @param typeId 资源分类 ID
 * @param teamId 字幕组 ID
 * @param order 排序方式
 */
@Serializable
@Immutable
data class SearchMagnetBody(
    val keyword: String,
    @field:MagnetGardenType
    val typeId: Int = MagnetGardenType.TYPE_ALL,

    @field:MagnetGardenTeam
    val teamId: Int = MagnetGardenTeam.TEAM_ALL,

    /**
     * date-asc,date-desc,rel
     */
    @field:MagnetGardenSort
    val order: String = MagnetGardenSort.RELATED,
) {
    companion object {
        val Empty = SearchMagnetBody(keyword = "")
    }
}
