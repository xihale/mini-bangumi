@file:OptIn(ExperimentalSerializationApi::class)

package top.xihale.bangumi.mini.shared.data.model.request.list.subject

import androidx.compose.runtime.Immutable
import top.xihale.bangumi.mini.shared.core.types.SubjectSortSearchType
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

/**
 * 搜索条目的请求。
 *
 * @param keyword 搜索关键词
 * @param filter 条目筛选条件
 * @param sort 排序方式
 */
@Immutable
@Serializable
data class SubjectSearchBody(
    @SerialName("keyword") val keyword: String,
    @SerialName("filter") val filter: SubjectSearchFilter = SubjectSearchFilter.Empty,
    @SerialName("sort") @field:SubjectSortSearchType val sort: String = SubjectSortSearchType.MATCH,
) {

    /**
     * 条目搜索筛选条件。
     *
     * @param date 播出或发售日期条件
     * @param metaTags Wiki 标签条件
     * @param nsfw 是否包含成人内容
     * @param rank 排名条件
     * @param rating 评分条件
     * @param type 条目类型
     * @param tags 用户标签条件
     */
    @Immutable
    @Serializable
    data class SubjectSearchFilter(
        @SerialName("date") @JsonNames("air_date") val date: SerializeList<String>? = null,
        @SerialName("metaTags") @JsonNames("meta_tags") val metaTags: SerializeList<String>? = null,
        @SerialName("nsfw") val nsfw: Boolean = true,
        @SerialName("rank") val rank: SerializeList<String>? = null,
        @SerialName("rating") val rating: SerializeList<String>? = null,
        @SerialName("type") val type: SerializeList<Int>? = null,
        @SerialName("tags") val tags: SerializeList<String>? = null,
    ) {
        /**
         * 判断当前搜索筛选对象是否包含任意有效过滤条件。
         */
        val hasActiveFilters: Boolean
            get() = !date.isNullOrEmpty() ||
                !metaTags.isNullOrEmpty() ||
                !nsfw ||
                !rank.isNullOrEmpty() ||
                !rating.isNullOrEmpty() ||
                !type.isNullOrEmpty() ||
                !tags.isNullOrEmpty()

        /**
         * 统计当前启用的筛选维度数量，用于 UI 展示筛选计数角标。
         */
        val activeFilterCount: Int
            get() {
                var count = 0
                if (!date.isNullOrEmpty()) count++
                count += metaTags?.size ?: 0
                if (!nsfw) count++
                if (!rank.isNullOrEmpty()) count++
                if (!rating.isNullOrEmpty()) count++
                if (!type.isNullOrEmpty()) count++
                count += tags?.size ?: 0
                return count
            }

        companion object Companion {
            val Empty = SubjectSearchFilter()
        }
    }

    companion object Companion {
        val Empty = SubjectSearchBody(keyword = "")
    }
}