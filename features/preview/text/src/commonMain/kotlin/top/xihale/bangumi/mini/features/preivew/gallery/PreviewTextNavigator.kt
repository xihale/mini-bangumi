package top.xihale.bangumi.mini.features.preivew.gallery

import top.xihale.bangumi.mini.features.preivew.gallery.business.PreviewTextViewModel
import org.koin.core.module.dsl.viewModelOf
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.navScope
import top.xihale.bangumi.mini.shared.ui.component.navigation.navigator
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.koin.dsl.module
import org.koin.dsl.navigation3.navigation


val previewTextModule = module {
    viewModelOf(::PreviewTextViewModel)

    navScope {
        navigation<Screen.PreviewText> { key ->
            PreviewTextRoute(
                viewModel = koinViewModel { parametersOf(key) },
                onNavScreen = { navigator.navigate(it) },
                onNavUp = { navigator.goBack() }
            )
        }
    }
}
