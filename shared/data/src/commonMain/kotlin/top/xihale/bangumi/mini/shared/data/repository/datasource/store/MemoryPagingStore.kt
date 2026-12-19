package top.xihale.bangumi.mini.shared.data.repository.datasource.store

import androidx.paging.PagingSource
import top.xihale.bangumi.mini.shared.core.network.ResourcePriorityCoordinator
import top.xihale.bangumi.mini.shared.data.cache.ListRefreshDebouncer
import top.xihale.bangumi.mini.shared.data.cache.PagingCacheSnapshot
import top.xihale.bangumi.mini.shared.libnative.System
import kotlinx.atomicfu.atomic
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.math.max
import kotlin.math.min

/**
 * 管理分页快照、游标和本地 tombstone 的内存数据层。
 *
 * @param T 列表项类型。
 * @param Id 列表项的稳定唯一标识类型。
 * @param idSelector 从列表项获取稳定 ID 的函数。
 * @param onLoadData 按游标加载网络页的函数；返回 `null` next cursor 表示没有下一页。
 */
internal class MemoryPagingStore<T : Any, Id : Any>(
    private val idSelector: (T) -> Id,
    private val onLoadData: suspend (PageCursor) -> PageResult<T>,
    private val cacheAdapter: PagingCacheAdapter<T>? = null,
    private val debouncer: ListRefreshDebouncer = ListRefreshDebouncer.shared,
    private val nowMillis: () -> Long = { System.currentTimeMillis() },
) {
    private val mutex = Mutex()
    private val items = mutableListOf<T>()
    private val deletedIds = mutableSetOf<Id>()
    private val sourcesLock = SynchronizedObject()
    private val activeSources = linkedMapOf<Int, MemoryPagingSource<T, Id>>()
    private val internallyInvalidatedSourceIds = mutableSetOf<Int>()
    private val nextSourceId = atomic(0)
    private val pendingRefresh = atomic(false)
    private var bypassCacheOnNextLoad = false
    private var loadedMorePagesFromNetwork = false
    private var storeGeneration = 0L

    private var nextCursor: PageCursor = null
    private var endReached = false
    private var initialized = false

    /**
     * 创建与当前 Store 快照关联的 PagingSource。
     *
     * Source 的外部失效会标记下次加载为网络 refresh；Store 内部变更引发的失效则只重读内存快照。
     *
     * @return 供 [androidx.paging.Pager] 使用的 PagingSource。
     */
    fun createPagingSource(): PagingSource<Int, T> {
        val sourceId = nextSourceId.incrementAndGet()
        return MemoryPagingSource(store = this).also { source ->
            synchronized(sourcesLock) {
                activeSources[sourceId] = source
            }
            source.registerInvalidatedCallback {
                val internallyInvalidated = synchronized(sourcesLock) {
                    activeSources.remove(sourceId)
                    internallyInvalidatedSourceIds.remove(sourceId)
                }
                if (!internallyInvalidated) {
                    pendingRefresh.value = true
                }
            }
        }
    }

    /**
     * 按内存 offset 返回分页页，并在数据不足时顺序加载网络页。
     *
     * @param offset 当前 PagingSource 请求的内存偏移量。
     * @param loadSize 当前 PagingSource 请求的项数。
     * @return 包含内存快照及下一页 offset 的加载结果。
     */
    suspend fun load(offset: Int, loadSize: Int): PagingSource.LoadResult.Page<Int, T> {
        val (snapshot, postAction) = mutex.withLock {
            if (pendingRefresh.value) {
                resetLocked(bypassCache = true)
            }

            val outcome = ensureLoadedLocked(offset + loadSize)
            createPageSnapshotLocked(offset, loadSize) to outcome
        }
        handlePostLoadOutcome(postAction)

        return PagingSource.LoadResult.Page(
            data = snapshot.data,
            prevKey = if (offset == 0) null else max(offset - loadSize, 0),
            nextKey = snapshot.nextKey,
            itemsBefore = snapshot.startIndex,
            itemsAfter = max(snapshot.totalCount - snapshot.startIndex - snapshot.data.size, 0),
        )
    }

    /**
     * 重新创建 PagingSource 时返回 Store 当前已加载的完整前缀。
     *
     * 这使关闭 placeholders 的列表仍能保持原有 index；首次加载或 UI refresh 后 Store 为空，
     * 因而仍只请求 [loadSize] 条数据。
     *
     * @param loadSize Store 尚未初始化时需要加载的最小数量。
     * @return 从 index 0 开始、覆盖当前全部已加载项的页面。
     */
    suspend fun loadRefresh(loadSize: Int): PagingSource.LoadResult.Page<Int, T> {
        val (snapshot, postAction) = mutex.withLock {
            if (pendingRefresh.value) {
                resetLocked(bypassCache = true)
            }

            val outcome = ensureLoadedLocked(loadSize)
            createPageSnapshotLocked(offset = 0, loadSize = items.size) to outcome
        }
        handlePostLoadOutcome(postAction)

        return PagingSource.LoadResult.Page(
            data = snapshot.data,
            prevKey = null,
            nextKey = snapshot.nextKey,
            itemsBefore = 0,
            itemsAfter = max(snapshot.totalCount - snapshot.data.size, 0),
        )
    }

    suspend fun updateById(id: Id, transform: (T) -> T): Boolean {
        return mutateLocked { current ->
            val index = current.indexOfFirst { idSelector(it) == id }
            if (index < 0) return@mutateLocked false
            val updated = transform(current[index])
            if (updated == current[index]) return@mutateLocked false
            current[index] = updated
            true
        }
    }

    suspend fun updateWhere(predicate: (T) -> Boolean, transform: (T) -> T): Boolean {
        return mutateLocked { current ->
            var changed = false
            current.indices.forEach { index ->
                val item = current[index]
                if (predicate(item)) {
                    val updated = transform(item)
                    if (updated != item) {
                        current[index] = updated
                        changed = true
                    }
                }
            }
            changed
        }
    }

    suspend fun replaceById(id: Id, item: T): Boolean {
        return mutateLocked { current ->
            val index = current.indexOfFirst { idSelector(it) == id }
            if (index < 0) return@mutateLocked false
            if (current[index] == item) return@mutateLocked false
            deletedIds.remove(id)
            current[index] = item
            true
        }
    }

    suspend fun removeById(id: Id): Boolean {
        return mutateLocked { current ->
            val tombstoneAdded = deletedIds.add(id)
            val itemRemoved = current.removeAll { idSelector(it) == id }
            tombstoneAdded || itemRemoved
        }
    }

    suspend fun insert(item: T, index: Int): Boolean {
        return mutateLocked { current ->
            val id = idSelector(item)
            if (current.any { idSelector(it) == id }) return@mutateLocked false

            deletedIds.remove(id)
            current.add(index.coerceIn(0, current.size), item)
            true
        }
    }

    suspend fun filter(predicate: (T) -> Boolean): Boolean {
        return mutateLocked { current ->
            val filtered = current.filter(predicate)
            if (filtered.size == current.size) return@mutateLocked false
            current.clear()
            current.addAll(filtered)
            true
        }
    }

    suspend fun sortWith(comparator: Comparator<in T>): Boolean {
        return mutateLocked { current ->
            val sorted = current.sortedWith(comparator)
            if (sorted == current) return@mutateLocked false
            current.clear()
            current.addAll(sorted)
            true
        }
    }

    suspend fun replaceAll(transform: (List<T>) -> List<T>): Boolean {
        return mutateLocked { current ->
            val replaced = transform(current.toList())
            if (replaced == current) return@mutateLocked false
            current.clear()
            current.addAll(replaced)
            true
        }
    }

    /**
     * 触发网络刷新。
     */
    fun refresh() {
        pendingRefresh.value = true
        val sources = synchronized(sourcesLock) {
            activeSources.values.toList()
        }
        sources.forEach { it.invalidate() }
    }

    private suspend fun mutateLocked(block: (MutableList<T>) -> Boolean): Boolean {
        val changed = mutex.withLock {
            block(items).also { didChange ->
                if (didChange) storeGeneration += 1L
            }
        }

        if (changed) {
            invalidateActiveSources()
        }

        return changed
    }

    private suspend fun ensureLoadedLocked(targetSize: Int): LoadOutcome<T> {
        var outcome: LoadOutcome<T> = LoadOutcome.None
        if (!initialized) {
            val adapter = cacheAdapter
            if (adapter != null && !bypassCacheOnNextLoad) {
                val cached = runCatching { adapter.read() }.getOrNull()
                if (cached != null && cached.data.items.isNotEmpty()) {
                    val transformed = adapter.transform(cached.data.items)
                        .filterNot { idSelector(it) in deletedIds }
                    if (transformed.isNotEmpty()) {
                        items.clear()
                        items.addAll(transformed)
                        nextCursor = cached.data.nextCursor
                        endReached = cached.data.endReached
                        initialized = true
                        loadedMorePagesFromNetwork = false
                        pendingRefresh.value = false
                        // 命中缓存立即返回首屏数据，不再同步阻塞拉取后续分页
                        return LoadOutcome.CacheHit(cached.createdAt)
                    }
                }
            }

            bypassCacheOnNextLoad = false
            val firstPage = onLoadData(nextCursor)
            applyLoadedPageLocked(firstPage)
            loadedMorePagesFromNetwork = false
            if (adapter != null) {
                outcome = LoadOutcome.FirstPageFetched(firstPage)
            }
        }

        while (items.size < targetSize && !endReached) {
            loadedMorePagesFromNetwork = true
            val page = onLoadData(nextCursor)
            applyLoadedPageLocked(page)
        }
        return outcome
    }

    private fun handlePostLoadOutcome(outcome: LoadOutcome<T>) {
        val adapter = cacheAdapter ?: return
        when (outcome) {
            LoadOutcome.None -> Unit
            is LoadOutcome.CacheHit -> scheduleBackgroundRefresh(adapter, outcome.cachedCreatedAt)
            is LoadOutcome.FirstPageFetched -> persistFirstPageAsync(adapter, outcome.page)
        }
    }

    private fun persistFirstPageAsync(adapter: PagingCacheAdapter<T>, page: PageResult<T>) {
        debouncer.markSuccess(adapter.cacheKey, nowMillis())
        adapter.backgroundScope.launch {
            runCatching {
                val filtered = dedupeItems(page.data)
                if (filtered.isEmpty()) {
                    adapter.remove()
                } else {
                    adapter.write(buildSnapshot(adapter, filtered, page.nextCursor))
                }
            }
        }
    }

    private fun scheduleBackgroundRefresh(adapter: PagingCacheAdapter<T>, cachedCreatedAt: Long) {
        val acquired = debouncer.tryAcquire(
            key = adapter.cacheKey,
            cachedCreatedAt = cachedCreatedAt,
            now = nowMillis(),
            debounceMs = adapter.debounceMs,
            failureBackoffMs = adapter.failureBackoffMs,
        )
        if (!acquired) return

        adapter.backgroundScope.launch {
            // 礼让正在执行的关键任务（如打开详情/提交收藏），避免背景 SWR 刷新抢占带宽与连接。
            ResourcePriorityCoordinator.awaitCriticalIdle(
                timeoutMs = ResourcePriorityCoordinator.DEFAULT_CRITICAL_WAIT_TIMEOUT_MS
            )
            val expectedGeneration = mutex.withLock { storeGeneration }
            try {
                val freshPage = onLoadData(null)
                val refreshResult = mutex.withLock {
                    if (storeGeneration != expectedGeneration) {
                        return@withLock null
                    }
                    val filteredFresh = dedupeItems(freshPage.data)
                        .filterNot { idSelector(it) in deletedIds }
                    val nextItems: List<T>
                    val nextNextCursor: PageCursor
                    val nextEndReached: Boolean
                    if (!loadedMorePagesFromNetwork) {
                        nextItems = filteredFresh
                        nextNextCursor = freshPage.nextCursor
                        nextEndReached = freshPage.nextCursor == null || filteredFresh.isEmpty()
                    } else {
                        val freshIds = filteredFresh.mapTo(HashSet(filteredFresh.size)) { idSelector(it) }
                        val tail = items.filter {
                            val id = idSelector(it)
                            id !in freshIds && id !in deletedIds
                        }
                        nextItems = filteredFresh + tail
                        nextNextCursor = nextCursor
                        nextEndReached = endReached
                    }

                    val itemsChanged = nextItems != items
                    val metaChanged = nextNextCursor != nextCursor || nextEndReached != endReached
                    if (itemsChanged) {
                        items.clear()
                        items.addAll(nextItems)
                        storeGeneration += 1L
                    }
                    nextCursor = nextNextCursor
                    endReached = nextEndReached
                    BackgroundRefreshResult(
                        filteredFresh = filteredFresh,
                        freshNextCursor = freshPage.nextCursor,
                        itemsChanged = itemsChanged,
                        metaChanged = metaChanged,
                    )
                }

                if (refreshResult != null) {
                    if (refreshResult.itemsChanged || refreshResult.metaChanged) {
                        runCatching {
                            if (refreshResult.filteredFresh.isEmpty()) {
                                adapter.remove()
                            } else {
                                adapter.write(
                                    buildSnapshot(
                                        adapter = adapter,
                                        filteredFresh = refreshResult.filteredFresh,
                                        freshNextCursor = refreshResult.freshNextCursor,
                                    )
                                )
                            }
                        }
                    }
                    debouncer.markSuccess(adapter.cacheKey, nowMillis())
                    if (refreshResult.itemsChanged) {
                        invalidateActiveSources()
                    }
                } else {
                    debouncer.release(adapter.cacheKey)
                }
            } catch (throwable: CancellationException) {
                debouncer.release(adapter.cacheKey)
                throw throwable
            } catch (_: Throwable) {
                debouncer.markFailure(adapter.cacheKey, nowMillis())
            }
        }
    }

    private fun dedupeItems(raw: List<T>): List<T> {
        if (raw.isEmpty()) return emptyList()
        val seen = HashSet<Id>(raw.size)
        return raw.filter { seen.add(idSelector(it)) }
    }

    private fun buildSnapshot(
        adapter: PagingCacheAdapter<T>,
        filteredFresh: List<T>,
        freshNextCursor: PageCursor,
    ): PagingCacheSnapshot<T> {
        val maxItems = adapter.maxCachedItems.coerceAtLeast(1)
        val saved = if (filteredFresh.size > maxItems) filteredFresh.take(maxItems) else filteredFresh
        val truncated = saved.size < filteredFresh.size
        val snapshotCursor = adapter.resolveNextCursor(
            loadedCount = filteredFresh.size,
            savedCount = saved.size,
            originalNextCursor = freshNextCursor,
        )
        return PagingCacheSnapshot(
            items = saved,
            nextCursor = snapshotCursor,
            endReached = if (truncated) false else snapshotCursor == null,
        )
    }

    private sealed interface LoadOutcome<out T : Any> {
        data object None : LoadOutcome<Nothing>
        data class CacheHit(val cachedCreatedAt: Long) : LoadOutcome<Nothing>
        data class FirstPageFetched<T : Any>(val page: PageResult<T>) : LoadOutcome<T>
    }

    private data class BackgroundRefreshResult<T : Any>(
        val filteredFresh: List<T>,
        val freshNextCursor: PageCursor,
        val itemsChanged: Boolean,
        val metaChanged: Boolean,
    )

    private fun applyLoadedPageLocked(result: PageResult<T>) {
        initialized = true
        val itemCountBefore = items.size

        if (result.data.isNotEmpty()) {
            val indexById = HashMap<Id, Int>(items.size + result.data.size)
            for (i in items.indices) {
                val id = idSelector(items[i])
                if (!indexById.containsKey(id)) {
                    indexById[id] = i
                }
            }

            result.data.forEach { incoming ->
                val id = idSelector(incoming)
                if (id in deletedIds) return@forEach
                val existingIndex = indexById[id]

                if (existingIndex != null) {
                    items[existingIndex] = incoming
                } else {
                    indexById[id] = items.size
                    items.add(incoming)
                }
            }
        }

        nextCursor = result.nextCursor
        // A cursor that only returns existing IDs cannot advance the local snapshot.
        // Stop here so a repeated remote page cannot trigger an unbounded append loop.
        endReached = result.nextCursor == null || items.size == itemCountBefore
        pendingRefresh.value = false
    }

    private fun resetLocked(bypassCache: Boolean = false) {
        items.clear()
        nextCursor = null
        endReached = false
        initialized = false
        pendingRefresh.value = false
        loadedMorePagesFromNetwork = false
        bypassCacheOnNextLoad = bypassCache
        storeGeneration += 1L
    }

    private fun createPageSnapshotLocked(offset: Int, loadSize: Int): MemoryPageSnapshot<T> {
        val startIndex = min(offset, items.size)
        val endIndex = min(offset + loadSize, items.size)
        val pageData = items.subList(startIndex, endIndex).toList()
        val nextKey = when {
            endIndex < items.size -> endIndex
            endReached -> null
            pageData.isEmpty() -> null
            else -> endIndex
        }

        return MemoryPageSnapshot(
            data = pageData,
            startIndex = startIndex,
            totalCount = items.size,
            nextKey = nextKey,
        )
    }

    private fun invalidateActiveSources() {
        val sources = synchronized(sourcesLock) {
            activeSources.map { (sourceId, source) ->
                internallyInvalidatedSourceIds.add(sourceId)
                source
            }
        }
        if (sources.isEmpty()) return

        sources.forEach { it.invalidate() }
    }
}
