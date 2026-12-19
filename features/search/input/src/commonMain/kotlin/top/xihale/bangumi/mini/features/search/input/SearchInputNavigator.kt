package top.xihale.bangumi.mini.features.search.input

import top.xihale.bangumi.mini.features.search.input.business.SearchInputViewModel
import org.koin.core.module.dsl.viewModelOf
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.StackAction
import top.xihale.bangumi.mini.shared.ui.component.navigation.navScope
import top.xihale.bangumi.mini.shared.ui.component.navigation.navigator
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.koin.dsl.module
import org.koin.dsl.navigation3.navigation

val searchInputModule = module {
    viewModelOf(::SearchInputViewModel)

    navScope {
        navigation<Screen.SearchInput> { key ->
            SearchInputRoute(
                viewModel = koinViewModel { parametersOf(key) },
                onNavScreen = {
                    navigator.navigate(
                        it,
                        stackAction = StackAction.PopUpTo(Screen.Main)
                    )
                },
                onNavUp = { navigator.goBack() }
            )
        }
    }
}
