package top.xihale.bangumi.mini.features.timeline.page

import top.xihale.bangumi.mini.features.timeline.page.business.TimelinePageViewModel
import top.xihale.bangumi.mini.shared.data.model.request.list.timeline.ListTimelineParam
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val timelinePageModule = module {
    viewModel { (param: ListTimelineParam) ->
        TimelinePageViewModel(param, get(), get(), get())
    }
}
