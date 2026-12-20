package top.xihale.bangumi.mini.shared.core.types

import androidx.annotation.StringDef
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_sort_bookmark
import top.xihale.bangumi.mini.core_resource.resources.global_sort_date
import top.xihale.bangumi.mini.core_resource.resources.global_sort_rank
import top.xihale.bangumi.mini.core_resource.resources.global_sort_title
import top.xihale.bangumi.mini.core_resource.resources.global_sort_trends
import top.xihale.bangumi.mini.core_resource.resources.global_unknown
import org.jetbrains.compose.resources.StringResource

/**
 * [SubjectSortBrowserType]
 *
 * - title 按照名称
 * - collects 收藏人数
 * - rank 排名由高到低
 * - trends 热门
 * - date 日期，仅在浏览条目接口有效
 *
 * @author why
 * @since 2025/1/25
 */
@StringDef(
    SubjectSortBrowserType.TITLE,
    SubjectSortBrowserType.RANK,
    SubjectSortBrowserType.COLLECTS,
    SubjectSortBrowserType.TRENDS,
    SubjectSortBrowserType.DATE,
)
@Retention(AnnotationRetention.SOURCE)
annotation class SubjectSortBrowserType {
    companion object Companion {
        const val TITLE = "title"
        const val RANK = "rank"
        const val TRENDS = "trends"
        const val COLLECTS = "collects"
        const val DATE = "date"

        fun string(@SubjectSortBrowserType type: String): StringResource {
            return when (type) {
                TITLE -> Res.string.global_sort_title
                RANK -> Res.string.global_sort_rank
                TRENDS -> Res.string.global_sort_trends
                COLLECTS -> Res.string.global_sort_bookmark
                DATE -> Res.string.global_sort_date
                else -> Res.string.global_unknown
            }
        }

        /**
         * 将浏览排序字段映射到搜索接口 `p1/search/subjects` 支持的排序字段。
         *
         * 注意：搜索接口原生仅支持 [SubjectSortSearchType.MATCH]、[SubjectSortSearchType.SCORE]、
         * [SubjectSortSearchType.COLLECTS]、[SubjectSortSearchType.RANK]；
         * 当传入 [DATE] 或 [TITLE] 时无精确等价排序，将回退至 [SubjectSortSearchType.MATCH]，
         * 传入 [TRENDS] 时将近似映射为 [SubjectSortSearchType.SCORE]。
         * 调用方可通过 [supportsExactSearchSort] 或 [toSearchTypeOrNull] 显式感知该差异。
         *
         * @param type 浏览排序类型，取值见 [SubjectSortBrowserType]。
         * @return 对应的 [SubjectSortSearchType] 值。
         */
        @SubjectSortSearchType
        fun toSearchType(@SubjectSortBrowserType type: String): String {
            return when (type) {
                TITLE -> SubjectSortSearchType.MATCH
                RANK -> SubjectSortSearchType.RANK
                TRENDS -> SubjectSortSearchType.SCORE
                COLLECTS -> SubjectSortSearchType.COLLECTS
                else -> SubjectSortSearchType.MATCH
            }
        }

        /**
         * 尝试将浏览排序字段映射为搜索接口原生等价或近似支持的排序字段。
         *
         * @param type 浏览排序类型，取值见 [SubjectSortBrowserType]。
         * @return [RANK]、[COLLECTS] 返回精确映射，[TRENDS] 返回近似映射 [SubjectSortSearchType.SCORE]；
         * [DATE] 与 [TITLE] 无等价排序，返回 `null`。
         */
        @SubjectSortSearchType
        fun toSearchTypeOrNull(@SubjectSortBrowserType type: String): String? {
            return when (type) {
                RANK -> SubjectSortSearchType.RANK
                COLLECTS -> SubjectSortSearchType.COLLECTS
                TRENDS -> SubjectSortSearchType.SCORE
                else -> null
            }
        }

        /**
         * 判断指定浏览排序字段在回退至搜索接口时是否具有精确等价支持。
         *
         * @param type 浏览排序类型，取值见 [SubjectSortBrowserType]。
         * @return 仅 [RANK] 与 [COLLECTS] 返回 `true`。
         */
        fun supportsExactSearchSort(@SubjectSortBrowserType type: String): Boolean {
            return type == RANK || type == COLLECTS
        }
    }
}
