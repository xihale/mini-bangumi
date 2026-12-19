package top.xihale.bangumi.mini.features.index.page

import top.xihale.bangumi.mini.features.index.page.dialog.IndexDialogViewModel
import top.xihale.bangumi.mini.features.index.page.page.IndexPageViewModel
import top.xihale.bangumi.mini.shared.data.model.request.bgm.IndexCreateParam
import top.xihale.bangumi.mini.shared.data.model.request.list.index.ListIndexParam
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val indexPageModule = module {
    viewModel { (param: ListIndexParam) ->
        IndexPageViewModel(get(), get(), param = param)
    }
    viewModel { (target: IndexCreateParam) ->
        IndexDialogViewModel(indexRepository = get(), userManager = get(), param = target)
    }
}
