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
     * 对收藏条目列表执行多维筛选与排序。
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

        val normalizedKeyword = query.keyword.trim().lowercase()
        val requiredTags = query.selectedTags
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .toSet()
        val requiredMetaTags = query.selectedMetaTags
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .toSet()

        val scored = items.mapNotNull { item ->
            if (!matches(item, query, normalizedKeyword, requiredTags, requiredMetaTags)) {
                return@mapNotNull null
            }
            val matchScore = if (normalizedKeyword.isNotEmpty()) {
                computeMatchScore(item, normalizedKeyword)
            } else {
                0
            }
            ScoredSubject(item = item, matchScore = matchScore)
        }

        val comparator = buildComparator(query.sortField, query.sortDirection)
        return scored.sortedWith(comparator).map { it.item }
    }

    /**
     * 从收藏条目列表中提取分面统计（标签云、元标签、年份、个人评分分布、短评计数）。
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

        val userTagCounts = LinkedHashMap<String, Int>()
        val communityTagCounts = LinkedHashMap<String, Int>()
        val metaTagCounts = LinkedHashMap<String, Int>()
        val years = HashSet<Int>()
        val ratingCounts = IntArray(11)
        var withCommentCount = 0

        for (item in items) {
            val seenUserTags = HashSet<String>()
            for (rawTag in item.interest.tags) {
                val tag = rawTag.trim()
                if (tag.isNotEmpty() && seenUserTags.add(tag.lowercase())) {
                    userTagCounts[tag] = (userTagCounts[tag] ?: 0) + 1
                }
            }

            val seenCommunityTags = HashSet<String>()
            for (tagObj in item.tags) {
                val tag = tagObj.name.trim()
                if (tag.isNotEmpty() && seenCommunityTags.add(tag.lowercase())) {
                    communityTagCounts[tag] = (communityTagCounts[tag] ?: 0) + 1
                }
            }

            val seenMetaTags = HashSet<String>()
            for (rawMeta in item.metaTags) {
                val meta = rawMeta.trim()
                if (meta.isNotEmpty() && seenMetaTags.add(meta.lowercase())) {
                    metaTagCounts[meta] = (metaTagCounts[meta] ?: 0) + 1
                }
            }

            val year = item.resolveAirYear()
            if (year > 0) years.add(year)

            val rate = item.interest.rate.coerceIn(0, 10)
            ratingCounts[rate]++

            if (item.interest.comment.isNotBlank()) {
                withCommentCount++
            }
        }

        // 优先展示用户个人标签，若未达到上限则补充不重复的社区标签
        val userTagKeysLower = userTagCounts.keys.map { it.lowercase() }.toHashSet()
        val combinedTags = buildList {
            userTagCounts.entries
                .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key.lowercase() })
                .forEach { add(ComposeCollectionTagFacet(name = it.key, count = it.value, isUserTag = true)) }
            if (size < maxTags) {
                communityTagCounts.entries
                    .filter { it.key.lowercase() !in userTagKeysLower }
                    .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key.lowercase() })
                    .forEach { add(ComposeCollectionTagFacet(name = it.key, count = it.value, isUserTag = false)) }
            }
        }.take(maxTags.coerceAtLeast(0))

        val metaTags = metaTagCounts.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key.lowercase() })
            .take(maxTags.coerceAtLeast(0))
            .map { ComposeCollectionTagFacet(name = it.key, count = it.value, isUserTag = false) }

        val ratingDistribution = (1..10).map { score ->
            ComposeCollectionRatingBucket(rate = score, count = ratingCounts[score])
        }

        return ComposeCollectionFacets(
            totalCount = items.size,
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

    private fun matches(
        item: ComposeSubject,
        query: ComposeCollectionQuery,
        normalizedKeyword: String,
        requiredTags: Set<String>,
        requiredMetaTags: Set<String>,
    ): Boolean {
        if (query.subjectType != SubjectType.UNKNOWN && item.type != query.subjectType) return false
        if (query.collectionType != CollectionType.UNKNOWN && item.interest.type != query.collectionType) return false
        if (!query.includeNsfw && item.nsfw) return false
        if (!query.includePrivate && item.interest.isPrivate) return false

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
            true -> if (item.interest.comment.isBlank()) return false
            false -> if (item.interest.comment.isNotBlank()) return false
            null -> Unit
        }

        val airYear = item.resolveAirYear()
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
            val itemTags = buildSet {
                item.interest.tags.forEach { add(it.trim().lowercase()) }
                item.tags.forEach { add(it.name.trim().lowercase()) }
                item.metaTags.forEach { add(it.trim().lowercase()) }
            }
            if (!requiredTags.all { it in itemTags }) return false
        }

        if (requiredMetaTags.isNotEmpty()) {
            val itemMetaTags = item.metaTags.map { it.trim().lowercase() }.toSet()
            if (!requiredMetaTags.all { it in itemMetaTags }) return false
        }

        if (normalizedKeyword.isNotEmpty()) {
            return matchesKeyword(item, normalizedKeyword)
        }
        return true
    }

    private fun matchesKeyword(item: ComposeSubject, keyword: String): Boolean {
        if (item.nameCn.lowercase().contains(keyword)) return true
        if (item.name.lowercase().contains(keyword)) return true
        if (item.interest.comment.lowercase().contains(keyword)) return true
        if (item.interest.tags.any { it.lowercase().contains(keyword) }) return true
        if (item.tags.any { it.name.lowercase().contains(keyword) }) return true
        if (item.metaTags.any { it.lowercase().contains(keyword) }) return true
        if (item.info.lowercase().contains(keyword)) return true
        if (item.infoboxText().contains(keyword)) return true
        return false
    }

    private fun computeMatchScore(item: ComposeSubject, keyword: String): Int {
        val cn = item.nameCn.lowercase()
        val raw = item.name.lowercase()
        var score = 0
        when {
            cn == keyword || raw == keyword -> score += 100
            cn.startsWith(keyword) || raw.startsWith(keyword) -> score += 70
            cn.contains(keyword) || raw.contains(keyword) -> score += 50
        }
        if (item.interest.tags.any { it.lowercase() == keyword }) score += 40
        else if (item.interest.tags.any { it.lowercase().contains(keyword) }) score += 25

        if (item.interest.comment.lowercase().contains(keyword)) score += 20
        if (item.metaTags.any { it.lowercase().contains(keyword) }) score += 15
        if (item.tags.any { it.name.lowercase().contains(keyword) }) score += 12
        if (item.info.lowercase().contains(keyword)) score += 10
        if (item.infoboxText().contains(keyword)) score += 10
        return score
    }

    private fun buildComparator(
        @CollectionSortField sortField: String,
        @SortDirection direction: Int,
    ): Comparator<ScoredSubject> {
        val isAsc = direction == SortDirection.ASC
        return Comparator { a, b ->
            val primary = when (sortField) {
                CollectionSortField.RATE -> compareMissingLast(
                    aValue = a.item.interest.rate.takeIf { it > 0 },
                    bValue = b.item.interest.rate.takeIf { it > 0 },
                    ascending = isAsc,
                )

                CollectionSortField.SCORE -> compareMissingLast(
                    aValue = a.item.rating.score.takeIf { it > 0.0 },
                    bValue = b.item.rating.score.takeIf { it > 0.0 },
                    ascending = isAsc,
                )

                CollectionSortField.RANK -> compareMissingLast(
                    aValue = a.item.rating.rank.takeIf { it > 0 },
                    bValue = b.item.rating.rank.takeIf { it > 0 },
                    ascending = isAsc,
                )

                CollectionSortField.DATE -> compareMissingLast(
                    aValue = a.item.sortableAirDate().takeIf { it.isNotEmpty() },
                    bValue = b.item.sortableAirDate().takeIf { it.isNotEmpty() },
                    ascending = isAsc,
                )

                CollectionSortField.TITLE -> {
                    val cmp = a.item.displayName.lowercase().compareTo(b.item.displayName.lowercase())
                    if (isAsc) cmp else -cmp
                }

                CollectionSortField.PROGRESS -> {
                    val cmp = a.item.progressRatio().compareTo(b.item.progressRatio())
                    if (isAsc) cmp else -cmp
                }

                CollectionSortField.MATCH -> {
                    val cmp = a.matchScore.compareTo(b.matchScore)
                    if (isAsc) cmp else -cmp
                }

                else -> {
                    val cmp = a.item.interest.updatedAt.compareTo(b.item.interest.updatedAt)
                    if (isAsc) cmp else -cmp
                }
            }
            if (primary != 0) return@Comparator primary

            // 次级稳定排序：按更新时间降序，再按 ID 升序
            val updatedCmp = b.item.interest.updatedAt.compareTo(a.item.interest.updatedAt)
            if (updatedCmp != 0) updatedCmp else a.item.id.compareTo(b.item.id)
        }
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

    private fun ComposeSubject.sortableAirDate(): String {
        val raw = airtime.date.ifBlank { airDate }
        if (raw.isNotBlank()) return raw
        val year = resolveAirYear()
        if (year <= 0) return ""
        return "${year.toString().padStart(4, '0')}-${airtime.month.coerceAtLeast(0).toString().padStart(2, '0')}-00"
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

    private data class ScoredSubject(
        val item: ComposeSubject,
        val matchScore: Int,
    )
}
