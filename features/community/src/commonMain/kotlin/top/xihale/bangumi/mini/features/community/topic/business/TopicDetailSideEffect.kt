package top.xihale.bangumi.mini.features.community.topic.business

/**
 * 小组或条目话题详情页的一次性副作用定义。
 */
sealed class TopicDetailSideEffect {
    /**
     * 返回上一级页面。
     */
    data object OnNavUp : TopicDetailSideEffect()
}
