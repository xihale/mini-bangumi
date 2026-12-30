package top.xihale.bangumi.mini.features.subject.detail

import top.xihale.bangumi.mini.features.subject.detail.business.SubjectDetailViewModel
import top.xihale.bangumi.mini.features.subject.detail.page.blog.SubjectDetailBlogViewModel
import top.xihale.bangumi.mini.features.subject.detail.page.chart.SubjectDetailChartViewModel
import top.xihale.bangumi.mini.features.subject.detail.page.rant.SubjectDetailRantViewModel
import top.xihale.bangumi.mini.features.subject.detail.page.topic.SubjectDetailTopicViewModel
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.navScope
import top.xihale.bangumi.mini.shared.ui.component.navigation.navigator
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.parameter.parametersOf
import org.koin.dsl.module
import org.koin.dsl.navigation3.navigation

val subjectDetailModule = module {
    viewModelOf(::SubjectDetailViewModel)
    viewModel { (subjectId: Long) ->
        SubjectDetailChartViewModel(subjectId = subjectId, subjectRepository = get())
    }
    viewModel { (subjectId: Long) ->
        SubjectDetailTopicViewModel(
            subjectId = subjectId,
            topicRepository = get(),
            personalStateStore = get(),
        )
    }
    viewModel { (subjectId: Long) ->
        SubjectDetailBlogViewModel(
            subjectId = subjectId,
            blogRepository = get(),
            personalStateStore = get(),
        )
    }
    viewModel { (subjectId: Long, collectType: Int) ->
        SubjectDetailRantViewModel(
            subjectId = subjectId,
            collectionType = collectType,
            subjectRepository = get(),
            topicRepository = get(),
            userManager = get()
        )
    }


    navScope {
        navigation<Screen.SubjectDetail> { key ->
            SubjectDetailRoute(
                viewModel = koinViewModel { parametersOf(key) },
                onNavScreen = { navigator.navigate(it) },
                onNavUp = { navigator.goBack() }
            )
        }
    }
}
