package top.xihale.bangumi.mini.features.preivew.main

import top.xihale.bangumi.mini.features.preivew.main.business.PreviewMainViewModel
import org.koin.core.module.dsl.viewModelOf
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.TransparentOverlaySceneStrategy
import top.xihale.bangumi.mini.shared.ui.component.navigation.navScope
import top.xihale.bangumi.mini.shared.ui.component.navigation.navigator
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.koin.dsl.module
import org.koin.dsl.navigation3.navigation

val previewMainModule = module {
    viewModelOf(::PreviewMainViewModel)

    navScope {
        navigation<Screen.PreviewMain>(
            metadata = TransparentOverlaySceneStrategy.overlay(animateVisibility = false),
        ) { key ->
            PreviewMainRoute(
                viewModel = koinViewModel { parametersOf(key) },
                onNavScreen = { navigator.navigate(it) },
                onNavUp = { navigator.goBack() }
            )
        }
    }
}
