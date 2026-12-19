package top.xihale.bangumi.mini.features.mono.page.business

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewModelScope
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.types.list.ListMonoType
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.request.list.mono.ListMonoParam
import top.xihale.bangumi.mini.shared.data.repository.MonoRepository
import top.xihale.bangumi.mini.shared.data.repository.datasource.bindMonoDisplayPersonalState
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf


@Composable
fun koinMonoPageViewModel(param: ListMonoParam): MonoPageViewModel {
    return koinViewModel<MonoPageViewModel>(
        key = param.uniqueKey,
        parameters = { parametersOf(param) }
    )
}

/**
 * [MonoPageViewModel]
 *
 * @author why
 * @since 2025/1/12
 */
class MonoPageViewModel(
    monoRepository: MonoRepository,
    personalStateStore: PersonalStateStore,
    userManager: UserManager,
    val param: ListMonoParam,
) : BaseViewModel<MonoPageState, MonoPageSideEffect, MonoPageEvent.Action>() {

    private val monoPager = monoRepository.fetchMonoListPager(param)

    val monos = monoPager.cachedIn(viewModelScope)

    init {
        val isMyCollection = param.type == ListMonoType.USER_COLLECTION &&
            userManager.isLogin &&
            userManager.userInfo.username == param.collection.username
        monoPager.bindMonoDisplayPersonalState(
            scope = viewModelScope,
            personalStateStore = personalStateStore,
            isMyCollection = isMyCollection,
        )
    }

    override fun createInitialState() = MonoPageState(param = param)

    override fun onEvent(event: MonoPageEvent.Action) {

    }
}
