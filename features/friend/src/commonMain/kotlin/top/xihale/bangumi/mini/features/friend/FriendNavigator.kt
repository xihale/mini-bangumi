package top.xihale.bangumi.mini.features.friend

import top.xihale.bangumi.mini.features.friend.business.FriendViewModel
import top.xihale.bangumi.mini.shared.data.model.request.list.user.ListUserParam
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val friendModule = module {
    viewModel { (param: ListUserParam) ->
        FriendViewModel(
            userRepository = get(),
            userManager = get(),
            multiLevelCache = get(),
            param = param,
        )
    }
}
