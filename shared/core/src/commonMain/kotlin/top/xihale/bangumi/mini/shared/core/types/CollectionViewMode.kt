package top.xihale.bangumi.mini.shared.core.types

import androidx.annotation.IntDef

/**
 * 收藏与条目列表视图展示模式。
 *
 * - [MINIMAL]: 极简列表模式（默认），降低视觉噪音。
 * - [GRID]: 封面网格模式，适合快速浏览海报墙。
 * - [DETAILED]: 详尽信息模式，展示评分、短评、标签与进度。
 */
@IntDef(
    CollectionViewMode.MINIMAL,
    CollectionViewMode.GRID,
    CollectionViewMode.DETAILED,
)
@Retention(AnnotationRetention.SOURCE)
annotation class CollectionViewMode {
    companion object {
        const val MINIMAL = 0
        const val GRID = 1
        const val DETAILED = 2
    }
}
