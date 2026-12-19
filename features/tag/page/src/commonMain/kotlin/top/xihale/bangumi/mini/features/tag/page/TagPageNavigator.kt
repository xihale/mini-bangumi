package top.xihale.bangumi.mini.features.tag.page

import top.xihale.bangumi.mini.features.tag.page.business.TagPageViewModel
import top.xihale.bangumi.mini.shared.data.model.request.list.tag.ListTagParam
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val tagPageModule = module {
    viewModel { (param: ListTagParam) ->
        TagPageViewModel(subjectRepository = get(), param = param)
    }
}
