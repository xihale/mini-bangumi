package top.xihale.bangumi.mini.features.message.chat

import top.xihale.bangumi.mini.features.message.chat.business.MessageChatViewModel
import org.koin.core.module.dsl.viewModelOf
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.navScope
import top.xihale.bangumi.mini.shared.ui.component.navigation.navigator
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.koin.dsl.module
import org.koin.dsl.navigation3.navigation


val messageChatModule = module {
    viewModelOf(::MessageChatViewModel)

    navScope {
        navigation<Screen.MessageChat> { key ->
            MessageChatRoute(
                viewModel = koinViewModel { parametersOf(key) },
                onNavScreen = { navigator.navigate(it) },
                onNavUp = { navigator.goBack() }
            )
        }
    }
}
