package top.xihale.bangumi.mini.shared.data.model.collection

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import top.xihale.bangumi.mini.shared.core.types.CollectionSortField
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.SortDirection
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject

/**
 * 客户端收藏快照多维检索与排序查询参数。
 *
 * 所有条件均在本地快照上即时执行，切换排序字段、方向或筛选条件无需重新发起网络请求。
 *
 * @param keyword 关键词（匹配标题、中文名、短评、个人标签、社区标签、元标签、简介信息及信息框制作人员/别名）。
 * @param subjectType 条目类型筛选，取值见 [SubjectType]；[SubjectType.UNKNOWN] 表示不限。
 * @param collectionType 收藏状态筛选，取值见 [CollectionType]；[CollectionType.UNKNOWN] 表示不限。
 * @param selectedTags 选中的标签列表（AND 逻辑；同时匹配个人标签、社区标签及元标签）。
 * @param selectedMetaTags 选中的 Wiki 元标签列表（AND 逻辑）。
 * @param minRating 个人评分下限（1..10），为空表示不限。
 * @param maxRating 个人评分上限（1..10），为空表示不限。
 * @param unratedOnly 为 `true` 时仅保留未打分（`interest.rate <= 0`）条目。
 * @param minGlobalScore 全站评分下限，为空表示不限。
 * @param maxGlobalScore 全站评分上限，为空表示不限。
 * @param hasComment 为 `true` 仅保留有短评条目，为 `false` 仅保留无短评条目，`null` 表示不限。
 * @param year 精确发行/播出年份筛选，为空表示不限。
 * @param yearStart 发行/播出起始年份（含），为空表示不限下界。
 * @param yearEnd 发行/播出结束年份（含），为空表示不限上界。
 * @param decade 年代筛选（例如 `2020` 匹配 `2020..2029`），为空表示不限。
 * @param includeNsfw 是否包含成人内容。
 * @param includePrivate 是否包含私密收藏条目（历史兼容字段，当 [isPrivate] 为 `null` 且本字段为 `false` 时等同仅公开）。
 * @param isPrivate 可见性筛选：为 `true` 仅保留私密收藏条目，为 `false` 仅保留公开收藏条目，`null` 表示不限。
 * @param sortField 排序字段，取值见 [CollectionSortField]。
 * @param sortDirection 排序方向，取值见 [SortDirection]。
 */
@Immutable
@Serializable
data class ComposeCollectionQuery(
    @SerialName("keyword") val keyword: String = "",
    @SerialName("subjectType") @field:SubjectType val subjectType: Int = SubjectType.UNKNOWN,
    @SerialName("collectionType") @field:CollectionType val collectionType: Int = CollectionType.UNKNOWN,
    @SerialName("selectedTags") val selectedTags: SerializeList<String> = persistentListOf(),
    @SerialName("selectedMetaTags") val selectedMetaTags: SerializeList<String> = persistentListOf(),
    @SerialName("minRating") val minRating: Int? = null,
    @SerialName("maxRating") val maxRating: Int? = null,
    @SerialName("unratedOnly") val unratedOnly: Boolean = false,
    @SerialName("minGlobalScore") val minGlobalScore: Double? = null,
    @SerialName("maxGlobalScore") val maxGlobalScore: Double? = null,
    @SerialName("hasComment") val hasComment: Boolean? = null,
    @SerialName("year") val year: Int? = null,
    @SerialName("yearStart") val yearStart: Int? = null,
    @SerialName("yearEnd") val yearEnd: Int? = null,
    @SerialName("decade") val decade: Int? = null,
    @SerialName("includeNsfw") val includeNsfw: Boolean = true,
    @SerialName("includePrivate") val includePrivate: Boolean = true,
    @SerialName("isPrivate") val isPrivate: Boolean? = null,
    @SerialName("sortField") @field:CollectionSortField val sortField: String = CollectionSortField.UPDATED,
    @SerialName("sortDirection") @field:SortDirection val sortDirection: Int = SortDirection.DESC,
) {
    /**
     * 判断当前是否启用了除默认排序外的任意筛选条件。
     */
    val hasActiveFilters: Boolean
        get() = keyword.isNotBlank() ||
            selectedTags.isNotEmpty() ||
            selectedMetaTags.isNotEmpty() ||
            minRating != null ||
            maxRating != null ||
            unratedOnly ||
            minGlobalScore != null ||
            maxGlobalScore != null ||
            hasComment != null ||
            year != null ||
            yearStart != null ||
            yearEnd != null ||
            decade != null ||
            !includeNsfw ||
            isPrivate != null ||
            !includePrivate

    /**
     * 统计当前生效的筛选条件维度数，便于 UI 展示筛选角标。
     */
    val activeFilterCount: Int
        get() {
            var count = 0
            if (keyword.isNotBlank()) count++
            count += selectedTags.size
            count += selectedMetaTags.size
            if (unratedOnly || minRating != null || maxRating != null) count++
            if (minGlobalScore != null || maxGlobalScore != null) count++
            if (hasComment != null) count++
            if (year != null || yearStart != null || yearEnd != null || decade != null) count++
            if (!includeNsfw) count++
            if (isPrivate != null || !includePrivate) count++
            return count
        }

    companion object {
        val Empty = ComposeCollectionQuery()
    }
}

/**
 * 收藏分面中的单个标签统计项。
 *
 * @param name 标签名称。
 * @param count 命中该标签的条目数量。
 * @param isUserTag 是否来自用户个人标签集合。
 */
@Immutable
@Serializable
data class ComposeCollectionTagFacet(
    @SerialName("name") val name: String,
    @SerialName("count") val count: Int,
    @SerialName("isUserTag") val isUserTag: Boolean = true,
)

/**
 * 收藏评分分布中的单个分值桶。
 *
 * @param rate 分值（`0` 表示未评分，`1..10` 表示对应星级分）。
 * @param count 该分值对应的条目数量。
 */
@Immutable
@Serializable
data class ComposeCollectionRatingBucket(
    @SerialName("rate") val rate: Int,
    @SerialName("count") val count: Int,
)

/**
 * 从收藏快照提取的多维分面统计结果，用于构建标签云、年份筛选与评分分布图。
 *
 * @param totalCount 统计覆盖的条目总数。
 * @param tags 标签及计数列表（优先聚合个人标签，其次补充社区标签），按数量降序排列。
 * @param metaTags Wiki 元标签及计数列表，按数量降序排列。
 * @param years 发行/播出年份列表，按年份降序排列。
 * @param ratingDistribution 评分分布列表（含 `1..10` 分桶，按分值升序排列）。
 * @param unratedCount 未评分条目数量。
 * @param withCommentCount 含短评条目数量。
 */
@Immutable
@Serializable
data class ComposeCollectionFacets(
    @SerialName("totalCount") val totalCount: Int = 0,
    @SerialName("tags") val tags: SerializeList<ComposeCollectionTagFacet> = persistentListOf(),
    @SerialName("metaTags") val metaTags: SerializeList<ComposeCollectionTagFacet> = persistentListOf(),
    @SerialName("years") val years: SerializeList<Int> = persistentListOf(),
    @SerialName("ratingDistribution") val ratingDistribution: SerializeList<ComposeCollectionRatingBucket> = persistentListOf(),
    @SerialName("unratedCount") val unratedCount: Int = 0,
    @SerialName("withCommentCount") val withCommentCount: Int = 0,
) {
    companion object {
        val Empty = ComposeCollectionFacets()
    }
}

/**
 * 与排序无关的持久化用户收藏快照模型。
 *
 * 缓存键仅由 `(username, subjectType, collectionType)` 决定，不包含排序或筛选参数，
 * 以支持本地多维检索、排序切换以及基于 `since` 的增量同步。
 *
 * @param username 所属用户名。
 * @param subjectType 快照对应的条目类型，取值见 [SubjectType]。
 * @param collectionType 快照对应的收藏状态，取值见 [CollectionType]。
 * @param items 当前快照包含的全部条目列表。
 * @param totalCount 服务端返回的收藏总数。
 * @param lastSyncedAtMs 最近一次成功同步的时间戳（Unix 毫秒）。
 * @param isPartial 当服务端总数超过本地全量拉取上限时为 `true`，此时排序列表可回退至 Web 接口。
 */
@Immutable
@Serializable
data class ComposeCollectionSnapshot(
    @SerialName("username") val username: String = "",
    @SerialName("subjectType") @field:SubjectType val subjectType: Int = SubjectType.UNKNOWN,
    @SerialName("collectionType") @field:CollectionType val collectionType: Int = CollectionType.UNKNOWN,
    @SerialName("items") val items: SerializeList<ComposeSubject> = persistentListOf(),
    @SerialName("totalCount") val totalCount: Int = 0,
    @SerialName("lastSyncedAtMs") val lastSyncedAtMs: Long = 0L,
    @SerialName("isPartial") val isPartial: Boolean = false,
) {
    companion object {
        val Empty = ComposeCollectionSnapshot()
    }
}
