package top.xihale.bangumi.mini.features.subject.detail.business

import top.xihale.bangumi.mini.shared.core.types.CollectionEpisodeType
import top.xihale.bangumi.mini.shared.core.types.SubjectDetailTab
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectProgressParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

/**
 * [SubjectDetailEvent]
 *
 * @author why
 * @since 2025/1/12
 */
sealed class SubjectDetailEvent {
    sealed class UI : SubjectDetailEvent() {
        data object OnNavUp : UI()
        data class OnNavScreen(val screen: Screen) : UI()
        data class OnSelectedPageType(@field:SubjectDetailTab val tab: Int) : UI()
    }

    sealed class Action : SubjectDetailEvent() {
        data class OnRefresh(val loading: Boolean) : Action()
        data object DeleteCollection : Action()

        data class OnUpdateSubjectCollection(
            val update: CollectionSubjectParam,
            val showLoadingDialog: Boolean,
            val progressUpdate: CollectionSubjectProgressParam? = null,
        ) : Action()

        data class OnUpdateSubjectProgress(
            val update: CollectionSubjectProgressParam,
        ) : Action()

        data class OnUpdateEpisodeCollection(
            val episodes: List<ComposeEpisode>,
            @field:CollectionEpisodeType val type: Int,
        ) : Action()

    }
}