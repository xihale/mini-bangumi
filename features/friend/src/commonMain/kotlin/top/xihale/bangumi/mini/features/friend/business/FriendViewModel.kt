package top.xihale.bangumi.mini.features.friend.business

import androidx.compose.runtime.Composable
import androidx.compose.ui.util.fastForEach
import androidx.lifecycle.viewModelScope
import androidx.paging.cachedIn
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.mvi.reduceError
import top.xihale.bangumi.mini.shared.data.model.request.list.user.ListUserParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUserDisplay
import top.xihale.bangumi.mini.shared.data.repository.UserRepository
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.toPersistentList
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.orbitmvi.orbit.syntax.Syntax


@Composable
fun koinFriendViewModel(param: ListUserParam): FriendViewModel {
    return koinViewModel(
        key = param.uniqueKey,
        parameters = { parametersOf(param) }
    )
}

/**
 * [FriendViewModel]
 *
 * @author why
 * @since 2025/1/12
 */
class FriendViewModel(
    private val userRepository: UserRepository,
    private val param: ListUserParam,
) : BaseViewModel<FriendState, FriendSideEffect, FriendEvent.Action>() {
    private val userPager = userRepository.fetchUserPager(param)
    val users = userPager.flow.cachedIn(viewModelScope)

    override fun initBaseState(): UiState<FriendState> = if (param.ui.pageMode) {
        UiState(createInitialState())
    } else {
        initBaseLoadingState()
    }

    override fun createInitialState() = FriendState(param = param)

    override fun onEvent(event: FriendEvent.Action) {
        when (event) {
            is FriendEvent.Action.OnRefresh -> refresh(event.loading)
        }
    }

    override suspend fun Syntax<UiState<FriendState>, UiSideEffect<FriendSideEffect>>.refreshSync() {
        if (!param.ui.pageMode) userRepository.fetchUserList(param)
            .onFailure { reduceError { it } }
            .onSuccess {
                val (keys, items) = it.grouped()

                reduceData(forceRefresh = true) {
                    state.copy(keys = keys, friends = items)
                }
            }
    }

    private fun List<ComposeUserDisplay>.grouped(): Pair<PersistentList<String>, PersistentList<FriendItem>> {
        val groups = groupBy { friend ->
            val first = friend.pinyin.firstOrNull()?.uppercaseChar()
            if (first != null && first in 'A'..'Z') {
                first.toString()
            } else {
                "*"
            }
        }

        val keys = groups.keys
            .sortedWith(compareBy { if (it == "*") "ZZZ" else it }) // 确保 * 排到最后

        val items = buildList {
            keys.fastForEach { char ->
                val friends = groups[char].orEmpty()
                    .sortedBy { friend -> friend.pinyin }
                    .map { friend -> FriendItem.Friend(friend) }
                add(FriendItem.Header(title = char))
                addAll(friends)
            }
        }

        return keys.toPersistentList() to items.toPersistentList()
    }
}