package top.xihale.bangumi.mini.features.user.collection

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import top.xihale.bangumi.mini.shared.core.types.CollectionSortField
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.CollectionViewMode
import top.xihale.bangumi.mini.shared.core.types.CollectionWebSortType
import top.xihale.bangumi.mini.shared.core.types.SortDirection
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.utils.UiError
import top.xihale.bangumi.mini.shared.core.types.list.ListSubjectType
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.model.collection.ComposeCollectionFacets
import top.xihale.bangumi.mini.shared.data.model.collection.ComposeCollectionQuery
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.ListSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectCollectionBody
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.ui.view.zen.ComposeZenSubjectDisplayOptions

/**
 * 收藏视图可持久化展示与排序偏好。
 *
 * 通过 [top.xihale.bangumi.mini.shared.data.cache.MultiLevelCache] 独立落盘，
 * 在“我的 -> 收藏”与他人收藏页之间共享一致的浏览偏好。
 *
 * @param viewMode 视图模式，取值见 [CollectionViewMode]。
 * @param sortField 排序字段，取值见 [CollectionSortField]。
 * @param sortDirection 排序方向，取值见 [SortDirection]。
 * @param showRank 是否显示排名信息。
 * @param showComment 是否在详细视图显示吐槽预览。
 * @param showTags 是否在详细视图显示标签胶囊。
 */
@Immutable
@Serializable
data class ComposeCollectionDisplayPreferences(
    @SerialName("viewMode") @field:CollectionViewMode val viewMode: Int = CollectionViewMode.MINIMAL,
    @SerialName("sortField") @field:CollectionSortField val sortField: String = CollectionSortField.UPDATED,
    @SerialName("sortDirection") @field:SortDirection val sortDirection: Int = SortDirection.DESC,
    @SerialName("showRank") val showRank: Boolean = true,
    @SerialName("showComment") val showComment: Boolean = true,
    @SerialName("showTags") val showTags: Boolean = false,
)

/**
 * Zen 风格收藏列表页完整不可变状态模型，由个人收藏页与他人收藏页共同复用。
 *
 * @param subjectType 当前选中的条目类型，取值见 [SubjectType]（[SubjectType.UNKNOWN] 表示全部）。
 * @param collectionType 当前选中的收藏状态，取值见 [CollectionType]（[CollectionType.UNKNOWN] 表示全部）。
 * @param rawSnapshotItems 当前快照原始条目列表（排序与筛选无关）。
 * @param facets 从 [rawSnapshotItems] 提取的分面统计数据（标签计数、年份列表、评分分布等）。
 * @param filteredItems 经 [top.xihale.bangumi.mini.shared.data.model.collection.CollectionFilterEngine] 即时计算后的展示列表。
 * @param query 当前本地检索与排序查询条件。
 * @param viewMode 当前视图模式，取值见 [CollectionViewMode]。
 * @param showRank 是否显示内联排名。
 * @param showComment 是否在详细视图显示吐槽预览。
 * @param showTags 是否在详细视图显示标签。
 * @param totalCount 服务端返回的收藏总数。
 * @param lastSyncedAtMs 最近一次同步时间戳（Unix 毫秒）。
 * @param isPartial 当服务端总数超过本地全量拉取上限时为 `true`，用于优雅回退到分页接口。
 * @param isLoading 是否正在执行首次快照加载。
 * @param isRefreshing 是否正在执行下拉刷新（强刷快照）。
 * @param uiError 首次加载失败且无本地缓存时的强类型错误信息。
 * @param loadedKey 当前已加载快照对应的复合键（`username:subjectType:collectionType`）。
 */
@Immutable
data class ComposeZenCollectionState(
    @field:SubjectType val subjectType: Int = SubjectType.ANIME,
    @field:CollectionType val collectionType: Int = CollectionType.DONE,
    val rawSnapshotItems: SerializeList<ComposeSubject> = persistentListOf(),
    val facets: ComposeCollectionFacets = ComposeCollectionFacets.Empty,
    val filteredItems: SerializeList<ComposeSubject> = persistentListOf(),
    val query: ComposeCollectionQuery = ComposeCollectionQuery.Empty,
    @field:CollectionViewMode val viewMode: Int = CollectionViewMode.MINIMAL,
    val showRank: Boolean = true,
    val showComment: Boolean = true,
    val showTags: Boolean = false,
    val totalCount: Int = 0,
    val lastSyncedAtMs: Long = 0L,
    val isPartial: Boolean = false,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val uiError: UiError? = null,
    val loadedKey: String = "",
) {
    /**
     * 派生供 [top.xihale.bangumi.mini.shared.ui.view.zen.ZenSubjectMinimalItem] 等组件使用的元数据展示开关。
     */
    val displayOptions: ComposeZenSubjectDisplayOptions
        get() = ComposeZenSubjectDisplayOptions.CollectionDefault.copy(
            showRank = showRank,
            showComment = showComment,
            showTags = showTags,
            showStatusBadge = collectionType == CollectionType.UNKNOWN,
        )

    /**
     * 提取需要持久化的展示与排序偏好对象。
     */
    fun toPreferences(): ComposeCollectionDisplayPreferences = ComposeCollectionDisplayPreferences(
        viewMode = viewMode,
        sortField = query.sortField,
        sortDirection = query.sortDirection,
        showRank = showRank,
        showComment = showComment,
        showTags = showTags,
    )

    /**
     * 当收藏总数超过本地全量阈值时，构造回退至 Web 分页接口的 [ListSubjectParam]。
     *
     * @param username 目标用户名。
     */
    fun toFallbackListParam(username: String): ListSubjectParam = ListSubjectParam(
        type = ListSubjectType.USER_COLLECTION,
        collection = SubjectCollectionBody(
            username = username,
            subjectType = subjectType,
            collectionType = collectionType,
            collectionSort = CollectionSortField.toWebSortOrNull(query.sortField)
                ?: CollectionWebSortType.COLLECT_TIME,
        ),
    )

    companion object {
        /**
         * 生成快照维度对应的唯一加载键。
         *
         * @param username 目标用户名。
         * @param subjectType 条目类型，取值见 [SubjectType]。
         * @param collectionType 收藏状态，取值见 [CollectionType]。
         */
        fun snapshotKey(
            username: String,
            @SubjectType subjectType: Int,
            @CollectionType collectionType: Int,
        ): String = "$username:$subjectType:$collectionType"
    }
}

/**
 * Zen 收藏视图共享的用户交互动作集合。
 */
sealed class ZenCollectionAction {
    /**
     * 确保目标用户的当前维度快照已加载（若缓存键已匹配且无错则跳过）。
     *
     * @param username 目标用户名。
     */
    data class EnsureLoaded(val username: String) : ZenCollectionAction()

    /**
     * 手动刷新收藏快照。
     *
     * @param username 目标用户名。
     * @param forceRefresh 为 `true` 时忽略本地增量状态执行全量刷新。
     */
    data class OnRefresh(val username: String, val forceRefresh: Boolean = true) : ZenCollectionAction()

    /**
     * 切换条目类型并触发对应快照加载。
     *
     * @param subjectType 目标条目类型，取值见 [SubjectType]。
     */
    data class OnChangeSubjectType(@field:SubjectType val subjectType: Int) : ZenCollectionAction()

    /**
     * 切换收藏状态并触发对应快照加载。
     *
     * @param collectionType 目标收藏状态，取值见 [CollectionType]。
     */
    data class OnChangeCollectionType(@field:CollectionType val collectionType: Int) : ZenCollectionAction()

    /**
     * 更新列表内搜索关键词（即时本地过滤）。
     *
     * @param keyword 新关键词。
     */
    data class OnChangeKeyword(val keyword: String) : ZenCollectionAction()

    /**
     * 更新排序字段（即时本地重排并持久化偏好）。
     *
     * @param sortField 目标排序字段，取值见 [CollectionSortField]。
     */
    data class OnChangeSortField(@field:CollectionSortField val sortField: String) : ZenCollectionAction()

    /**
     * 翻转当前排序方向（即时本地重排并持久化偏好）。
     */
    data object OnToggleSortDirection : ZenCollectionAction()

    /**
     * 显式设置排序方向（即时本地重排并持久化偏好）。
     *
     * @param sortDirection 目标方向，取值见 [SortDirection]。
     */
    data class OnChangeSortDirection(@field:SortDirection val sortDirection: Int) : ZenCollectionAction()

    /**
     * 切换标签筛选选中状态（即时本地过滤）。
     *
     * @param tag 标签名。
     */
    data class OnToggleTag(val tag: String) : ZenCollectionAction()

    /**
     * 设置个人评分下限筛选（传入 `null` 或 `<= 0` 表示清除评分筛选）。
     *
     * @param minRating 最低评分值。
     */
    data class OnChangeMinRating(val minRating: Int?) : ZenCollectionAction()

    /**
     * 设置个人评分闭区间筛选（两端均为 `null` 表示不限）。
     *
     * @param minRating 最低个人评分（1..10），为空表示无下限。
     * @param maxRating 最高个人评分（1..10），为空表示无上限。
     */
    data class OnChangeRatingRange(
        val minRating: Int?,
        val maxRating: Int?,
    ) : ZenCollectionAction()

    /**
     * 设置全站评分闭区间筛选（两端均为 `null` 表示不限）。
     *
     * @param minScore 最低全站评分（0..10），为空表示无下限。
     * @param maxScore 最高全站评分（0..10），为空表示无上限。
     */
    data class OnChangeGlobalScoreRange(
        val minScore: Double?,
        val maxScore: Double?,
    ) : ZenCollectionAction()

    /**
     * 切换“仅看未评分”开关。
     */
    data object OnToggleUnratedOnly : ZenCollectionAction()

    /**
     * 切换“仅看有吐槽”开关。
     */
    data object OnToggleHasComment : ZenCollectionAction()

    /**
     * 设置年份筛选（传入 `null` 表示全部年份）。
     *
     * @param year 年份值。
     */
    data class OnChangeYear(val year: Int?) : ZenCollectionAction()

    /**
     * 设置年份闭区间筛选（两端均为 `null` 表示全部年份）。
     *
     * @param startYear 起始年份（含），为空表示不限下界。
     * @param endYear 结束年份（含），为空表示不限上界。
     */
    data class OnChangeYearRange(
        val startYear: Int?,
        val endYear: Int?,
    ) : ZenCollectionAction()

    /**
     * 切换列表视图模式并持久化偏好。
     *
     * @param viewMode 目标视图模式，取值见 [CollectionViewMode]。
     */
    data class OnChangeViewMode(@field:CollectionViewMode val viewMode: Int) : ZenCollectionAction()

    /**
     * 切换“显示排名”开关并持久化偏好。
     *
     * @param show 是否显示。
     */
    data class OnChangeShowRank(val show: Boolean) : ZenCollectionAction()

    /**
     * 切换“显示吐槽”开关并持久化偏好。
     *
     * @param show 是否显示。
     */
    data class OnChangeShowComment(val show: Boolean) : ZenCollectionAction()

    /**
     * 切换“显示标签”开关并持久化偏好。
     *
     * @param show 是否显示。
     */
    data class OnChangeShowTags(val show: Boolean) : ZenCollectionAction()

    /**
     * 移除工具栏上的单个活跃筛选胶囊。
     *
     * @param key 胶囊唯一键。
     */
    data class OnRemoveActiveFilter(val key: String) : ZenCollectionAction()

    /**
     * 一键清除全部活跃筛选条件（保留排序与视图偏好）。
     */
    data object OnClearAllFilters : ZenCollectionAction()

    /**
     * 一次性提交筛选面板内的草稿条件与展示偏好，仅在点击“应用”后执行过滤与持久化。
     *
     * @param query 草稿查询条件（保留当前 `subjectType`、`collectionType`、`keyword` 与排序）。
     * @param viewMode 目标视图模式，取值见 [CollectionViewMode]。
     * @param showRank 是否显示排名。
     * @param showComment 是否显示吐槽。
     * @param showTags 是否显示标签。
     */
    data class OnApplySheetFilters(
        val query: ComposeCollectionQuery,
        @field:CollectionViewMode val viewMode: Int,
        val showRank: Boolean,
        val showComment: Boolean,
        val showTags: Boolean,
    ) : ZenCollectionAction()

    /**
     * 重置筛选面板内的条件与排序至默认值（保留当前快照状态与类型）。
     */
    data object OnResetSheetFilters : ZenCollectionAction()

    /**
     * 在本人收藏卡片上触发行内 `+1` 进度推进，先乐观更新本地列表再经防抖提交至服务端。
     *
     * @param subject 目标条目数据。
     * @param moveToDoing 若条目原处于想看/搁置/抛弃且用户已确认，提交进度前先将其移至在看/在读。
     */
    data class OnIncrementProgress(
        val subject: ComposeSubject,
        val moveToDoing: Boolean = false,
    ) : ZenCollectionAction()
}
