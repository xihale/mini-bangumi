package top.xihale.bangumi.mini.features.main.tab.tracking.business

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import top.xihale.bangumi.mini.shared.core.types.CollectionEpisodeType
import top.xihale.bangumi.mini.shared.core.types.EpisodeType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.utils.formatDate
import top.xihale.bangumi.mini.shared.core.utils.formatMills
import top.xihale.bangumi.mini.shared.core.utils.isToday
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.data.model.response.bgm.home.ComposeHomeProgress
import kotlin.time.Clock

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
 * 判断条目是否匹配当前内联筛选条件（中/原名忽略大小写匹配 + 动画/三次元快捷筛选胶囊）。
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
    if (subjectType == SubjectType.ANIME || subjectType == SubjectType.REAL) {
        if (airingTodayOnly && !item.todayOnAir) return false
        if (hasUnwatchedAiredOnly && !hasUnwatchedAiredEpisode(item, nowMillis, todayPrefix)) return false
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
    val applyAirFilters = subjectType == SubjectType.ANIME || subjectType == SubjectType.REAL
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
 * 对全量追番进度列表执行排序：
 * 1. 置顶条目始终排在最前面，并严格遵循 [pinnedIds] 的置顶顺序；
 * 2. 未置顶条目按今日放送优先级排序；
 * 3. 同优先级内保持 [trackingDesc] 对应的原始/倒序顺序。
 *
 * @param rawProgresses 接口返回的原始进度列表。
 * @param pinnedIds 已置顶条目 ID 列表（按置顶顺序排列）。
 * @param trackingDesc 是否启用进度追踪倒序。
 * @param nowMillis 当前时间戳（毫秒）。
 * @param todayPrefix 今日日期前缀（`yyyy-MM-dd`）。
 */
internal fun sortTrackingProgress(
    rawProgresses: List<ComposeHomeProgress>,
    pinnedIds: List<Long>,
    trackingDesc: Boolean,
    nowMillis: Long = Clock.System.now().toEpochMilliseconds(),
    todayPrefix: String = nowMillis.formatDate("yyyy-MM-dd"),
): ImmutableList<ComposeHomeProgress> {
    val orderedBase = if (trackingDesc) rawProgresses.reversed() else rawProgresses
    val pinIndexMap = pinnedIds.withIndex().associate { it.value to it.index }
    return orderedBase.sortedWith(
        compareBy<ComposeHomeProgress>(
            { pinIndexMap[it.subject.id] ?: Int.MAX_VALUE },
            { airingTodaySortPriority(it, todayPrefix) },
        )
    ).toImmutableList()
}

/**
 * 切换置顶状态时在本地即时重排当前列表：
 * 置顶条目按 [pinnedIds] 顺序排在最前，未置顶条目按今日放送优先级及基础顺序 [baseOrderIds] 排列。
 *
 * @param items 当前分页进度列表。
 * @param pinnedIds 更新后的置顶条目 ID 列表。
 * @param baseOrderIds 未置顶时的基准顺序 ID 列表。
 * @param nowMillis 当前时间戳（毫秒）。
 * @param todayPrefix 今日日期前缀（`yyyy-MM-dd`）。
 */
internal fun resortTrackingItemsForPinChange(
    items: List<ComposeHomeProgress>,
    pinnedIds: List<Long>,
    baseOrderIds: List<Long> = emptyList(),
    nowMillis: Long = Clock.System.now().toEpochMilliseconds(),
    todayPrefix: String = nowMillis.formatDate("yyyy-MM-dd"),
): Pair<SerializeList<ComposeHomeProgress>, SerializeList<Long>> {
    val pinIndexMap = pinnedIds.withIndex().associate { it.value to it.index }
    val baseIndexMap = baseOrderIds.withIndex().associate { it.value to it.index }
    val sorted = items.sortedWith(
        compareBy<ComposeHomeProgress>(
            { pinIndexMap[it.subject.id] ?: Int.MAX_VALUE },
            { airingTodaySortPriority(it, todayPrefix) },
            { baseIndexMap[it.subject.id] ?: Int.MAX_VALUE },
        )
    ).toImmutableList()
    val newOrder = sorted.map { it.subject.id }.toImmutableList()
    return sorted to newOrder
}
