package top.xihale.bangumi.mini.features.community.episode.business

/**
 * 剧集讨论详情页的一次性副作用定义。
 */
sealed class EpisodeDetailSideEffect {
    /**
     * 返回上一级页面。
     */
    data object OnNavUp : EpisodeDetailSideEffect()
}
