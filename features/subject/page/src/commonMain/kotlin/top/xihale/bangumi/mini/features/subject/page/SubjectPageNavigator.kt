package top.xihale.bangumi.mini.features.subject.page

import top.xihale.bangumi.mini.features.subject.page.business.SubjectPageViewModel
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.ListSubjectParam
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val subjectPageModule = module {
    viewModel { (param: ListSubjectParam) ->
        SubjectPageViewModel(
            subjectRepository = get(),
            collectionRepository = get(),
            personalStateStore = get(),
            userManager = get(),
            userCollectionStatusStore = get(),
            param = param,
        )
    }
}
