package top.xihale.bangumi.mini.shared.data.cache

import androidx.lifecycle.viewModelScope
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModelWithUiState
import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 从多级缓存异步读取 ViewModel 状态快照（ProtoBuf 编码）。
 *
 * @param T 页面状态数据类型。
 * @param multiLevelCache 多级缓存实例。
 * @param cacheKey 缓存唯一键。
 * @param options 缓存策略与元信息配置。
 * @param enable 是否启用缓存读取。
 * @param transform 命中缓存后的状态转换函数。
 * @return 命中且反序列化成功时返回 [CacheResult]，否则返回 `null`。
 */
suspend inline fun <reified T : Any> BaseViewModelWithUiState<T, *, *, *>.readMultiLevelCache(
    multiLevelCache: MultiLevelCache,
    cacheKey: String,
    options: CacheOptions = CacheOptions(),
    enable: Boolean = true,
    crossinline transform: (T) -> T = { it },
): CacheResult<T>? {
    if (!enable) return null
    val result = multiLevelCache.getProto<T>(key = cacheKey, options = options) ?: return null
    return result.copy(data = transform(result.data))
}

/**
 * 将当前 ViewModel 页面状态异步写入多级缓存（ProtoBuf 编码）。
 *
 * 仅在 [enable] 为 `true`、当前页面处于 [PageStatus.Idle] 且满足 [saveCondition] 时落盘。
 *
 * @param T 页面状态数据类型。
 * @param multiLevelCache 多级缓存实例。
 * @param cacheKey 缓存唯一键。
 * @param options 缓存策略与元信息配置。
 * @param enable 是否启用缓存写入。
 * @param saveCondition 状态落盘前置条件判断函数。
 */
inline fun <reified T : Any> BaseViewModelWithUiState<T, *, *, *>.writeMultiLevelCache(
    multiLevelCache: MultiLevelCache,
    cacheKey: String,
    options: CacheOptions = CacheOptions(),
    enable: Boolean = true,
    crossinline saveCondition: (T) -> Boolean = { true },
) = intent {
    if (!enable) return@intent
    val snapshot = state
    if (snapshot.status == PageStatus.Idle && saveCondition(snapshot.data)) {
        viewModelScope.launch(Dispatchers.IO) {
            multiLevelCache.putProto(
                key = cacheKey,
                value = snapshot.data,
                options = options,
            )
        }
    }
}

/**
 * 在后台 IO 线程异步加载多级缓存并回填到 ViewModel 初始状态，避免阻塞主线程。
 *
 * 仅在 [canApply] 返回 `true` 时应用缓存快照，防止较慢的磁盘读取覆盖已到达的实时网络数据。
 *
 * @param T 页面状态数据类型。
 * @param multiLevelCache 多级缓存实例。
 * @param cacheKey 缓存唯一键。
 * @param options 缓存策略与元信息配置。
 * @param enable 是否启用缓存读取。
 * @param canApply 判断当前 [UiState] 是否允许被缓存覆盖的函数，默认仅在 [PageStatus.Loading] 时覆盖。
 * @param transform 命中缓存后的状态转换函数。
 * @param onApplied 缓存成功写入当前状态后的回调（仅在 [canApply] 为真并完成状态归约后触发）。
 */
inline fun <reified T : Any> BaseViewModelWithUiState<T, *, *, *>.loadMultiLevelCacheIntoState(
    multiLevelCache: MultiLevelCache,
    cacheKey: String,
    options: CacheOptions = CacheOptions(),
    enable: Boolean = true,
    crossinline canApply: (UiState<T>) -> Boolean = { it.status == PageStatus.Loading },
    crossinline transform: (T) -> T = { it },
    crossinline onApplied: (T) -> Unit = {},
) {
    if (!enable) return
    viewModelScope.launch {
        val cached = withContext(Dispatchers.IO) {
            readMultiLevelCache(
                multiLevelCache = multiLevelCache,
                cacheKey = cacheKey,
                options = options,
                enable = true,
                transform = transform,
            )
        } ?: return@launch

        intent {
            if (canApply(state)) {
                reduce {
                    state.copy(
                        data = cached.data,
                        status = PageStatus.Idle,
                    )
                }
                onApplied(cached.data)
            }
        }
    }
}
