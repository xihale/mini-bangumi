package top.xihale.bangumi.mini.features.community.group.business

/**
 * 小组详情页一次性副作用事件。
 */
sealed class GroupDetailSideEffect {
    /**
     * 请求返回上一级页面。
     */
    data object OnNavUp : GroupDetailSideEffect()
}
