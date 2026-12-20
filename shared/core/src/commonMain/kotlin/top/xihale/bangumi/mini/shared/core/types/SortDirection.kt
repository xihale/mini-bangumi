package top.xihale.bangumi.mini.shared.core.types

import androidx.annotation.IntDef

/**
 * 通用排序方向。
 *
 * - [DESC]: 降序（高到低 / 新到旧）。
 * - [ASC]: 升序（低到高 / 旧到新）。
 */
@IntDef(
    SortDirection.DESC,
    SortDirection.ASC,
)
@Retention(AnnotationRetention.SOURCE)
annotation class SortDirection {
    companion object {
        const val DESC = 0
        const val ASC = 1
    }
}
