package top.xihale.bangumi.mini.shared.data.model.request.list.subject

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import top.xihale.bangumi.mini.shared.core.types.SubjectSortBrowserType
import top.xihale.bangumi.mini.shared.core.types.SubjectSortSearchType
import top.xihale.bangumi.mini.shared.core.types.SubjectTagsCategory
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList

/**
 * 条目浏览排序能力描述。
 *
 * 用于显式向 UI 暴露当前浏览条件是否路由到搜索接口，以及目标排序字段是否受原生精确支持。
 *
 * @param requestedSort 请求的浏览排序类型，取值见 [SubjectSortBrowserType]。
 * @param usesSearchApi 当前筛选条件是否会路由到 `p1/search/subjects`。
 * @param exactSortSupported 目标接口是否原生精确支持 [requestedSort]。
 * @param effectiveSearchSort 当 [usesSearchApi] 为 `true` 时实际传递给搜索接口的排序字段，取值见 [SubjectSortSearchType]。
 */
@Immutable
data class ComposeBrowseSortCapability(
    @field:SubjectSortBrowserType val requestedSort: String,
    val usesSearchApi: Boolean,
    val exactSortSupported: Boolean,
    @field:SubjectSortSearchType val effectiveSearchSort: String? = null,
)

/**
 * 条目浏览请求参数。
 *
 * 当仅使用基础筛选（`subjectType`、`cat`、`series`、`year`、`month`）时走 `GET p1/subjects`；
 * 当启用 [tags]、[metaTags]、[rankFilter] 或 [ratingFilter] 时将自动路由至 `POST p1/search/subjects`。
 *
 * @param subjectType 条目类型，取值见 [SubjectType]。
 * @param sort 浏览排序方式，取值见 [SubjectSortBrowserType]。
 * @param cat 平台/分类编号，参考 `subject_platforms.yaml`。
 * @param series 是否为系列（仅书籍有效）。
 * @param year 播出或发售起始年份（单年时为精确年份），`0` 表示不限。
 * @param yearEnd 播出或发售结束年份（含）；大于 [year] 时表示连续年份区间并自动路由至搜索接口，`0` 表示未指定区间上界。
 * @param month 播出或发售月份，`0` 表示不限（仅在单年筛选时生效）。
 * @param tags 用户标签筛选。
 * @param metaTags Wiki 元标签筛选（启用时自动路由至搜索接口）。
 * @param rankFilter 排名范围条件（例如 `>=1`, `<=100`；启用时自动路由至搜索接口）。
 * @param ratingFilter 评分范围条件（例如 `>=7.5`, `<=9.5`；启用时自动路由至搜索接口）。
 * @param includeNsfw 是否包含成人内容（传递给搜索接口 `filter.nsfw`）。
 * @param tagsCat 浏览接口的标签来源分类，取值见 [SubjectTagsCategory]。
 * @param hideSortFilter UI 是否隐藏排序筛选器。
 * @param hideDateFilter UI 是否隐藏日期筛选器。
 */
@Immutable
@Serializable
data class SubjectBrowserBody(
    @SerialName("subjectType") @field:SubjectType val subjectType: Int,
    @SerialName("sort") @field:SubjectSortBrowserType val sort: String,
    /**
     * 具体参考 https://github.com/bangumi/common 的 subject_platforms.yaml
     */
    @SerialName("cat") val cat: Int = 0,
    @SerialName("series") val series: Boolean = false,
    @SerialName("year") val year: Int = 0,
    @SerialName("yearEnd") val yearEnd: Int = 0,
    @SerialName("month") val month: Int = 0,
    @SerialName("tags") val tags: SerializeList<String> = persistentListOf(),
    @SerialName("metaTags") val metaTags: SerializeList<String> = persistentListOf(),
    @SerialName("rankFilter") val rankFilter: SerializeList<String> = persistentListOf(),
    @SerialName("ratingFilter") val ratingFilter: SerializeList<String> = persistentListOf(),
    @SerialName("includeNsfw") val includeNsfw: Boolean = true,
    @SerialName("tagsCat") @field:SubjectTagsCategory val tagsCat: String? = null,

    /**
     * UI 相关
     */
    @SerialName("hideSortFilter") val hideSortFilter: Boolean = false,
    @SerialName("hideDateFilter") val hideDateFilter: Boolean = false,
) {
    val uniqueKey = buildString {
        append(subjectType)
        append("-")
        append(sort)
        append("-")
        append(cat)
        append("-")
        append(series)
        append("-")
        append(year)
        append("-")
        append(yearEnd)
        append("-")
        append(month)
        append("-")
        append(tags.joinToString("|"))
        append("-")
        append(metaTags.joinToString("|"))
        append("-")
        append(rankFilter.joinToString("|"))
        append("-")
        append(ratingFilter.joinToString("|"))
        append("-")
        append(includeNsfw)
        append("-")
        append(tagsCat.orEmpty())
        append("-")
        append(hideSortFilter)
        append("-")
        append(hideDateFilter)
    }

    /**
     * 判断当前浏览筛选条件是否需要切换至 `POST p1/search/subjects` 执行。
     *
     * @return 当包含标签、元标签、排名或评分范围筛选时返回 `true`。
     */
    fun requiresSearchApi(): Boolean =
        (year > 0 && yearEnd > year) ||
            tags.isNotEmpty() ||
            metaTags.isNotEmpty() ||
            rankFilter.isNotEmpty() ||
            ratingFilter.isNotEmpty()

    /**
     * 构建搜索接口请求体，完整保留排名、评分、元标签、用户标签、日期与 NSFW 条件。
     *
     * @param keyword 搜索关键词，浏览模式下默认为空串。
     * @return 映射后的 [SubjectSearchBody]。
     */
    fun toSearchBody(keyword: String = ""): SubjectSearchBody = SubjectSearchBody(
        keyword = keyword,
        filter = SubjectSearchBody.SubjectSearchFilter(
            date = searchData(),
            metaTags = metaTags.takeIf { it.isNotEmpty() },
            nsfw = includeNsfw,
            rank = rankFilter.takeIf { it.isNotEmpty() },
            rating = ratingFilter.takeIf { it.isNotEmpty() },
            type = if (subjectType != SubjectType.UNKNOWN) persistentListOf(subjectType) else null,
            tags = tags.takeIf { it.isNotEmpty() },
        ),
        sort = SubjectSortBrowserType.toSearchType(sort),
    )

    /**
     * 解析当前浏览条件对应的排序能力说明，避免 UI 静默丢失 `DATE` / `TITLE` 等排序语义。
     *
     * @return 排序能力描述 [ComposeBrowseSortCapability]。
     */
    fun resolveSortCapability(): ComposeBrowseSortCapability {
        val usesSearch = requiresSearchApi()
        return if (!usesSearch) {
            ComposeBrowseSortCapability(
                requestedSort = sort,
                usesSearchApi = false,
                exactSortSupported = true,
                effectiveSearchSort = null,
            )
        } else {
            ComposeBrowseSortCapability(
                requestedSort = sort,
                usesSearchApi = true,
                exactSortSupported = SubjectSortBrowserType.supportsExactSearchSort(sort),
                effectiveSearchSort = SubjectSortBrowserType.toSearchType(sort),
            )
        }
    }

    /**
     * 将年月条件转换为搜索接口 `filter.date` 条件区间。
     *
     * @return 日期过滤区间列表；未限定年份时返回 `null`。
     */
    fun searchData(): SerializeList<String>? {
        if (year == 0) return null
        if (yearEnd > year) {
            return persistentListOf(
                ">=$year-01-01",
                "<=$yearEnd-12-31",
            )
        }
        return if (month == 0) persistentListOf(
            ">=$year-01-01",
            "<${(year + 1)}-01-01"
        )
        else persistentListOf(
            ">=$year-${month.toString().padStart(2, '0')}-01",
            "<=$year-${month.toString().padStart(2, '0')}-31"
        )
    }

    companion object Companion {
        val Empty = SubjectBrowserBody(SubjectType.UNKNOWN, SubjectSortBrowserType.TRENDS)
    }
}


