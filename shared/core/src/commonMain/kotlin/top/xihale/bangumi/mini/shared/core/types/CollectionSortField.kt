package top.xihale.bangumi.mini.shared.core.types

import androidx.annotation.StringDef

/**
 * 客户端收藏检索引擎支持的排序字段。
 *
 * 与 [CollectionWebSortType] 兼容基础字段（[UPDATED]、[RATE]、[DATE]、[TITLE]），
 * 并扩展全站排名、全站评分、观看进度及关键词相关度排序能力。
 */
@StringDef(
    CollectionSortField.UPDATED,
    CollectionSortField.RATE,
    CollectionSortField.DATE,
    CollectionSortField.TITLE,
    CollectionSortField.RANK,
    CollectionSortField.SCORE,
    CollectionSortField.PROGRESS,
    CollectionSortField.MATCH,
)
@Retention(AnnotationRetention.SOURCE)
annotation class CollectionSortField {
    companion object {
        const val UPDATED = CollectionWebSortType.COLLECT_TIME
        const val RATE = CollectionWebSortType.RATE
        const val DATE = CollectionWebSortType.DATE
        const val TITLE = CollectionWebSortType.TITLE
        const val RANK = "rank"
        const val SCORE = "score"
        const val PROGRESS = "progress"
        const val MATCH = "match"

        /**
         * 将 Web 端排序类型转换为客户端排序字段。
         *
         * @param webSort Web 端收藏排序类型，取值见 [CollectionWebSortType]。
         * @return 对应的 [CollectionSortField] 常量。
         */
        @CollectionSortField
        fun fromWebSort(@CollectionWebSortType webSort: String): String = when (webSort) {
            CollectionWebSortType.RATE -> RATE
            CollectionWebSortType.DATE -> DATE
            CollectionWebSortType.TITLE -> TITLE
            else -> UPDATED
        }

        /**
         * 尝试将客户端排序字段映射回 Web 端收藏排序类型。
         *
         * @param field 客户端排序字段，取值见 [CollectionSortField]。
         * @return 可直接用于 Web 接口的 [CollectionWebSortType]，不支持时返回 `null`。
         */
        @CollectionWebSortType
        fun toWebSortOrNull(@CollectionSortField field: String): String? = when (field) {
            RATE -> CollectionWebSortType.RATE
            DATE -> CollectionWebSortType.DATE
            TITLE -> CollectionWebSortType.TITLE
            UPDATED -> CollectionWebSortType.COLLECT_TIME
            else -> null
        }
    }
}
