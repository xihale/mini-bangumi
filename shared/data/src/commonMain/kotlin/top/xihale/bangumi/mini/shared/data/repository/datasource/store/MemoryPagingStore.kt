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
    private val stateMutex = Mutex()
    private val loadMutex = Mutex()
    private val items = mutableListOf<T>()
    private val deletedIds = mutableSetOf<Id>()
    private val itemVersions = mutableMapOf<Id, Long>()
    private val sourcesLock = SynchronizedObject()
    private val activeSources = linkedMapOf<Int, MemoryPagingSource<T, Id>>()
    private val internallyInvalidatedSourceIds = mutableSetOf<Int>()
    private val nextSourceId = atomic(0)
    private val pendingRefresh = atomic(false)
    private var bypassCacheOnNextLoad = false
    private var loadedMorePagesFromNetwork = false
    private var storeGeneration = 0L
    private var resetEpoch = 0L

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
        val fastSnapshot = stateMutex.withLock {
            if (!pendingRefresh.value && initialized && (items.size >= offset + loadSize || endReached)) {
                createPageSnapshotLocked(offset, loadSize)
            } else {
                null
            }
        }
        if (fastSnapshot != null) {
            return fastSnapshot.toLoadResultPage(offset, loadSize)
        }

        val (snapshot, postAction) = loadMutex.withLock {
            val outcome = ensureLoaded(targetSize = offset + loadSize)
            val loadedSnapshot = stateMutex.withLock {
                createPageSnapshotLocked(offset, loadSize)
            }
            loadedSnapshot to outcome
        }
        handlePostLoadOutcome(postAction)

        return snapshot.toLoadResultPage(offset, loadSize)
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
        val fastSnapshot = stateMutex.withLock {
            if (!pendingRefresh.value && initialized && (items.isNotEmpty() || endReached)) {
                createPageSnapshotLocked(offset = 0, loadSize = items.size)
            } else {
                null
            }
        }
        if (fastSnapshot != null) {
            return fastSnapshot.toRefreshLoadResultPage()
        }

        val (snapshot, postAction) = loadMutex.withLock {
            val readySnapshot = stateMutex.withLock {
                if (!pendingRefresh.value && initialized && (items.isNotEmpty() || endReached)) {
                    createPageSnapshotLocked(offset = 0, loadSize = items.size)
                } else {
                    null
                }
            }
            if (readySnapshot != null) {
                readySnapshot to LoadOutcome.None
            } else {
                val outcome = ensureLoaded(targetSize = loadSize)
                val loadedSnapshot = stateMutex.withLock {
                    createPageSnapshotLocked(offset = 0, loadSize = items.size)
                }
                loadedSnapshot to outcome
            }
        }
        handlePostLoadOutcome(postAction)

        return snapshot.toRefreshLoadResultPage()
    }

    suspend fun updateById(id: Id, transform: (T) -> T): Boolean {
        return mutateLocked { current, nextGeneration ->
            val index = current.indexOfFirst { idSelector(it) == id }
            if (index < 0) return@mutateLocked false
            val updated = transform(current[index])
            if (updated == current[index]) return@mutateLocked false
            current[index] = updated
            itemVersions[id] = nextGeneration
            val updatedId = idSelector(updated)
            if (updatedId != id) {
                itemVersions[updatedId] = nextGeneration
            }
            true
        }
    }

    suspend fun updateWhere(predicate: (T) -> Boolean, transform: (T) -> T): Boolean {
        return mutateLocked { current, nextGeneration ->
            var changed = false
            current.indices.forEach { index ->
                val item = current[index]
                if (predicate(item)) {
                    val updated = transform(item)
                    if (updated != item) {
                        current[index] = updated
                        itemVersions[idSelector(updated)] = nextGeneration
                        changed = true
                    }
                }
            }
            changed
        }
    }

    suspend fun replaceById(id: Id, item: T): Boolean {
        return mutateLocked { current, nextGeneration ->
            val index = current.indexOfFirst { idSelector(it) == id }
            if (index < 0) return@mutateLocked false
            if (current[index] == item) return@mutateLocked false
            deletedIds.remove(id)
            current[index] = item
            itemVersions[id] = nextGeneration
            val newId = idSelector(item)
            if (newId != id) {
                deletedIds.remove(newId)
                itemVersions[newId] = nextGeneration
            }
            true
        }
    }

    suspend fun removeById(id: Id): Boolean {
        return mutateLocked { current, _ ->
            val tombstoneAdded = deletedIds.add(id)
            val itemRemoved = current.removeAll { idSelector(it) == id }
            if (tombstoneAdded || itemRemoved) {
                itemVersions.remove(id)
            }
            tombstoneAdded || itemRemoved
        }
    }

    suspend fun insert(item: T, index: Int): Boolean {
        return mutateLocked { current, nextGeneration ->
            val id = idSelector(item)
            if (current.any { idSelector(it) == id }) return@mutateLocked false

            deletedIds.remove(id)
            current.add(index.coerceIn(0, current.size), item)
            itemVersions[id] = nextGeneration
            true
        }
    }

    suspend fun filter(predicate: (T) -> Boolean): Boolean {
        return mutateLocked { current, _ ->
            val filtered = current.filter(predicate)
            if (filtered.size == current.size) return@mutateLocked false
            current.clear()
            current.addAll(filtered)
            true
        }
    }

    suspend fun sortWith(comparator: Comparator<in T>): Boolean {
        return mutateLocked { current, _ ->
            val sorted = current.sortedWith(comparator)
            if (sorted == current) return@mutateLocked false
            current.clear()
            current.addAll(sorted)
            true
        }
    }

    suspend fun replaceAll(transform: (List<T>) -> List<T>): Boolean {
        return mutateLocked { current, nextGeneration ->
            val previousById = current.associateBy(idSelector)
            val replaced = transform(current.toList())
            if (replaced == current) return@mutateLocked false
            current.clear()
            current.addAll(replaced)
            replaced.forEach { item ->
                val id = idSelector(item)
                if (previousById[id] != item) {
                    itemVersions[id] = nextGeneration
                }
            }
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

    private suspend fun mutateLocked(block: (MutableList<T>, Long) -> Boolean): Boolean {
        val changed = stateMutex.withLock {
            val nextGeneration = storeGeneration + 1L
            block(items, nextGeneration).also { didChange ->
                if (didChange) storeGeneration = nextGeneration
            }
        }

        if (changed) {
            invalidateActiveSources()
        }

        return changed
    }

    private suspend fun ensureLoaded(targetSize: Int): LoadOutcome<T> {
        var outcome: LoadOutcome<T> = LoadOutcome.None
        val initialPlan = stateMutex.withLock {
            if (pendingRefresh.value) {
                resetLocked(bypassCache = true)
            }
            if (!initialized) {
                InitialLoadPlan.NeedInit(
                    shouldTryCache = cacheAdapter != null && !bypassCacheOnNextLoad,
                    resetEpoch = resetEpoch,
                )
            } else {
                InitialLoadPlan.AlreadyInitialized
            }
        }

        if (initialPlan is InitialLoadPlan.NeedInit) {
            val adapter = cacheAdapter
            if (initialPlan.shouldTryCache && adapter != null) {
                val cached = runCatching { adapter.read() }.getOrNull()
                if (cached != null && cached.data.items.isNotEmpty()) {
                    val transformed = adapter.transform(cached.data.items)
                    val cacheCommit = stateMutex.withLock {
                        if (resetEpoch != initialPlan.resetEpoch || pendingRefresh.value) {
                            CacheCommitResult.Stale
                        } else {
                            val filtered = transformed.filterNot { idSelector(it) in deletedIds }
                            if (filtered.isNotEmpty()) {
                                if (items.isEmpty()) {
                                    items.addAll(filtered)
                                } else {
                                    val existingIds = items.mapTo(HashSet(items.size)) { idSelector(it) }
                                    filtered.forEach { cachedItem ->
                                        if (existingIds.add(idSelector(cachedItem))) {
                                            items.add(cachedItem)
                                        }
                                    }
                                }
                                nextCursor = cached.data.nextCursor
                                endReached = cached.data.endReached
                                initialized = true
                                loadedMorePagesFromNetwork = false
                                bypassCacheOnNextLoad = false
                                pendingRefresh.value = false
                                CacheCommitResult.Hit(cached.createdAt)
                            } else {
                                CacheCommitResult.Miss
                            }
                        }
                    }
                    when (cacheCommit) {
                        is CacheCommitResult.Hit -> {
                            // 命中缓存立即返回首屏数据，不再同步阻塞拉取后续分页
                            return LoadOutcome.CacheHit(cacheCommit.createdAt)
                        }

                        CacheCommitResult.Stale -> return LoadOutcome.None
                        CacheCommitResult.Miss -> Unit
                    }
                }
            }

            val firstPageStep = stateMutex.withLock {
                if (resetEpoch != initialPlan.resetEpoch || pendingRefresh.value) {
                    null
                } else {
                    bypassCacheOnNextLoad = false
                    FetchStep(
                        cursor = nextCursor,
                        resetEpoch = resetEpoch,
                        generation = storeGeneration,
                    )
                }
            } ?: return LoadOutcome.None

            val firstPage = onLoadData(firstPageStep.cursor)
            val firstPageCommitted = stateMutex.withLock {
                if (resetEpoch != firstPageStep.resetEpoch || pendingRefresh.value) {
                    false
                } else {
                    applyLoadedPageLocked(
                        result = firstPage,
                        fetchStartGeneration = firstPageStep.generation,
                    )
                    loadedMorePagesFromNetwork = false
                    true
                }
            }
            if (!firstPageCommitted) {
                return LoadOutcome.None
            }
            if (adapter != null) {
                outcome = LoadOutcome.FirstPageFetched(firstPage)
            }
        }

        while (true) {
            val appendStep = stateMutex.withLock {
                if (pendingRefresh.value || !initialized || items.size >= targetSize || endReached) {
                    null
                } else {
                    FetchStep(
                        cursor = nextCursor,
                        resetEpoch = resetEpoch,
                        generation = storeGeneration,
                    )
                }
            } ?: break

            val page = onLoadData(appendStep.cursor)
            val appendCommitted = stateMutex.withLock {
                if (resetEpoch != appendStep.resetEpoch || pendingRefresh.value) {
                    false
                } else {
                    loadedMorePagesFromNetwork = true
                    applyLoadedPageLocked(
                        result = page,
                        fetchStartGeneration = appendStep.generation,
                    )
                    true
                }
            }
            if (!appendCommitted) {
                break
            }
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
            val expectedGeneration = stateMutex.withLock { storeGeneration }
            try {
                val freshPage = onLoadData(null)
                val refreshResult = stateMutex.withLock {
                    if (storeGeneration != expectedGeneration || pendingRefresh.value) {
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
                        val previousById = items.associateBy(idSelector)
                        items.clear()
                        items.addAll(nextItems)
                        storeGeneration += 1L
                        nextItems.forEach { item ->
                            val id = idSelector(item)
                            if (previousById[id] != item) {
                                itemVersions[id] = storeGeneration
                            }
                        }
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

    private sealed interface InitialLoadPlan {
        data object AlreadyInitialized : InitialLoadPlan
        data class NeedInit(
            val shouldTryCache: Boolean,
            val resetEpoch: Long,
        ) : InitialLoadPlan
    }

    private sealed interface CacheCommitResult {
        data class Hit(val createdAt: Long) : CacheCommitResult
        data object Miss : CacheCommitResult
        data object Stale : CacheCommitResult
    }

    private data class FetchStep(
        val cursor: PageCursor,
        val resetEpoch: Long,
        val generation: Long,
    )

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

    private fun applyLoadedPageLocked(
        result: PageResult<T>,
        fetchStartGeneration: Long,
    ) {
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
                    val localVersion = itemVersions[id] ?: 0L
                    if (localVersion <= fetchStartGeneration) {
                        items[existingIndex] = incoming
                    }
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
        itemVersions.clear()
        nextCursor = null
        endReached = false
        initialized = false
        pendingRefresh.value = false
        loadedMorePagesFromNetwork = false
        bypassCacheOnNextLoad = bypassCache
        resetEpoch += 1L
        storeGeneration += 1L
    }

    private fun MemoryPageSnapshot<T>.toLoadResultPage(
        offset: Int,
        loadSize: Int,
    ): PagingSource.LoadResult.Page<Int, T> = PagingSource.LoadResult.Page(
        data = data,
        prevKey = if (offset == 0) null else max(offset - loadSize, 0),
        nextKey = nextKey,
        itemsBefore = startIndex,
        itemsAfter = max(totalCount - startIndex - data.size, 0),
    )

    private fun MemoryPageSnapshot<T>.toRefreshLoadResultPage(): PagingSource.LoadResult.Page<Int, T> =
        PagingSource.LoadResult.Page(
            data = data,
            prevKey = null,
            nextKey = nextKey,
            itemsBefore = 0,
            itemsAfter = max(totalCount - data.size, 0),
        )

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
