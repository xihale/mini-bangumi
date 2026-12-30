package top.xihale.bangumi.mini.features.main.tab.tracking.business

import top.xihale.bangumi.mini.shared.core.types.settings.SettingTrackingSortMode
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectProgressParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

/**
 * [TrackingEvent]
 *
 * @author why
 * @since 2025/1/12
 */
sealed class TrackingEvent {
    sealed class UI : TrackingEvent() {
        data object OnNavUp : UI()
        data class OnNavScreen(val screen: Screen) : UI()
    }

    sealed class Action : TrackingEvent() {
        data class OnRefresh(val loading: Boolean) : Action()
        data class OnUpdateSubjectCollection(
            val subject: ComposeSubject,
            val param: CollectionSubjectParam,
            val fromDialog: Boolean = false,
        ) : Action()

        data class OnUpdateSubjectProgress(val subject: ComposeSubject, val param: CollectionSubjectProgressParam) : Action()
        data class OnUpdateEpisode(val subject: ComposeSubject, val eps: List<ComposeEpisode>, val type: Int) : Action()
        /**
         * 乐观推进剧集进度并开启延迟提交与撤销窗口。
         *
         * @param subject 目标条目。
         * @param episodes 需要标记为已看的剧集列表（按顺序排列）。
         * @param targetLabel 目标话数展示文案。
         */
        data class OnScheduleEpisodeProgress(
            val subject: ComposeSubject,
            val episodes: List<ComposeEpisode>,
            val targetLabel: String,
        ) : Action()

        /**
         * 乐观推进书籍章节或卷数进度并开启延迟提交与撤销窗口。
         *
         * @param subject 目标条目。
         * @param param 要提交的进度参数。
         * @param targetLabel 目标章节或卷数展示文案。
         * @param isVolume 是否为卷数进度。
         */
        data class OnScheduleSubjectProgress(
            val subject: ComposeSubject,
            val param: CollectionSubjectProgressParam,
            val targetLabel: String,
            val isVolume: Boolean = false,
        ) : Action()

        /**
         * 撤销指定 ID 的待提交进度变更。
         *
         * @param undoId 待撤销提示的唯一标识。
         */
        data class OnUndoPendingProgress(val undoId: Long) : Action()
        data class OnLoadSubjectTags(val subjectId: Long) : Action()
        /**
         * 按需懒加载指定条目的当前用户个人标签。
         *
         * @param subjectId 目标条目 ID。
         */
        data class OnLoadMySubjectTags(val subjectId: Long) : Action()

        /**
         * 更新内联标题筛选关键词。
         *
         * @param query 新的筛选文本。
         */
        data class OnFilterQueryChange(val query: String) : Action()

        /**
         * 切换“今日放送”快捷筛选状态。
         */
        data object OnToggleFilterAiringToday : Action()

        /**
         * 切换“有未看已播”快捷筛选状态。
         */
        data object OnToggleFilterHasUnwatchedAired : Action()

        /**
         * 清空全部内联筛选条件。
         */
        data object OnClearFilters : Action()

        /**
         * 切换追番进度排序模式并持久化。
         *
         * @param sortMode 目标排序模式，取值见 [SettingTrackingSortMode]。
         */
        data class OnSelectSortMode(@field:SettingTrackingSortMode val sortMode: Int) : Action()

        /**
         * 翻转追番进度排序方向并持久化。
         */
        data object OnToggleSortDirection : Action()

        /**
         * 切换指定条目的置顶状态。
         *
         * @param subjectId 目标条目 ID。
         */
        data class OnTogglePinSubject(val subjectId: Long) : Action()

        /**
         * 关闭并持久化隐藏追番进度 `+` 按钮长按滑动提示。
         */
        data object OnDismissTrackingSlideHint : Action()

        /**
         * 请求打开预选为“看过/读过”的收藏完成确认弹窗。
         *
         * @param subject 目标条目数据。
         */
        data class OnRequestMarkSubjectDone(val subject: ComposeSubject) : Action()
    }
}