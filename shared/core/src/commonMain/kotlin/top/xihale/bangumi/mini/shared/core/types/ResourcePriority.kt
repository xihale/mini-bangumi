package top.xihale.bangumi.mini.shared.core.types

import androidx.annotation.IntDef

/**
 * 网络与资源加载优先级定义。
 *
 * 用于在关键业务数据与次要/媒体资源并发时区分调度等级：
 * - [CRITICAL]：关键路径数据（如详情元数据、用户收藏状态），优先占用连接与带宽。
 * - [HIGH]：高优先级交互数据（如用户主动触发的筛选、操作回读）。
 * - [MEDIA]：图片与媒体资源（如封面、头像、剧照、缩略图），在关键请求期间可短时让路。
 * - [BACKGROUND]：后台预取与非关键补充数据（如推荐列表、缓存刷新）。
 */
@IntDef(
    ResourcePriority.CRITICAL,
    ResourcePriority.HIGH,
    ResourcePriority.MEDIA,
    ResourcePriority.BACKGROUND,
)
@Retention(AnnotationRetention.SOURCE)
annotation class ResourcePriority {
    companion object {
        /**
         * 关键路径请求（如条目详情元数据与收藏状态）。
         */
        const val CRITICAL = 0

        /**
         * 高优先级请求。
         */
        const val HIGH = 1

        /**
         * 媒体与图片加载请求。
         */
        const val MEDIA = 2

        /**
         * 后台预取与非关键数据请求。
         */
        const val BACKGROUND = 3
    }
}
