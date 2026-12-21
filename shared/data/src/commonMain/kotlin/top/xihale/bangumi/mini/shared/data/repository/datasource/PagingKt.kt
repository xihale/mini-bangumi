package top.xihale.bangumi.mini.shared.data.repository.datasource

import androidx.paging.PagingConfig
import top.xihale.bangumi.mini.shared.data.repository.datasource.store.DefaultMemoryPagingController
import top.xihale.bangumi.mini.shared.data.repository.datasource.store.MemoryPagingStore
import top.xihale.bangumi.mini.shared.data.repository.datasource.store.PageResult
import top.xihale.bangumi.mini.shared.data.repository.datasource.store.PagingCacheAdapter

/**
 * 创建统一的分页配置，将预取距离收紧为页大小的一半，并限制内存驻留条目上限以避免无限增长。
 *
 * @param pageSize 单页条目数量。
 */
fun createPagingConfig(pageSize: Int): PagingConfig {
    val prefetchDistance = (pageSize / 2).coerceAtLeast(1)
    return PagingConfig(
        pageSize = pageSize,
        initialLoadSize = pageSize,
        prefetchDistance = prefetchDistance,
        maxSize = maxOf(pageSize * 8, pageSize + prefetchDistance * 2),
        enablePlaceholders = false,
    )
}

fun <T : Any, Id : Any> createMemoryPageLimitPagingController(
    pagingConfig: PagingConfig,
    idSelector: (T) -> Id,
    onLoadData: suspend (Int) -> List<T>,
    onlyOnePage: Boolean = false,
    cacheAdapter: PagingCacheAdapter<T>? = null,
): MemoryPagingController<T, Id> {
    val store = MemoryPagingStore(
        idSelector = idSelector,
        cacheAdapter = cacheAdapter,
        onLoadData = { page ->
            val currentPage = page ?: 1
            val data = onLoadData(currentPage)

            PageResult(
                data = data,
                nextCursor = when {
                    onlyOnePage -> null
                    data.isEmpty() -> null
                    else -> currentPage + 1
                }
            )
        }
    )

    return DefaultMemoryPagingController(
        store = store,
        pagingConfig = pagingConfig,
    )
}

fun <T : Any, Id : Any> createMemoryOffsetLimitPagingController(
    pagingConfig: PagingConfig,
    idSelector: (T) -> Id,
    onLoadData: suspend (Int) -> List<T>,
    transformData: (List<T>) -> List<T> = { it },
    cacheAdapter: PagingCacheAdapter<T>? = null,
): MemoryPagingController<T, Id> {
    val store = MemoryPagingStore(
        idSelector = idSelector,
        cacheAdapter = cacheAdapter,
        onLoadData = { cursor ->
            val offset = cursor ?: 0
            val data = onLoadData(offset)
            PageResult(
                data = transformData(data),
                nextCursor = if (data.size < pagingConfig.pageSize) null else offset + data.size,
            )
        }
    )

    return DefaultMemoryPagingController(
        store = store,
        pagingConfig = pagingConfig,
    )
}

fun <T : Any, Id : Any> createMemoryStepUniquePagingController(
    pagingConfig: PagingConfig,
    idSelector: (T) -> Id,
    onLoadData: suspend (Int?) -> Pair<List<T>, Int?>,
): MemoryPagingController<T, Id> {
    val store = MemoryPagingStore(
        idSelector = idSelector,
        onLoadData = {
            val result = onLoadData(it)
            PageResult(
                data = result.first,
                nextCursor = result.second,
            )
        }
    )

    return DefaultMemoryPagingController(
        store = store,
        pagingConfig = pagingConfig,
    )
}
