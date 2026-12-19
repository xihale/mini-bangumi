package top.xihale.bangumi.mini

import top.xihale.bangumi.mini.shared.data.di.dataModules
import top.xihale.bangumi.mini.shared.data.manager.shared.SharedViewModel
import top.xihale.bangumi.mini.shared.ui.component.dialog.comment.CommentDialogAnchor
import top.xihale.bangumi.mini.shared.ui.component.dialog.comment.CommentViewModel
import top.xihale.bangumi.mini.shared.ui.component.dialog.subject.SearchSubjectDialogViewModel
import org.koin.core.KoinApplication
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

fun KoinApplication.initializeKoin() = modules(
    commonModule,
    navigationModule,
    *dataModules,
)

val commonModule = module {
    viewModelOf(::SharedViewModel)
    viewModelOf(::SearchSubjectDialogViewModel)
    viewModel { (anchor: CommentDialogAnchor) ->
        CommentViewModel(
            dialogAnchor = anchor,
            choreRepository = get(),
            topicRepository = get(),
            monoRepository = get(),
            blogRepository = get(),
            indexRepository = get(),
            timelineRepository = get(),
        )
    }
}
