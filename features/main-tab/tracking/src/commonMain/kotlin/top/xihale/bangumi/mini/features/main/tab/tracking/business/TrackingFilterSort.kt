package top.xihale.bangumi.mini.features.main.tab.tracking.business

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.toLocalDateTime
import top.xihale.bangumi.mini.shared.core.types.CollectionEpisodeType
import top.xihale.bangumi.mini.shared.core.types.EpisodeType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.settings.SettingTrackingSortMode
import top.xihale.bangumi.mini.shared.core.utils.formatDate
import top.xihale.bangumi.mini.shared.core.utils.formatMills
import top.xihale.bangumi.mini.shared.core.utils.isToday
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.data.model.response.bgm.home.ComposeHomeProgress
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * 判断单集是否已放送（含今日放送）。
 *
 * @param episode 剧集数据。
 * @param nowMillis 当前时间戳（毫秒）。
 * @param todayPrefix 今日日期前缀（`yyyy-MM-dd`）。
 */
internal fun isEpisodeAired(
    episode: ComposeEpisode,
    nowMillis: Long = Clock.System.now().toEpochMilliseconds(),
    todayPrefix: String = nowMillis.formatDate("yyyy-MM-dd"),
): Boolean {
    val airdate = episode.airdate.trim()
    if (airdate.isBlank()) return false
    if (airdate.startsWith(todayPrefix)) return true
    val airMillis = airdate.formatMills()
    return airMillis > 0L && airMillis <= nowMillis
}

/**
 * 提取用于进度统计的主线剧集列表；若条目没有标记正片类型则回退至全部剧集。
 *
 * @param episodes 条目全部剧集列表。
 */
internal fun selectMainEpisodes(episodes: List<ComposeEpisode>): List<ComposeEpisode> {
    val hasMainEps = episodes.any { it.episodeType == EpisodeType.TYPE_MAIN }
    return if (hasMainEps) {
        episodes.filter { it.episodeType == EpisodeType.TYPE_MAIN }
    } else {
        episodes
    }
}

/**
 * 计算条目当前已放送的主线剧集数量。
 *
 * @param episodes 条目剧集列表。
 * @param nowMillis 当前时间戳（毫秒）。
 * @param todayPrefix 今日日期前缀（`yyyy-MM-dd`）。
 */
internal fun countAiredMainEpisodes(
    episodes: List<ComposeEpisode>,
    nowMillis: Long = Clock.System.now().toEpochMilliseconds(),
    todayPrefix: String = nowMillis.formatDate("yyyy-MM-dd"),
): Int {
    if (episodes.isEmpty()) return 0
    return selectMainEpisodes(episodes).count { isEpisodeAired(it, nowMillis, todayPrefix) }
}

/**
 * 判断条目是否存在已放送但尚未标记为已看的主线剧集。
 *
 * @param item 追番进度条目。
 * @param nowMillis 当前时间戳（毫秒）。
 * @param todayPrefix 今日日期前缀（`yyyy-MM-dd`）。
 */
internal fun hasUnwatchedAiredEpisode(
    item: ComposeHomeProgress,
    nowMillis: Long = Clock.System.now().toEpochMilliseconds(),
    todayPrefix: String = nowMillis.formatDate("yyyy-MM-dd"),
): Boolean {
    if (item.eps.isEmpty()) return false
    return selectMainEpisodes(item.eps).any { ep ->
        ep.collection.status != CollectionEpisodeType.DONE && isEpisodeAired(ep, nowMillis, todayPrefix)
    }
}

/**
 * 判断指定分页是否展示并应用放送状态快捷筛选（全部、动画、三次元分页启用；书籍与游戏分页隐藏）。
 *
 * @param tabSubjectType 当前分页对应的条目类型。
 */
internal fun supportsBroadcastFilters(@SubjectType tabSubjectType: Int): Boolean =
    tabSubjectType == SubjectType.UNKNOWN ||
        tabSubjectType == SubjectType.ANIME ||
        tabSubjectType == SubjectType.REAL

private fun isEpisodicSubjectType(@SubjectType subjectType: Int): Boolean =
    subjectType == SubjectType.ANIME || subjectType == SubjectType.REAL

/**
 * 判断条目是否匹配当前内联筛选条件（中/原名忽略大小写匹配 + 全部/动画/三次元快捷筛选胶囊）。
 *
 * @param item 追番进度条目。
 * @param subjectType 当前分页对应的条目类型。
 * @param query 内联筛选关键词。
 * @param airingTodayOnly 是否仅看今日放送。
 * @param hasUnwatchedAiredOnly 是否仅看存在未看已播剧集的条目。
 * @param nowMillis 当前时间戳（毫秒）。
 * @param todayPrefix 今日日期前缀（`yyyy-MM-dd`）。
 */
internal fun matchesTrackingFilter(
    item: ComposeHomeProgress,
    @SubjectType subjectType: Int,
    query: String,
    airingTodayOnly: Boolean,
    hasUnwatchedAiredOnly: Boolean,
    nowMillis: Long = Clock.System.now().toEpochMilliseconds(),
    todayPrefix: String = nowMillis.formatDate("yyyy-MM-dd"),
): Boolean {
    val trimmedQuery = query.trim()
    if (trimmedQuery.isNotEmpty()) {
        val matchesCn = item.subject.nameCn.contains(trimmedQuery, ignoreCase = true)
        val matchesOriginal = item.subject.name.contains(trimmedQuery, ignoreCase = true)
        if (!matchesCn && !matchesOriginal) return false
    }
    if (supportsBroadcastFilters(subjectType)) {
        val isEpisodic = isEpisodicSubjectType(item.subject.type)
        if (airingTodayOnly && (!isEpisodic || !item.todayOnAir)) return false
        if (hasUnwatchedAiredOnly && (!isEpisodic || !hasUnwatchedAiredEpisode(item, nowMillis, todayPrefix))) return false
    }
    return true
}

/**
 * 按当前筛选条件过滤追番进度列表。
 *
 * @param items 当前分页的原始进度列表。
 * @param subjectType 当前分页对应的条目类型。
 * @param query 内联筛选关键词。
 * @param airingTodayOnly 是否仅看今日放送。
 * @param hasUnwatchedAiredOnly 是否仅看存在未看已播剧集的条目。
 * @param nowMillis 当前时间戳（毫秒）。
 * @param todayPrefix 今日日期前缀（`yyyy-MM-dd`）。
 */
internal fun filterTrackingItems(
    items: List<ComposeHomeProgress>,
    @SubjectType subjectType: Int,
    query: String,
    airingTodayOnly: Boolean,
    hasUnwatchedAiredOnly: Boolean,
    nowMillis: Long = Clock.System.now().toEpochMilliseconds(),
    todayPrefix: String = nowMillis.formatDate("yyyy-MM-dd"),
): SerializeList<ComposeHomeProgress> {
    val applyAirFilters = supportsBroadcastFilters(subjectType)
    if (query.isBlank() && (!applyAirFilters || (!airingTodayOnly && !hasUnwatchedAiredOnly))) {
        return items.toImmutableList()
    }
    return items.filter { item ->
        matchesTrackingFilter(
            item = item,
            subjectType = subjectType,
            query = query,
            airingTodayOnly = airingTodayOnly,
            hasUnwatchedAiredOnly = hasUnwatchedAiredOnly,
            nowMillis = nowMillis,
            todayPrefix = todayPrefix,
        )
    }.toImmutableList()
}

/**
 * 切换指定条目的置顶状态，保留其余条目的置顶先后顺序。
 *
 * @param currentPinnedIds 当前已置顶条目 ID 列表。
 * @param subjectId 要切换置顶状态的条目 ID。
 */
internal fun togglePinnedSubjectId(
    currentPinnedIds: List<Long>,
    subjectId: Long,
): SerializeList<Long> {
    val distinct = currentPinnedIds.distinct()
    return if (subjectId in distinct) {
        distinct.filterNot { it == subjectId }.toImmutableList()
    } else {
        (distinct + subjectId).toImmutableList()
    }
}

/**
 * 计算今日放送排序优先级（数值越小越靠前）。
 *
 * @param progress 追番进度条目。
 * @param todayPrefix 今日日期前缀（`yyyy-MM-dd`）。
 */
internal fun airingTodaySortPriority(
    progress: ComposeHomeProgress,
    todayPrefix: String,
): Int {
    if (!progress.todayOnAir) return 3
    val airingTodayEp = progress.eps.find { episode ->
        val airdate = episode.airdate
        if (airdate.isBlank()) {
            false
        } else if (airdate.startsWith(todayPrefix)) {
            true
        } else {
            airdate.length != todayPrefix.length && airdate.formatMills().isToday()
        }
    }
    return when {
        airingTodayEp != null && airingTodayEp.collection.status == CollectionEpisodeType.UNKNOWN -> 0
        airingTodayEp != null -> 1
        else -> 2
    }
}

/**
 * 计算条目当前已放送但尚未标记为已看的主线剧集数量。
 *
 * @param item 追番进度条目。
 * @param nowMillis 当前时间戳（毫秒）。
 * @param todayPrefix 今日日期前缀（`yyyy-MM-dd`）。
 */
internal fun countUnwatchedAiredMainEpisodes(
    item: ComposeHomeProgress,
    nowMillis: Long = Clock.System.now().toEpochMilliseconds(),
    todayPrefix: String = nowMillis.formatDate("yyyy-MM-dd"),
): Int {
    val eps = item.eps
    if (eps.isEmpty()) return 0
    val hasMainEps = eps.any { it.episodeType == EpisodeType.TYPE_MAIN }
    var count = 0
    for (i in eps.indices) {
        val ep = eps[i]
        if (hasMainEps && ep.episodeType != EpisodeType.TYPE_MAIN) continue
        if (ep.collection.status != CollectionEpisodeType.DONE && isEpisodeAired(ep, nowMillis, todayPrefix)) {
            count++
        }
    }
    return count
}

/**
 * 计算条目放送星期与今日星期的距离（0 表示今日，1 表示明日，依此类推；未知星期返回 [Int.MAX_VALUE]）。
 *
 * @param weekday 条目放送星期（1-7，其它值视为未知）。
 * @param todayWeekday 今日星期（1-7）。
 */
internal fun weekdayProximity(
    weekday: Int,
    todayWeekday: Int,
): Int {
    if (weekday !in 1..7 || todayWeekday !in 1..7) return Int.MAX_VALUE
    return (weekday - todayWeekday + 7) % 7
}

/**
 * 计算条目的有效排序评分：优先使用用户个人评分 [ComposeSubjectInterest.rate]（大于 0 时），
 * 否则回退至条目社区均分 [ComposeRating.score]。
 *
 * @param item 追番进度条目。
 */
internal fun effectiveTrackingRating(item: ComposeHomeProgress): Double {
    return if (item.interest.rate > 0) item.interest.rate.toDouble() else item.subject.rating.score
}

/**
 * 从毫秒时间戳推导 ISO 星期几（1 = 周一 .. 7 = 周日）。
 *
 * @param nowMillis 参考时间戳（毫秒）。
 */
internal fun isoWeekdayOf(nowMillis: Long): Int {
    return Instant.fromEpochMilliseconds(nowMillis)
        .toLocalDateTime(TimeZone.currentSystemDefault())
        .dayOfWeek
        .isoDayNumber
}

/**
 * 排序阶段使用的装饰条目，在排序前一次性预计算当前模式所需的排序键，避免比较器内重复扫描剧集、解析日期或分配字符串。
 *
 * @param item 原始追番进度条目。
 * @param subjectId 条目 ID。
 * @param pinIndex 置顶顺序索引，未置顶时为 [Int.MAX_VALUE]。
 * @param baseIndex 基准顺序索引，缺失时按排序模式取兜底极值。
 * @param intKey1 整型主键（`ON_AIR` 模式的今日放送优先级，或 `PROGRESS` 模式的未看已播正片数）。
 * @param intKey2 整型次键（`ON_AIR` 模式的放送星期距离）。
 * @param longKey 长整型主键（`RECENTLY_UPDATED` 模式的 `interest.updatedAt`）。
 * @param doubleKey1 浮点主键（`PROGRESS` 模式的 `percent`，或 `RATING` 模式的有效评分）。
 * @param doubleKey2 浮点次键（`RATING` 模式的条目社区均分）。
 * @param stringKey 字符串主键（`TITLE` 模式的小写展示标题）。
 */
private class TrackingSortEntry(
    val item: ComposeHomeProgress,
    val subjectId: Long,
    val pinIndex: Int,
    val baseIndex: Int,
    val intKey1: Int = 0,
    val intKey2: Int = 0,
    val longKey: Long = 0L,
    val doubleKey1: Double = 0.0,
    val doubleKey2: Double = 0.0,
    val stringKey: String = "",
)

/**
 * 比较两个装饰条目的基准顺序与条目 ID（升序）。
 *
 * @param a 左侧装饰条目。
 * @param b 右侧装饰条目。
 */
private fun compareBaseOrderAsc(a: TrackingSortEntry, b: TrackingSortEntry): Int {
    val baseCmp = a.baseIndex.compareTo(b.baseIndex)
    return if (baseCmp != 0) baseCmp else a.subjectId.compareTo(b.subjectId)
}

/**
 * 构建仅读取 [TrackingSortEntry] 预计算字段的比较器，不在比较阶段执行任何剧集扫描、日期解析或字符串分配。
 *
 * @param sortMode 排序模式，取值见 [SettingTrackingSortMode]。
 * @param trackingDesc 是否反转未置顶条目的排序方向。
 */
private fun buildTrackingEntryComparator(
    @SettingTrackingSortMode sortMode: Int,
    trackingDesc: Boolean,
): Comparator<TrackingSortEntry> = when (sortMode) {
    SettingTrackingSortMode.RECENTLY_UPDATED -> Comparator { a, b ->
        val pinCmp = a.pinIndex.compareTo(b.pinIndex)
        if (pinCmp != 0) return@Comparator pinCmp
        val keyCmp = if (trackingDesc) a.longKey.compareTo(b.longKey) else b.longKey.compareTo(a.longKey)
        if (keyCmp != 0) keyCmp else compareBaseOrderAsc(a, b)
    }

    SettingTrackingSortMode.PROGRESS -> Comparator { a, b ->
        val pinCmp = a.pinIndex.compareTo(b.pinIndex)
        if (pinCmp != 0) return@Comparator pinCmp
        val percentCmp = if (trackingDesc) {
            a.doubleKey1.compareTo(b.doubleKey1)
        } else {
            b.doubleKey1.compareTo(a.doubleKey1)
        }
        if (percentCmp != 0) return@Comparator percentCmp
        val unwatchedCmp = if (trackingDesc) {
            a.intKey1.compareTo(b.intKey1)
        } else {
            b.intKey1.compareTo(a.intKey1)
        }
        if (unwatchedCmp != 0) unwatchedCmp else compareBaseOrderAsc(a, b)
    }

    SettingTrackingSortMode.RATING -> Comparator { a, b ->
        val pinCmp = a.pinIndex.compareTo(b.pinIndex)
        if (pinCmp != 0) return@Comparator pinCmp
        val effectiveCmp = if (trackingDesc) {
            a.doubleKey1.compareTo(b.doubleKey1)
        } else {
            b.doubleKey1.compareTo(a.doubleKey1)
        }
        if (effectiveCmp != 0) return@Comparator effectiveCmp
        val scoreCmp = if (trackingDesc) {
            a.doubleKey2.compareTo(b.doubleKey2)
        } else {
            b.doubleKey2.compareTo(a.doubleKey2)
        }
        if (scoreCmp != 0) scoreCmp else compareBaseOrderAsc(a, b)
    }

    SettingTrackingSortMode.TITLE -> Comparator { a, b ->
        val pinCmp = a.pinIndex.compareTo(b.pinIndex)
        if (pinCmp != 0) return@Comparator pinCmp
        val titleCmp = if (trackingDesc) {
            b.stringKey.compareTo(a.stringKey)
        } else {
            a.stringKey.compareTo(b.stringKey)
        }
        if (titleCmp != 0) titleCmp else compareBaseOrderAsc(a, b)
    }

    else -> Comparator { a, b ->
        val pinCmp = a.pinIndex.compareTo(b.pinIndex)
        if (pinCmp != 0) return@Comparator pinCmp
        if (trackingDesc) {
            val priorityCmp = b.intKey1.compareTo(a.intKey1)
            if (priorityCmp != 0) return@Comparator priorityCmp
            val weekdayCmp = b.intKey2.compareTo(a.intKey2)
            if (weekdayCmp != 0) return@Comparator weekdayCmp
            val baseCmp = b.baseIndex.compareTo(a.baseIndex)
            if (baseCmp != 0) baseCmp else b.subjectId.compareTo(a.subjectId)
        } else {
            val priorityCmp = a.intKey1.compareTo(b.intKey1)
            if (priorityCmp != 0) return@Comparator priorityCmp
            val weekdayCmp = a.intKey2.compareTo(b.intKey2)
            if (weekdayCmp != 0) weekdayCmp else compareBaseOrderAsc(a, b)
        }
    }
}

/**
 * 使用 Schwartzian transform（装饰 -> 排序 -> 解包）对追番进度列表执行排序，
 * 仅计算当前 [sortMode] 所需的排序键且每个条目最多计算一次。
 *
 * @param items 待排序的追番进度列表。
 * @param pinnedIds 已置顶条目 ID 列表（按置顶顺序排列）。
 * @param baseIndexMap 基准顺序索引映射。
 * @param sortMode 排序模式，取值见 [SettingTrackingSortMode]。
 * @param trackingDesc 是否启用进度追踪倒序。
 * @param nowMillis 当前时间戳（毫秒）。
 * @param todayPrefix 今日日期前缀（`yyyy-MM-dd`）。
 * @param todayWeekday 今日星期（1-7）。
 */
private fun sortTrackingEntries(
    items: List<ComposeHomeProgress>,
    pinnedIds: List<Long>,
    baseIndexMap: Map<Long, Int>,
    @SettingTrackingSortMode sortMode: Int,
    trackingDesc: Boolean,
    nowMillis: Long,
    todayPrefix: String,
    todayWeekday: Int,
): ImmutableList<ComposeHomeProgress> {
    if (items.size <= 1) return items.toImmutableList()

    val pinIndexMap = pinnedIds.withIndex().associate { it.value to it.index }
    val isOnAirDesc = sortMode != SettingTrackingSortMode.RECENTLY_UPDATED &&
        sortMode != SettingTrackingSortMode.PROGRESS &&
        sortMode != SettingTrackingSortMode.RATING &&
        sortMode != SettingTrackingSortMode.TITLE &&
        trackingDesc
    val missingBaseIndex = if (isOnAirDesc) Int.MIN_VALUE else Int.MAX_VALUE

    val entries = when (sortMode) {
        SettingTrackingSortMode.RECENTLY_UPDATED -> items.map { item ->
            val id = item.subject.id
            TrackingSortEntry(
                item = item,
                subjectId = id,
                pinIndex = pinIndexMap[id] ?: Int.MAX_VALUE,
                baseIndex = baseIndexMap[id] ?: missingBaseIndex,
                longKey = item.interest.updatedAt,
            )
        }

        SettingTrackingSortMode.PROGRESS -> items.map { item ->
            val id = item.subject.id
            TrackingSortEntry(
                item = item,
                subjectId = id,
                pinIndex = pinIndexMap[id] ?: Int.MAX_VALUE,
                baseIndex = baseIndexMap[id] ?: missingBaseIndex,
                intKey1 = countUnwatchedAiredMainEpisodes(item, nowMillis, todayPrefix),
                doubleKey1 = item.percent,
            )
        }

        SettingTrackingSortMode.RATING -> items.map { item ->
            val id = item.subject.id
            TrackingSortEntry(
                item = item,
                subjectId = id,
                pinIndex = pinIndexMap[id] ?: Int.MAX_VALUE,
                baseIndex = baseIndexMap[id] ?: missingBaseIndex,
                doubleKey1 = effectiveTrackingRating(item),
                doubleKey2 = item.subject.rating.score,
            )
        }

        SettingTrackingSortMode.TITLE -> items.map { item ->
            val id = item.subject.id
            TrackingSortEntry(
                item = item,
                subjectId = id,
                pinIndex = pinIndexMap[id] ?: Int.MAX_VALUE,
                baseIndex = baseIndexMap[id] ?: missingBaseIndex,
                stringKey = item.subject.displayName.lowercase(),
            )
        }

        else -> items.map { item ->
            val id = item.subject.id
            TrackingSortEntry(
                item = item,
                subjectId = id,
                pinIndex = pinIndexMap[id] ?: Int.MAX_VALUE,
                baseIndex = baseIndexMap[id] ?: missingBaseIndex,
                intKey1 = airingTodaySortPriority(item, todayPrefix),
                intKey2 = weekdayProximity(item.subject.weekday, todayWeekday),
            )
        }
    }

    val comparator = buildTrackingEntryComparator(
        sortMode = sortMode,
        trackingDesc = trackingDesc,
    )
    return entries.sortedWith(comparator).map { it.item }.toImmutableList()
}

/**
 * 对全量追番进度列表执行排序：
 * 1. 置顶条目始终排在最前面，并严格遵循 [pinnedIds] 的置顶顺序；
 * 2. 未置顶条目按 [sortMode] 与 [trackingDesc] 在本地排序；
 * 3. 平局时按原始基准顺序与条目 ID 稳定决胜。
 *
 * @param rawProgresses 接口返回的原始进度列表。
 * @param pinnedIds 已置顶条目 ID 列表（按置顶顺序排列）。
 * @param trackingDesc 是否启用进度追踪倒序。
 * @param sortMode 排序模式，取值见 [SettingTrackingSortMode]。
 * @param nowMillis 当前时间戳（毫秒）。
 * @param todayPrefix 今日日期前缀（`yyyy-MM-dd`）。
 * @param todayWeekday 今日星期（1-7），默认由 [nowMillis] 推导。
 */
internal fun sortTrackingProgress(
    rawProgresses: List<ComposeHomeProgress>,
    pinnedIds: List<Long>,
    trackingDesc: Boolean,
    @SettingTrackingSortMode sortMode: Int = SettingTrackingSortMode.ON_AIR,
    nowMillis: Long = Clock.System.now().toEpochMilliseconds(),
    todayPrefix: String = nowMillis.formatDate("yyyy-MM-dd"),
    todayWeekday: Int = isoWeekdayOf(nowMillis),
): ImmutableList<ComposeHomeProgress> {
    if (rawProgresses.size <= 1) return rawProgresses.toImmutableList()
    val baseIndexMap = rawProgresses.withIndex().associate { it.value.subject.id to it.index }
    return sortTrackingEntries(
        items = rawProgresses,
        pinnedIds = pinnedIds,
        baseIndexMap = baseIndexMap,
        sortMode = sortMode,
        trackingDesc = trackingDesc,
        nowMillis = nowMillis,
        todayPrefix = todayPrefix,
        todayWeekday = todayWeekday,
    )
}

/**
 * 切换置顶状态时在本地即时重排当前列表：
 * 置顶条目按 [pinnedIds] 顺序排在最前，未置顶条目按 [sortMode]、[trackingDesc] 及基准顺序 [baseOrderIds] 排列。
 *
 * @param items 当前分页进度列表。
 * @param pinnedIds 更新后的置顶条目 ID 列表。
 * @param baseOrderIds 未置顶时的基准顺序 ID 列表。
 * @param sortMode 排序模式，取值见 [SettingTrackingSortMode]。
 * @param trackingDesc 是否启用进度追踪倒序。
 * @param nowMillis 当前时间戳（毫秒）。
 * @param todayPrefix 今日日期前缀（`yyyy-MM-dd`）。
 * @param todayWeekday 今日星期（1-7），默认由 [nowMillis] 推导。
 */
internal fun resortTrackingItemsForPinChange(
    items: List<ComposeHomeProgress>,
    pinnedIds: List<Long>,
    baseOrderIds: List<Long> = emptyList(),
    @SettingTrackingSortMode sortMode: Int = SettingTrackingSortMode.ON_AIR,
    trackingDesc: Boolean = false,
    nowMillis: Long = Clock.System.now().toEpochMilliseconds(),
    todayPrefix: String = nowMillis.formatDate("yyyy-MM-dd"),
    todayWeekday: Int = isoWeekdayOf(nowMillis),
): Pair<SerializeList<ComposeHomeProgress>, SerializeList<Long>> {
    if (items.size <= 1) {
        val sorted = items.toImmutableList()
        return sorted to sorted.map { it.subject.id }.toImmutableList()
    }
    val baseIndexMap = if (baseOrderIds.isNotEmpty()) {
        baseOrderIds.withIndex().associate { it.value to it.index }
    } else {
        items.withIndex().associate { it.value.subject.id to it.index }
    }
    val sorted = sortTrackingEntries(
        items = items,
        pinnedIds = pinnedIds,
        baseIndexMap = baseIndexMap,
        sortMode = sortMode,
        trackingDesc = trackingDesc,
        nowMillis = nowMillis,
        todayPrefix = todayPrefix,
        todayWeekday = todayWeekday,
    )
    val newOrder = sorted.map { it.subject.id }.toImmutableList()
    return sorted to newOrder
}
