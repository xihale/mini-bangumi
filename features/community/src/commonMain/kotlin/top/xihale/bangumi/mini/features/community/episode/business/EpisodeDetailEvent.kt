package top.xihale.bangumi.mini.features.community.episode.business

import top.xihale.bangumi.mini.shared.data.model.response.bgm.reaction.ComposeReaction
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

/**
 * 剧集讨论详情页的事件定义，区分纯 UI 导航事件与业务动作事件。
 */
sealed class EpisodeDetailEvent {

    /**
     * 仅由界面层处理的导航类事件。
     */
    sealed class UI : EpisodeDetailEvent() {
        /**
         * 返回上一级页面。
         */
        data object OnNavUp : UI()

        /**
         * 跳转到指定页面。
         *
         * @param screen 目标路由键。
         */
        data class OnNavScreen(val screen: Screen) : UI()
    }

    /**
     * 交由 ViewModel 处理的业务动作事件。
     */
    sealed class Action : EpisodeDetailEvent() {
        /**
         * 刷新剧集详情与评论列表。
         *
         * @param loading 是否显示全屏加载态。
         */
        data class OnRefresh(val loading: Boolean) : Action()

        /**
         * 回复成功后重新拉取评论列表。
         */
        data object OnAppendComment : Action()

        /**
         * 点击某条评论的贴贴表情。
         *
         * @param commentId 目标评论 ID。
         * @param reaction 目标贴贴表情。
         */
        data class OnClickReaction(
            val commentId: Long,
            val reaction: ComposeReaction,
        ) : Action()

        /**
         * 删除指定评论。
         *
         * @param commentId 目标评论 ID。
         */
        data class OnDeleteComment(val commentId: Long) : Action()
    }
}
