package top.xihale.bangumi.mini.features.mono.page

import top.xihale.bangumi.mini.features.mono.page.business.MonoPageViewModel
import top.xihale.bangumi.mini.shared.data.model.request.list.mono.ListMonoParam
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val monoPageModule = module {
    viewModel { (param: ListMonoParam) ->
        MonoPageViewModel(
            monoRepository = get(),
            personalStateStore = get(),
            userManager = get(),
            param = param,
        )
    }
}
