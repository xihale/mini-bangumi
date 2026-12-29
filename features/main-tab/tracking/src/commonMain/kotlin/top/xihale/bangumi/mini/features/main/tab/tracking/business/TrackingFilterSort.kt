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
    if (item.eps.isEmpty()) return 0
    return selectMainEpisodes(item.eps).count { ep ->
        ep.collection.status != CollectionEpisodeType.DONE && isEpisodeAired(ep, nowMillis, todayPrefix)
    }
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
 * 构建未置顶条目的排序比较器，所有排序键均直接取自本地 [ComposeHomeProgress] 字段。
 *
 * @param sortMode 排序模式，取值见 [SettingTrackingSortMode]。
 * @param trackingDesc 是否反转未置顶条目的排序方向。
 * @param baseIndexMap 条目基准顺序索引映射（用于 `ON_AIR` 兜底及各模式平局决胜）。
 * @param nowMillis 当前时间戳（毫秒）。
 * @param todayPrefix 今日日期前缀（`yyyy-MM-dd`）。
 * @param todayWeekday 今日星期（1-7）。
 */
private fun buildUnpinnedTrackingComparator(
    @SettingTrackingSortMode sortMode: Int,
    trackingDesc: Boolean,
    baseIndexMap: Map<Long, Int>,
    nowMillis: Long,
    todayPrefix: String,
    todayWeekday: Int,
): Comparator<ComposeHomeProgress> {
    val baseComparator = compareBy<ComposeHomeProgress>(
        { baseIndexMap[it.subject.id] ?: Int.MAX_VALUE },
        { it.subject.id },
    )

    return when (sortMode) {
        SettingTrackingSortMode.RECENTLY_UPDATED -> {
            val primary = if (trackingDesc) {
                compareBy<ComposeHomeProgress> { it.interest.updatedAt }
            } else {
                compareByDescending<ComposeHomeProgress> { it.interest.updatedAt }
            }
            primary.then(baseComparator)
        }

        SettingTrackingSortMode.PROGRESS -> {
            val primary = if (trackingDesc) {
                compareBy<ComposeHomeProgress>(
                    { it.percent },
                    { countUnwatchedAiredMainEpisodes(it, nowMillis, todayPrefix) },
                )
            } else {
                compareByDescending<ComposeHomeProgress> { it.percent }
                    .thenByDescending { countUnwatchedAiredMainEpisodes(it, nowMillis, todayPrefix) }
            }
            primary.then(baseComparator)
        }

        SettingTrackingSortMode.RATING -> {
            val primary = if (trackingDesc) {
                compareBy<ComposeHomeProgress>(
                    { effectiveTrackingRating(it) },
                    { it.subject.rating.score },
                )
            } else {
                compareByDescending<ComposeHomeProgress> { effectiveTrackingRating(it) }
                    .thenByDescending { it.subject.rating.score }
            }
            primary.then(baseComparator)
        }

        SettingTrackingSortMode.TITLE -> {
            val primary = if (trackingDesc) {
                compareByDescending<ComposeHomeProgress> { it.subject.displayName.lowercase() }
            } else {
                compareBy<ComposeHomeProgress> { it.subject.displayName.lowercase() }
            }
            primary.then(baseComparator)
        }

        else -> {
            if (trackingDesc) {
                compareByDescending<ComposeHomeProgress> { airingTodaySortPriority(it, todayPrefix) }
                    .thenByDescending { weekdayProximity(it.subject.weekday, todayWeekday) }
                    .thenByDescending { baseIndexMap[it.subject.id] ?: Int.MIN_VALUE }
                    .thenByDescending { it.subject.id }
            } else {
                compareBy<ComposeHomeProgress>(
                    { airingTodaySortPriority(it, todayPrefix) },
                    { weekdayProximity(it.subject.weekday, todayWeekday) },
                ).then(baseComparator)
            }
        }
    }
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
    val pinIndexMap = pinnedIds.withIndex().associate { it.value to it.index }
    val baseIndexMap = rawProgresses.withIndex().associate { it.value.subject.id to it.index }
    val unpinnedComparator = buildUnpinnedTrackingComparator(
        sortMode = sortMode,
        trackingDesc = trackingDesc,
        baseIndexMap = baseIndexMap,
        nowMillis = nowMillis,
        todayPrefix = todayPrefix,
        todayWeekday = todayWeekday,
    )
    return rawProgresses.sortedWith(
        compareBy<ComposeHomeProgress> { pinIndexMap[it.subject.id] ?: Int.MAX_VALUE }
            .then(unpinnedComparator)
    ).toImmutableList()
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
    val pinIndexMap = pinnedIds.withIndex().associate { it.value to it.index }
    val baseIndexMap = if (baseOrderIds.isNotEmpty()) {
        baseOrderIds.withIndex().associate { it.value to it.index }
    } else {
        items.withIndex().associate { it.value.subject.id to it.index }
    }
    val unpinnedComparator = buildUnpinnedTrackingComparator(
        sortMode = sortMode,
        trackingDesc = trackingDesc,
        baseIndexMap = baseIndexMap,
        nowMillis = nowMillis,
        todayPrefix = todayPrefix,
        todayWeekday = todayWeekday,
    )
    val sorted = items.sortedWith(
        compareBy<ComposeHomeProgress> { pinIndexMap[it.subject.id] ?: Int.MAX_VALUE }
            .then(unpinnedComparator)
    ).toImmutableList()
    val newOrder = sorted.map { it.subject.id }.toImmutableList()
    return sorted to newOrder
}
