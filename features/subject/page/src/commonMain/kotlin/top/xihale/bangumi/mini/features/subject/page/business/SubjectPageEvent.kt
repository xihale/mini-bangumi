package top.xihale.bangumi.mini.features.subject.page.business

import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

/**
 * [SubjectPageEvent]
 *
 * @author why
 * @since 2025/1/12
 */
sealed class SubjectPageEvent {
    sealed class UI : SubjectPageEvent() {
        data class OnNavScreen(val screen: Screen) : UI()
    }

    sealed class Action : SubjectPageEvent() {
        data class OnRefresh(val loading: Boolean) : Action()
        data class OnPrepareEditCollection(val subject: ComposeSubject) : Action()
        data class OnUpdateSubjectCollection(
            val subject: ComposeSubject,
            val param: CollectionSubjectParam,
        ) : Action()
    }
}