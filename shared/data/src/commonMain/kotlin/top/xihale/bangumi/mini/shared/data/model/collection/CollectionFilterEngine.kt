package top.xihale.bangumi.mini.shared.data.model.collection

import kotlinx.collections.immutable.toImmutableList
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import top.xihale.bangumi.mini.shared.core.types.CollectionSortField
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.SortDirection
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject

/**
 * 不可变收藏快照预计算索引，每个快照仅构建一次。
 *
 * 为每个条目预计算小写标题、吐槽、简介、扁平化 Infobox 文本、归一化标签集合、
 * 解析后的放送年份、可排序放送日期与进度比例，避免每次筛选、排序和分面提取重复分配与遍历。
 *
 * @param entries 预计算后的条目索引列表。
 * @param idToIndex 条目 ID 到 [entries] 下标的 O(1) 映射，用于单条增量更新与移除。
 */
class CollectionSnapshotIndex internal constructor(
    internal val entries: List<IndexedSubject>,
    internal val idToIndex: Map<Long, Int>,
) {
    /**
     * 当前索引包含的条目数量。
     */
    val size: Int get() = entries.size

    /**
     * 当前索引是否为空。
     */
    fun isEmpty(): Boolean = entries.isEmpty()

    /**
     * 返回与当前索引条目顺序一致的原始条目列表。
     */
    val items: List<ComposeSubject>
        get() = if (entries.isEmpty()) emptyList() else entries.map { it.item }

    /**
     * 以 O(1) 复杂度判断索引中是否包含指定条目 ID。
     *
     * @param subjectId 目标条目 ID。
     */
    operator fun contains(subjectId: Long): Boolean = subjectId in idToIndex

    internal data class NormalizedTag(
        val displayName: String,
        val lower: String,
    )

    internal class IndexedSubject(
        val item: ComposeSubject,
        val nameCnLower: String,
        val nameLower: String,
        val displayNameLower: String,
        val commentLower: String,
        val hasComment: Boolean,
        val infoLower: String,
        val infoboxTextLower: String,
        val userTagsLower: List<String>,
        val communityTagsLower: List<String>,
        val metaTagsLower: List<String>,
        val uniqueUserTags: List<NormalizedTag>,
        val uniqueCommunityTags: List<NormalizedTag>,
        val uniqueMetaTags: List<NormalizedTag>,
        val allNormalizedTags: Set<String>,
        val normalizedMetaTags: Set<String>,
        val airYear: Int,
        val sortableAirDate: String?,
        val progressRatio: Double,
    )

    companion object {
        /**
         * 空快照索引单例。
         */
        val Empty: CollectionSnapshotIndex = CollectionSnapshotIndex(
            entries = emptyList(),
            idToIndex = emptyMap(),
        )
    }
}

/**
 * 纯 Kotlin 客户端收藏多维筛选、排序、分面提取及增量快照合并引擎。
 *
 * 所有函数均为无副作用纯函数，可在 ViewModel 状态推导与单元测试中直接调用，零网络依赖。
 */
object CollectionFilterEngine {

    /**
     * 调用 `p1/collections/subjects?since=...` 时向前重叠的安全秒数，防止设备与服务端时钟偏差导致漏拉。
     */
    const val DEFAULT_SINCE_OVERLAP_SECONDS = 60L

    /**
     * 分面提取默认返回的最大标签数。
     */
    const val DEFAULT_MAX_FACET_TAGS = 60

    /**
     * 为收藏快照条目列表构建不可变预计算索引 [CollectionSnapshotIndex]。
     *
     * @param items 快照原始条目列表。
     * @return 预计算后的不可变快照索引。
     */
    fun buildIndex(items: List<ComposeSubject>): CollectionSnapshotIndex {
        if (items.isEmpty()) return CollectionSnapshotIndex.Empty
        val entries = ArrayList<CollectionSnapshotIndex.IndexedSubject>(items.size)
        val idToIndex = HashMap<Long, Int>(items.size)
        for (i in items.indices) {
            val item = items[i]
            entries.add(indexSubject(item))
            idToIndex[item.id] = i
        }
        return CollectionSnapshotIndex(
            entries = entries,
            idToIndex = idToIndex,
        )
    }

    /**
     * 针对单条更新事件对既有 [CollectionSnapshotIndex] 执行 O(1) 条目重索引或移除，避免重建整份快照索引。
     *
     * 若条目不在索引中则返回原索引实例；若状态或类型不再匹配目标快照维度则将其移出；
     * 否则仅重算该条目的索引项并复用其余条目的预计算字段与 ID 映射。
     *
     * @param index 原有快照索引。
     * @param updated 最新条目数据。
     * @param subjectType 当前快照限定的条目类型，取值见 [SubjectType]（[SubjectType.UNKNOWN] 表示不限）。
     * @param collectionType 当前快照限定的收藏状态，取值见 [CollectionType]（[CollectionType.UNKNOWN] 表示不限）。
     * @return 更新后的不可变快照索引；若未命中则返回原实例。
     */
    fun updateIndexItem(
        index: CollectionSnapshotIndex,
        updated: ComposeSubject,
        @SubjectType subjectType: Int = SubjectType.UNKNOWN,
        @CollectionType collectionType: Int = CollectionType.UNKNOWN,
    ): CollectionSnapshotIndex {
        if (index.isEmpty() || updated.id <= 0L) return index
        val pos = index.idToIndex[updated.id] ?: return index

        val matchesStatus = collectionType == CollectionType.UNKNOWN ||
            updated.interest.type == collectionType
        val matchesType = subjectType == SubjectType.UNKNOWN ||
            updated.type == subjectType

        if (!matchesStatus || !matchesType) {
            return removeIndexItemAt(index, pos)
        }

        val nextEntries = ArrayList(index.entries)
        nextEntries[pos] = indexSubject(updated)
        return CollectionSnapshotIndex(
            entries = nextEntries,
            idToIndex = index.idToIndex,
        )
    }

    /**
     * 从既有 [CollectionSnapshotIndex] 中移除指定条目 ID，避免重建其余条目的预计算字段。
     *
     * @param index 原有快照索引。
     * @param subjectId 待移除的条目 ID。
     * @return 移除后的不可变快照索引；若条目不存在则返回原实例。
     */
    fun removeIndexItem(
        index: CollectionSnapshotIndex,
        subjectId: Long,
    ): CollectionSnapshotIndex {
        if (index.isEmpty() || subjectId <= 0L) return index
        val pos = index.idToIndex[subjectId] ?: return index
        return removeIndexItemAt(index, pos)
    }

    private fun removeIndexItemAt(
        index: CollectionSnapshotIndex,
        pos: Int,
    ): CollectionSnapshotIndex {
        val nextSize = index.entries.size - 1
        if (nextSize <= 0) return CollectionSnapshotIndex.Empty
        val nextEntries = ArrayList<CollectionSnapshotIndex.IndexedSubject>(nextSize)
        val nextIdToIndex = HashMap<Long, Int>(nextSize)
        var writeIdx = 0
        for (i in index.entries.indices) {
            if (i == pos) continue
            val entry = index.entries[i]
            nextEntries.add(entry)
            nextIdToIndex[entry.item.id] = writeIdx
            writeIdx++
        }
        return CollectionSnapshotIndex(
            entries = nextEntries,
            idToIndex = nextIdToIndex,
        )
    }

    /**
     * 对收藏条目列表执行多维筛选与排序（向后兼容入口，内部自动构建预计算索引）。
     *
     * @param items 待检索的条目集合。
     * @param query 筛选与排序参数，详见 [ComposeCollectionQuery]。
     * @return 符合条件并按指定字段与方向排序后的新列表。
     */
    fun query(
        items: List<ComposeSubject>,
        query: ComposeCollectionQuery,
    ): List<ComposeSubject> {
        if (items.isEmpty()) return emptyList()
        return query(buildIndex(items), query)
    }

    /**
     * 基于预计算快照索引 [CollectionSnapshotIndex] 执行多维筛选与排序。
     *
     * 关键词匹配与相关性打分在单遍遍历内完成，排序直接读取预计算键，避免比较器内重复转换与分配。
     *
     * @param index 预计算后的快照索引。
     * @param query 筛选与排序参数，详见 [ComposeCollectionQuery]。
     * @return 符合条件并按指定字段与方向排序后的新列表。
     */
    fun query(
        index: CollectionSnapshotIndex,
        query: ComposeCollectionQuery,
    ): List<ComposeSubject> {
        if (index.isEmpty()) return emptyList()

        val normalizedKeyword = query.keyword.trim().lowercase()
        val requiredTags = if (query.selectedTags.isEmpty()) {
            emptySet()
        } else {
            buildSet(query.selectedTags.size) {
                for (raw in query.selectedTags) {
                    val normalized = raw.trim().lowercase()
                    if (normalized.isNotEmpty()) add(normalized)
                }
            }
        }
        val requiredMetaTags = if (query.selectedMetaTags.isEmpty()) {
            emptySet()
        } else {
            buildSet(query.selectedMetaTags.size) {
                for (raw in query.selectedMetaTags) {
                    val normalized = raw.trim().lowercase()
                    if (normalized.isNotEmpty()) add(normalized)
                }
            }
        }

        val entries = index.entries
        if (query.sortField == CollectionSortField.MATCH) {
            val scored = ArrayList<ScoredIndexedSubject>(entries.size)
            for (i in entries.indices) {
                val entry = entries[i]
                if (!matchesNonKeyword(entry, query, requiredTags, requiredMetaTags)) continue
                val matchScore = if (normalizedKeyword.isNotEmpty()) {
                    val score = evaluateKeywordMatchScore(entry, normalizedKeyword)
                    if (score <= 0) continue
                    score
                } else {
                    0
                }
                scored.add(ScoredIndexedSubject(entry = entry, matchScore = matchScore))
            }
            if (scored.isEmpty()) return emptyList()
            scored.sortWith(buildMatchComparator(query.sortDirection))
            return scored.map { it.entry.item }
        }

        val matched = ArrayList<CollectionSnapshotIndex.IndexedSubject>(entries.size)
        for (i in entries.indices) {
            val entry = entries[i]
            if (!matchesNonKeyword(entry, query, requiredTags, requiredMetaTags)) continue
            if (normalizedKeyword.isNotEmpty() && !matchesKeyword(entry, normalizedKeyword)) continue
            matched.add(entry)
        }
        if (matched.isEmpty()) return emptyList()
        matched.sortWith(buildIndexedComparator(query.sortField, query.sortDirection))
        return matched.map { it.item }
    }

    /**
     * 从收藏条目列表中提取分面统计（向后兼容入口，内部自动构建预计算索引）。
     *
     * @param items 待统计的条目集合。
     * @param maxTags 返回的标签分面最大数量。
     * @return 聚合后的 [ComposeCollectionFacets]。
     */
    fun extractFacets(
        items: List<ComposeSubject>,
        maxTags: Int = DEFAULT_MAX_FACET_TAGS,
    ): ComposeCollectionFacets {
        if (items.isEmpty()) return ComposeCollectionFacets.Empty
        return extractFacets(buildIndex(items), maxTags)
    }

    /**
     * 基于预计算快照索引 [CollectionSnapshotIndex] 提取分面统计（标签云、元标签、年份、个人评分分布、短评计数）。
     *
     * 复用预计算的去重归一化标签与放送年份，避免逐条目分配 `HashSet` 与比较器内重复 `.lowercase()`。
     *
     * @param index 预计算后的快照索引。
     * @param maxTags 返回的标签分面最大数量。
     * @return 聚合后的 [ComposeCollectionFacets]。
     */
    fun extractFacets(
        index: CollectionSnapshotIndex,
        maxTags: Int = DEFAULT_MAX_FACET_TAGS,
    ): ComposeCollectionFacets {
        if (index.isEmpty()) return ComposeCollectionFacets.Empty

        val userTagCounts = LinkedHashMap<String, TagCounter>()
        val communityTagCounts = LinkedHashMap<String, TagCounter>()
        val metaTagCounts = LinkedHashMap<String, TagCounter>()
        val years = HashSet<Int>()
        val ratingCounts = IntArray(11)
        var withCommentCount = 0

        val entries = index.entries
        for (i in entries.indices) {
            val entry = entries[i]
            val item = entry.item

            for (tag in entry.uniqueUserTags) {
                val counter = userTagCounts[tag.displayName]
                if (counter != null) {
                    counter.count++
                } else {
                    userTagCounts[tag.displayName] = TagCounter(tag.displayName, tag.lower, 1)
                }
            }

            for (tag in entry.uniqueCommunityTags) {
                val counter = communityTagCounts[tag.displayName]
                if (counter != null) {
                    counter.count++
                } else {
                    communityTagCounts[tag.displayName] = TagCounter(tag.displayName, tag.lower, 1)
                }
            }

            for (meta in entry.uniqueMetaTags) {
                val counter = metaTagCounts[meta.displayName]
                if (counter != null) {
                    counter.count++
                } else {
                    metaTagCounts[meta.displayName] = TagCounter(meta.displayName, meta.lower, 1)
                }
            }

            if (entry.airYear > 0) years.add(entry.airYear)

            val rate = item.interest.rate.coerceIn(0, 10)
            ratingCounts[rate]++

            if (entry.hasComment) {
                withCommentCount++
            }
        }

        val safeMaxTags = maxTags.coerceAtLeast(0)

        // 优先展示用户个人标签，若未达到上限则补充不重复的社区标签
        val userTagKeysLower = HashSet<String>(userTagCounts.size)
        for (counter in userTagCounts.values) {
            userTagKeysLower.add(counter.lower)
        }
        val combinedTags = buildList(minOf(safeMaxTags, userTagCounts.size + communityTagCounts.size)) {
            if (safeMaxTags > 0) {
                val sortedUser = userTagCounts.values.sortedWith(TAG_COUNTER_COMPARATOR)
                for (counter in sortedUser) {
                    if (size >= safeMaxTags) break
                    add(ComposeCollectionTagFacet(name = counter.name, count = counter.count, isUserTag = true))
                }
                if (size < safeMaxTags) {
                    val filteredCommunity = ArrayList<TagCounter>(communityTagCounts.size)
                    for (counter in communityTagCounts.values) {
                        if (counter.lower !in userTagKeysLower) {
                            filteredCommunity.add(counter)
                        }
                    }
                    filteredCommunity.sortWith(TAG_COUNTER_COMPARATOR)
                    for (counter in filteredCommunity) {
                        if (size >= safeMaxTags) break
                        add(ComposeCollectionTagFacet(name = counter.name, count = counter.count, isUserTag = false))
                    }
                }
            }
        }

        val metaTags = if (safeMaxTags == 0 || metaTagCounts.isEmpty()) {
            emptyList()
        } else {
            metaTagCounts.values
                .sortedWith(TAG_COUNTER_COMPARATOR)
                .take(safeMaxTags)
                .map { ComposeCollectionTagFacet(name = it.name, count = it.count, isUserTag = false) }
        }

        val ratingDistribution = (1..10).map { score ->
            ComposeCollectionRatingBucket(rate = score, count = ratingCounts[score])
        }

        return ComposeCollectionFacets(
            totalCount = entries.size,
            tags = combinedTags.toImmutableList(),
            metaTags = metaTags.toImmutableList(),
            years = years.sortedDescending().toImmutableList(),
            ratingDistribution = ratingDistribution.toImmutableList(),
            unratedCount = ratingCounts[0],
            withCommentCount = withCommentCount,
        )
    }

    /**
     * 将基于 `since` 拉取的增量收藏条目合并至既有快照。
     *
     * 合并规则：
     * 1. 按 [ComposeSubject.id] 幂等覆盖或新增条目；
     * 2. 若快照限定了 [ComposeCollectionSnapshot.collectionType]，而增量条目的 `interest.type` 已变更为其他状态，则将其移出当前快照；
     * 3. 若快照限定了 [ComposeCollectionSnapshot.subjectType]，且增量条目类型不匹配，同样将其移出当前快照。
     *
     * @param existing 原有快照。
     * @param delta 增量拉取返回的条目列表。
     * @param syncedAtMs 本次同步完成时间戳（Unix 毫秒）。
     * @param serverTotal 服务端返回的总数（若可知）。
     * @return 合并后的新快照。
     */
    fun mergeSnapshot(
        existing: ComposeCollectionSnapshot,
        delta: List<ComposeSubject>,
        syncedAtMs: Long,
        serverTotal: Int? = null,
    ): ComposeCollectionSnapshot {
        val merged = LinkedHashMap<Long, ComposeSubject>(existing.items.size + delta.size)
        for (item in existing.items) {
            merged[item.id] = item
        }
        for (item in delta) {
            val matchesCollectionType = existing.collectionType == CollectionType.UNKNOWN ||
                item.interest.type == CollectionType.UNKNOWN ||
                item.interest.type == existing.collectionType
            val matchesSubjectType = existing.subjectType == SubjectType.UNKNOWN ||
                item.type == SubjectType.UNKNOWN ||
                item.type == existing.subjectType

            if (matchesCollectionType && matchesSubjectType) {
                merged[item.id] = item
            } else {
                merged.remove(item.id)
            }
        }
        val items = merged.values.toList()
        val resolvedTotal = serverTotal?.takeIf { it > 0 }?.coerceAtLeast(items.size) ?: items.size
        return existing.copy(
            items = items.toImmutableList(),
            totalCount = resolvedTotal,
            lastSyncedAtMs = maxOf(existing.lastSyncedAtMs, syncedAtMs),
        )
    }

    /**
     * 在本地快照中移除指定条目（用于乐观取消收藏）。
     *
     * @param snapshot 原有快照。
     * @param subjectId 待移除条目 ID。
     * @return 更新后的快照。
     */
    fun removeItem(
        snapshot: ComposeCollectionSnapshot,
        subjectId: Long,
    ): ComposeCollectionSnapshot {
        val remaining = snapshot.items.filterNot { it.id == subjectId }
        if (remaining.size == snapshot.items.size) return snapshot
        return snapshot.copy(
            items = remaining.toImmutableList(),
            totalCount = (snapshot.totalCount - 1).coerceAtLeast(remaining.size),
        )
    }

    /**
     * 将单条更新后的条目写入或移出本地快照。
     *
     * @param snapshot 原有快照。
     * @param item 最新条目数据。
     * @return 更新后的快照。
     */
    fun upsertItem(
        snapshot: ComposeCollectionSnapshot,
        item: ComposeSubject,
    ): ComposeCollectionSnapshot = mergeSnapshot(
        existing = snapshot,
        delta = listOf(item),
        syncedAtMs = snapshot.lastSyncedAtMs,
        serverTotal = null,
    )

    /**
     * 将快照的毫秒级同步时间转换为 `p1/collections/subjects` 接口所需的 `since` Unix 秒级时间戳。
     *
     * @param lastSyncedAtMs 上次同步时间戳（Unix 毫秒）。
     * @param overlapSeconds 向前重叠的安全秒数，默认 [DEFAULT_SINCE_OVERLAP_SECONDS]。
     * @return 有效的秒级时间戳；若尚未同步过则返回 `null`。
     */
    fun toSinceUnixSeconds(
        lastSyncedAtMs: Long,
        overlapSeconds: Long = DEFAULT_SINCE_OVERLAP_SECONDS,
    ): Long? {
        if (lastSyncedAtMs <= 0L) return null
        val epochSeconds = lastSyncedAtMs / 1000L
        return (epochSeconds - overlapSeconds).coerceAtLeast(0L)
    }

    private fun indexSubject(item: ComposeSubject): CollectionSnapshotIndex.IndexedSubject {
        val nameCnLower = item.nameCn.lowercase()
        val nameLower = item.name.lowercase()
        val displayNameLower = if (item.nameCn.isNotBlank()) nameCnLower else nameLower
        val comment = item.interest.comment
        val commentLower = comment.lowercase()
        val hasComment = comment.isNotBlank()
        val infoLower = item.info.lowercase()
        val infoboxTextLower = item.infoboxText()

        val rawUserTags = item.interest.tags
        val userTagsLower = if (rawUserTags.isEmpty()) {
            emptyList()
        } else {
            ArrayList<String>(rawUserTags.size).apply {
                for (raw in rawUserTags) add(raw.lowercase())
            }
        }
        val uniqueUserTags = extractUniqueTags(rawUserTags) { it }

        val rawCommunityTags = item.tags
        val communityTagsLower = if (rawCommunityTags.isEmpty()) {
            emptyList()
        } else {
            ArrayList<String>(rawCommunityTags.size).apply {
                for (tagObj in rawCommunityTags) add(tagObj.name.lowercase())
            }
        }
        val uniqueCommunityTags = extractUniqueTags(rawCommunityTags) { it.name }

        val rawMetaTags = item.metaTags
        val metaTagsLower = if (rawMetaTags.isEmpty()) {
            emptyList()
        } else {
            ArrayList<String>(rawMetaTags.size).apply {
                for (raw in rawMetaTags) add(raw.lowercase())
            }
        }
        val uniqueMetaTags = extractUniqueTags(rawMetaTags) { it }

        val normalizedMetaTags = if (uniqueMetaTags.isEmpty()) {
            emptySet()
        } else {
            HashSet<String>(uniqueMetaTags.size).apply {
                for (tag in uniqueMetaTags) add(tag.lower)
            }
        }

        val totalTagCapacity = uniqueUserTags.size + uniqueCommunityTags.size + uniqueMetaTags.size
        val allNormalizedTags = if (totalTagCapacity == 0) {
            emptySet()
        } else {
            HashSet<String>(totalTagCapacity).apply {
                for (tag in uniqueUserTags) add(tag.lower)
                for (tag in uniqueCommunityTags) add(tag.lower)
                for (tag in uniqueMetaTags) add(tag.lower)
            }
        }

        val airYear = item.resolveAirYear()
        val sortableAirDate = item.sortableAirDate(airYear).takeIf { it.isNotEmpty() }
        val progressRatio = item.progressRatio()

        return CollectionSnapshotIndex.IndexedSubject(
            item = item,
            nameCnLower = nameCnLower,
            nameLower = nameLower,
            displayNameLower = displayNameLower,
            commentLower = commentLower,
            hasComment = hasComment,
            infoLower = infoLower,
            infoboxTextLower = infoboxTextLower,
            userTagsLower = userTagsLower,
            communityTagsLower = communityTagsLower,
            metaTagsLower = metaTagsLower,
            uniqueUserTags = uniqueUserTags,
            uniqueCommunityTags = uniqueCommunityTags,
            uniqueMetaTags = uniqueMetaTags,
            allNormalizedTags = allNormalizedTags,
            normalizedMetaTags = normalizedMetaTags,
            airYear = airYear,
            sortableAirDate = sortableAirDate,
            progressRatio = progressRatio,
        )
    }

    private inline fun <T> extractUniqueTags(
        rawTags: List<T>,
        nameSelector: (T) -> String,
    ): List<CollectionSnapshotIndex.NormalizedTag> {
        if (rawTags.isEmpty()) return emptyList()
        val seen = HashSet<String>(rawTags.size)
        val result = ArrayList<CollectionSnapshotIndex.NormalizedTag>(rawTags.size)
        for (i in rawTags.indices) {
            val trimmed = nameSelector(rawTags[i]).trim()
            if (trimmed.isEmpty()) continue
            val lower = trimmed.lowercase()
            if (seen.add(lower)) {
                result.add(CollectionSnapshotIndex.NormalizedTag(displayName = trimmed, lower = lower))
            }
        }
        return result
    }

    private fun matchesNonKeyword(
        entry: CollectionSnapshotIndex.IndexedSubject,
        query: ComposeCollectionQuery,
        requiredTags: Set<String>,
        requiredMetaTags: Set<String>,
    ): Boolean {
        val item = entry.item
        if (query.subjectType != SubjectType.UNKNOWN && item.type != query.subjectType) return false
        if (query.collectionType != CollectionType.UNKNOWN && item.interest.type != query.collectionType) return false
        if (!query.includeNsfw && item.nsfw) return false
        when (query.isPrivate) {
            true -> if (!item.interest.isPrivate) return false
            false -> if (item.interest.isPrivate) return false
            null -> if (!query.includePrivate && item.interest.isPrivate) return false
        }

        val rate = item.interest.rate
        if (query.unratedOnly && rate > 0) return false
        query.minRating?.let { min ->
            if (rate <= 0 || rate < min) return false
        }
        query.maxRating?.let { max ->
            if (rate <= 0 || rate > max) return false
        }

        val score = item.rating.score
        query.minGlobalScore?.let { min ->
            if (score <= 0.0 || score < min) return false
        }
        query.maxGlobalScore?.let { max ->
            if (score <= 0.0 || score > max) return false
        }

        when (query.hasComment) {
            true -> if (!entry.hasComment) return false
            false -> if (entry.hasComment) return false
            null -> Unit
        }

        val airYear = entry.airYear
        query.year?.let { targetYear ->
            if (airYear != targetYear) return false
        }
        if (query.yearStart != null || query.yearEnd != null) {
            if (airYear <= 0) return false
            query.yearStart?.let { start -> if (airYear < start) return false }
            query.yearEnd?.let { end -> if (airYear > end) return false }
        }
        query.decade?.let { targetDecade ->
            val base = (targetDecade / 10) * 10
            if (airYear !in base..(base + 9)) return false
        }

        if (requiredTags.isNotEmpty()) {
            val itemTags = entry.allNormalizedTags
            for (tag in requiredTags) {
                if (tag !in itemTags) return false
            }
        }

        if (requiredMetaTags.isNotEmpty()) {
            val itemMetaTags = entry.normalizedMetaTags
            for (meta in requiredMetaTags) {
                if (meta !in itemMetaTags) return false
            }
        }

        return true
    }

    private fun matchesKeyword(
        entry: CollectionSnapshotIndex.IndexedSubject,
        keyword: String,
    ): Boolean {
        if (entry.nameCnLower.contains(keyword)) return true
        if (entry.nameLower.contains(keyword)) return true
        if (entry.commentLower.contains(keyword)) return true
        if (entry.userTagsLower.any { it.contains(keyword) }) return true
        if (entry.communityTagsLower.any { it.contains(keyword) }) return true
        if (entry.metaTagsLower.any { it.contains(keyword) }) return true
        if (entry.infoLower.contains(keyword)) return true
        if (entry.infoboxTextLower.contains(keyword)) return true
        return false
    }

    private fun evaluateKeywordMatchScore(
        entry: CollectionSnapshotIndex.IndexedSubject,
        keyword: String,
    ): Int {
        val cn = entry.nameCnLower
        val raw = entry.nameLower
        var score = 0
        when {
            cn == keyword || raw == keyword -> score += 100
            cn.startsWith(keyword) || raw.startsWith(keyword) -> score += 70
            cn.contains(keyword) || raw.contains(keyword) -> score += 50
        }

        var userTagExact = false
        var userTagPartial = false
        for (tag in entry.userTagsLower) {
            if (tag == keyword) {
                userTagExact = true
                break
            }
            if (!userTagPartial && tag.contains(keyword)) {
                userTagPartial = true
            }
        }
        if (userTagExact) {
            score += 40
        } else if (userTagPartial) {
            score += 25
        }

        if (entry.commentLower.contains(keyword)) score += 20
        if (entry.metaTagsLower.any { it.contains(keyword) }) score += 15
        if (entry.communityTagsLower.any { it.contains(keyword) }) score += 12
        if (entry.infoLower.contains(keyword)) score += 10
        if (entry.infoboxTextLower.contains(keyword)) score += 10
        return score
    }

    private fun buildMatchComparator(
        @SortDirection direction: Int,
    ): Comparator<ScoredIndexedSubject> {
        val isAsc = direction == SortDirection.ASC
        return Comparator { a, b ->
            val cmp = a.matchScore.compareTo(b.matchScore)
            val primary = if (isAsc) cmp else -cmp
            if (primary != 0) return@Comparator primary
            compareTieBreakers(a.entry.item, b.entry.item)
        }
    }

    private fun buildIndexedComparator(
        @CollectionSortField sortField: String,
        @SortDirection direction: Int,
    ): Comparator<CollectionSnapshotIndex.IndexedSubject> {
        val isAsc = direction == SortDirection.ASC
        return Comparator { a, b ->
            val primary = when (sortField) {
                CollectionSortField.RATE -> compareMissingLastInt(
                    aValue = a.item.interest.rate,
                    bValue = b.item.interest.rate,
                    ascending = isAsc,
                )

                CollectionSortField.SCORE -> compareMissingLastDouble(
                    aValue = a.item.rating.score,
                    bValue = b.item.rating.score,
                    ascending = isAsc,
                )

                CollectionSortField.RANK -> compareMissingLastInt(
                    aValue = a.item.rating.rank,
                    bValue = b.item.rating.rank,
                    ascending = isAsc,
                )

                CollectionSortField.DATE -> compareMissingLast(
                    aValue = a.sortableAirDate,
                    bValue = b.sortableAirDate,
                    ascending = isAsc,
                )

                CollectionSortField.TITLE -> {
                    val cmp = a.displayNameLower.compareTo(b.displayNameLower)
                    if (isAsc) cmp else -cmp
                }

                CollectionSortField.PROGRESS -> {
                    val cmp = a.progressRatio.compareTo(b.progressRatio)
                    if (isAsc) cmp else -cmp
                }

                else -> {
                    val cmp = a.item.interest.updatedAt.compareTo(b.item.interest.updatedAt)
                    if (isAsc) cmp else -cmp
                }
            }
            if (primary != 0) return@Comparator primary
            compareTieBreakers(a.item, b.item)
        }
    }

    private fun compareTieBreakers(a: ComposeSubject, b: ComposeSubject): Int {
        // 次级稳定排序：按更新时间降序，再按 ID 升序
        val updatedCmp = b.interest.updatedAt.compareTo(a.interest.updatedAt)
        return if (updatedCmp != 0) updatedCmp else a.id.compareTo(b.id)
    }

    private fun compareMissingLastInt(
        aValue: Int,
        bValue: Int,
        ascending: Boolean,
    ): Int {
        val aMissing = aValue <= 0
        val bMissing = bValue <= 0
        if (aMissing && bMissing) return 0
        if (aMissing) return 1
        if (bMissing) return -1
        val cmp = aValue.compareTo(bValue)
        return if (ascending) cmp else -cmp
    }

    private fun compareMissingLastDouble(
        aValue: Double,
        bValue: Double,
        ascending: Boolean,
    ): Int {
        val aMissing = aValue <= 0.0
        val bMissing = bValue <= 0.0
        if (aMissing && bMissing) return 0
        if (aMissing) return 1
        if (bMissing) return -1
        val cmp = aValue.compareTo(bValue)
        return if (ascending) cmp else -cmp
    }

    private fun <T : Comparable<T>> compareMissingLast(
        aValue: T?,
        bValue: T?,
        ascending: Boolean,
    ): Int {
        if (aValue == null && bValue == null) return 0
        if (aValue == null) return 1
        if (bValue == null) return -1
        val cmp = aValue.compareTo(bValue)
        return if (ascending) cmp else -cmp
    }

    private fun ComposeSubject.resolveAirYear(): Int {
        if (airtime.year > 0) return airtime.year
        val rawDate = airtime.date.ifBlank { airDate }
        if (rawDate.length >= 4) {
            rawDate.take(4).toIntOrNull()?.let { if (it in 1900..2100) return it }
        }
        return 0
    }

    private fun ComposeSubject.sortableAirDate(resolvedYear: Int): String {
        val raw = airtime.date.ifBlank { airDate }
        if (raw.isNotBlank()) return raw
        if (resolvedYear <= 0) return ""
        return "${resolvedYear.toString().padStart(4, '0')}-${airtime.month.coerceAtLeast(0).toString().padStart(2, '0')}-00"
    }

    private fun ComposeSubject.progressRatio(): Double {
        val done = if (type == SubjectType.BOOK && interest.volStatus > interest.epStatus) {
            interest.volStatus
        } else {
            interest.epStatus
        }
        val total = if (type == SubjectType.BOOK && volumes > 0) volumes else eps
        if (total > 0) return done.toDouble() / total.toDouble()
        return done.toDouble()
    }

    private fun ComposeSubject.infoboxText(): String {
        if (infobox.isEmpty()) return ""
        return buildString {
            for (entry in infobox) {
                append(entry.key.lowercase())
                append(' ')
                when (val raw = entry.value) {
                    is JsonPrimitive -> raw.contentOrNull?.let { append(it.lowercase()).append(' ') }
                    is JsonArray -> raw.forEach { element ->
                        when (element) {
                            is JsonPrimitive -> element.contentOrNull?.let { append(it.lowercase()).append(' ') }
                            is JsonObject -> {
                                (element["k"] as? JsonPrimitive)?.contentOrNull?.let { append(it.lowercase()).append(' ') }
                                (element["v"] as? JsonPrimitive)?.contentOrNull?.let { append(it.lowercase()).append(' ') }
                            }
                            else -> Unit
                        }
                    }
                    else -> Unit
                }
            }
        }
    }

    private class TagCounter(
        val name: String,
        val lower: String,
        var count: Int,
    )

    private class ScoredIndexedSubject(
        val entry: CollectionSnapshotIndex.IndexedSubject,
        val matchScore: Int,
    )

    private val TAG_COUNTER_COMPARATOR = Comparator<TagCounter> { a, b ->
        val countCmp = b.count.compareTo(a.count)
        if (countCmp != 0) countCmp else a.lower.compareTo(b.lower)
    }
}
