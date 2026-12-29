package top.xihale.bangumi.mini.features.friend.business

import androidx.compose.runtime.Composable
import androidx.compose.ui.util.fastForEach
import androidx.lifecycle.viewModelScope
import androidx.paging.cachedIn
import kotlinx.atomicfu.atomic
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.mvi.reduceError
import top.xihale.bangumi.mini.shared.core.mvi.reduceStatus
import top.xihale.bangumi.mini.shared.core.types.cache.CacheDefaults
import top.xihale.bangumi.mini.shared.core.types.cache.CacheNamespace
import top.xihale.bangumi.mini.shared.core.types.cache.CacheScope
import top.xihale.bangumi.mini.shared.core.types.list.ListUserType
import top.xihale.bangumi.mini.shared.data.cache.CacheKey
import top.xihale.bangumi.mini.shared.data.cache.CacheOptions
import top.xihale.bangumi.mini.shared.data.cache.ListRefreshDebouncer
import top.xihale.bangumi.mini.shared.data.cache.MultiLevelCache
import top.xihale.bangumi.mini.shared.data.cache.PagingCacheSnapshot
import top.xihale.bangumi.mini.shared.data.cache.getProto
import top.xihale.bangumi.mini.shared.data.cache.putProto
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.request.list.user.ListUserParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUserDisplay
import top.xihale.bangumi.mini.shared.data.repository.UserRepository
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.toPersistentList
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.orbitmvi.orbit.syntax.Syntax
import kotlin.time.Clock


@Composable
fun koinFriendViewModel(param: ListUserParam): FriendViewModel {
    return koinViewModel(
        key = param.uniqueKey,
        parameters = { parametersOf(param) }
    )
}

/**
 * 好友/用户列表 ViewModel。
 *
 * 对于当前登录用户的好友列表（非分页模式），支持部分快照缓存与打开时的防抖后台静默刷新。
 *
 * @param userRepository 用户数据仓储。
 * @param userManager 用户会话管理器。
 * @param multiLevelCache 多级缓存门面。
 * @param param 用户列表查询参数。
 */
class FriendViewModel(
    private val userRepository: UserRepository,
    private val userManager: UserManager,
    private val multiLevelCache: MultiLevelCache,
    private val param: ListUserParam,
) : BaseViewModel<FriendState, FriendSideEffect, FriendEvent.Action>() {
    private val userPager = userRepository.fetchUserPager(param)
    val users = userPager.flow.cachedIn(viewModelScope)

    private val isMyFriends = param.type == ListUserType.USER_FRIEND &&
        !param.ui.pageMode &&
        userManager.isLogin &&
        param.username.isNotBlank() &&
        userManager.userInfo.username == param.username

    private val cacheKey = CacheKey.build(CacheNamespace.USER, "my_friends", param.uniqueKey)
    private val cacheOptions = CacheOptions(
        namespace = CacheNamespace.USER,
        scope = CacheScope.USER,
        tags = setOf("my_friends", "user:friend:${param.username}"),
    )
    private val refreshGeneration = atomic(0L)
    private var lastDisplayedUsers: List<ComposeUserDisplay> = emptyList()
    private var lastCachedUsers: List<ComposeUserDisplay> = emptyList()

    override fun initBaseState(): UiState<FriendState> = if (param.ui.pageMode) {
        UiState(createInitialState())
    } else {
        initBaseLoadingState()
    }

    override fun createInitialState() = FriendState(param = param)

    override suspend fun Syntax<UiState<FriendState>, UiSideEffect<FriendSideEffect>>.onCreate() {
        if (!isMyFriends) {
            runInitialRefresh()
            return
        }

        val cached = runCatching {
            withContext(Dispatchers.IO) {
                multiLevelCache.getProto<PagingCacheSnapshot<ComposeUserDisplay>>(
                    key = cacheKey,
                    options = cacheOptions,
                )
            }
        }.getOrNull()

        if (cached != null && cached.data.items.isNotEmpty()) {
            val cachedUsers = cached.data.items
            val (keys, items) = cachedUsers.grouped()
            lastCachedUsers = cachedUsers
            lastDisplayedUsers = cachedUsers
            reduceData { state.copy(keys = keys, friends = items) }
            reduceStatus { PageStatus.Idle }
            scheduleBackgroundRefresh(cached.createdAt)
        } else {
            runInitialRefresh()
        }
    }

    private suspend fun Syntax<UiState<FriendState>, UiSideEffect<FriendSideEffect>>.runInitialRefresh() {
        try {
            refreshSync()
            if (state.status == PageStatus.Loading) reduceStatus { PageStatus.Idle }
        } catch (throwable: CancellationException) {
            throw throwable
        } catch (throwable: Throwable) {
            reduceError { throwable }
        }
    }

    override fun onEvent(event: FriendEvent.Action) {
        when (event) {
            is FriendEvent.Action.OnRefresh -> refresh(event.loading)
        }
    }

    override suspend fun Syntax<UiState<FriendState>, UiSideEffect<FriendSideEffect>>.refreshSync() {
        if (!param.ui.pageMode) {
            if (isMyFriends) {
                refreshGeneration.incrementAndGet()
            }
            userRepository.fetchUserList(param)
                .onFailure { reduceError { it } }
                .onSuccess { freshUsers ->
                    val (keys, items) = freshUsers.grouped()
                    lastDisplayedUsers = freshUsers
                    reduceData(forceRefresh = true) {
                        state.copy(keys = keys, friends = items)
                    }
                    if (isMyFriends) {
                        persistFriendsCacheAsync(freshUsers)
                    }
                }
        }
    }

    private fun scheduleBackgroundRefresh(cachedCreatedAt: Long) {
        val debouncer = ListRefreshDebouncer.shared
        val acquired = debouncer.tryAcquire(
            key = cacheKey,
            cachedCreatedAt = cachedCreatedAt,
            now = Clock.System.now().toEpochMilliseconds(),
            debounceMs = CacheDefaults.DEFAULT_LIST_REFRESH_DEBOUNCE_MS,
            failureBackoffMs = CacheDefaults.DEFAULT_LIST_CACHE_FAILURE_BACKOFF_MS,
        )
        if (!acquired) return

        val expectedGeneration = refreshGeneration.value
        viewModelScope.launch {
            try {
                val result = userRepository.fetchUserList(param)
                if (refreshGeneration.value != expectedGeneration) {
                    debouncer.release(cacheKey)
                    return@launch
                }
                result.onFailure {
                    debouncer.markFailure(cacheKey, Clock.System.now().toEpochMilliseconds())
                }.onSuccess { freshUsers ->
                    val freshSnapshot = freshUsers.take(CacheDefaults.DEFAULT_FRIEND_CACHE_MAX_ITEMS)
                    val uiChanged = freshUsers != lastDisplayedUsers
                    val snapshotChanged = freshSnapshot != lastCachedUsers
                    if (uiChanged) {
                        val (keys, items) = withContext(Dispatchers.Default) {
                            freshUsers.grouped()
                        }
                        intent {
                            if (refreshGeneration.value == expectedGeneration) {
                                lastDisplayedUsers = freshUsers
                                reduceData(forceRefresh = true) {
                                    state.copy(keys = keys, friends = items)
                                }
                            }
                        }
                    }
                    if (snapshotChanged) {
                        lastCachedUsers = freshSnapshot
                        withContext(Dispatchers.IO) {
                            runCatching {
                                multiLevelCache.putProto(
                                    key = cacheKey,
                                    value = PagingCacheSnapshot(
                                        items = freshSnapshot,
                                        nextCursor = null,
                                        endReached = freshSnapshot.size == freshUsers.size,
                                    ),
                                    options = cacheOptions,
                                )
                            }
                        }
                    }
                    debouncer.markSuccess(cacheKey, Clock.System.now().toEpochMilliseconds())
                }
            } catch (throwable: CancellationException) {
                debouncer.release(cacheKey)
                throw throwable
            } catch (_: Throwable) {
                debouncer.markFailure(cacheKey, Clock.System.now().toEpochMilliseconds())
            }
        }
    }

    private fun persistFriendsCacheAsync(users: List<ComposeUserDisplay>) {
        val snapshotItems = users.take(CacheDefaults.DEFAULT_FRIEND_CACHE_MAX_ITEMS)
        lastCachedUsers = snapshotItems
        ListRefreshDebouncer.shared.markSuccess(cacheKey, Clock.System.now().toEpochMilliseconds())
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                multiLevelCache.putProto(
                    key = cacheKey,
                    value = PagingCacheSnapshot(
                        items = snapshotItems,
                        nextCursor = null,
                        endReached = snapshotItems.size == users.size,
                    ),
                    options = cacheOptions,
                )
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