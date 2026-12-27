package top.xihale.bangumi.mini.features.community

import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.parameter.parametersOf
import org.koin.dsl.module
import org.koin.dsl.navigation3.navigation
import top.xihale.bangumi.mini.features.community.blog.BlogDetailRoute
import top.xihale.bangumi.mini.features.community.blog.business.BlogDetailViewModel
import top.xihale.bangumi.mini.features.community.episode.EpisodeDetailRoute
import top.xihale.bangumi.mini.features.community.episode.business.EpisodeDetailViewModel
import top.xihale.bangumi.mini.features.community.group.GroupDetailRoute
import top.xihale.bangumi.mini.features.community.group.business.GroupDetailViewModel
import top.xihale.bangumi.mini.features.community.topic.TopicDetailRoute
import top.xihale.bangumi.mini.features.community.topic.business.TopicDetailViewModel
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.navScope
import top.xihale.bangumi.mini.shared.ui.component.navigation.navigator

/**
 * 社区相关详情页（话题、剧集讨论、日志、小组）的 Koin 依赖与导航模块。
 *
 * 注册各页面的 ViewModel 与 Nav3 路由入口。
 */
val communityModule = module {
    viewModelOf(::EpisodeDetailViewModel)
    viewModelOf(::TopicDetailViewModel)
    viewModelOf(::BlogDetailViewModel)
    viewModelOf(::GroupDetailViewModel)

    navScope {
        navigation<Screen.EpisodeDetail> { key ->
            EpisodeDetailRoute(
                viewModel = koinViewModel { parametersOf(key) },
                onNavUp = { navigator.goBack() },
                onNavScreen = { navigator.navigate(it) },
            )
        }

        navigation<Screen.TopicDetail> { key ->
            TopicDetailRoute(
                viewModel = koinViewModel { parametersOf(key) },
                onNavUp = { navigator.goBack() },
                onNavScreen = { navigator.navigate(it) },
            )
        }

        navigation<Screen.BlogDetail> { key ->
            BlogDetailRoute(
                viewModel = koinViewModel { parametersOf(key) },
                onNavUp = { navigator.goBack() },
                onNavScreen = { navigator.navigate(it) },
            )
        }

        navigation<Screen.GroupDetail> { key ->
            GroupDetailRoute(
                viewModel = koinViewModel { parametersOf(key) },
                onNavUp = { navigator.goBack() },
                onNavScreen = { navigator.navigate(it) },
            )
        }
    }
}
