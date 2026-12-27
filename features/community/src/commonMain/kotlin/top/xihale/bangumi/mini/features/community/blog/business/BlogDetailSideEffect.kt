package top.xihale.bangumi.mini.features.community.blog.business

/**
 * 日志详情页一次性副作用事件。
 */
sealed class BlogDetailSideEffect {
    /**
     * 请求返回上一级页面。
     */
    data object OnNavUp : BlogDetailSideEffect()
}
