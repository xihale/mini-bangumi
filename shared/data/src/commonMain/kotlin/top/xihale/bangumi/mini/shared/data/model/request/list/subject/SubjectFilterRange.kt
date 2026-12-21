package top.xihale.bangumi.mini.shared.data.model.request.list.subject

import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.persistentListOf
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 条目筛选连续区间解析与序列化工具。
 *
 * 统一服务于条目浏览（`SubjectBrowserBody`）与条目搜索（`SubjectSearchBody`），
 * 支持将双滑块区间双向转换为 Bangumi `POST p1/search/subjects` 的条件表达式。
 */
object SubjectFilterRange {
    /**
     * 浏览与搜索默认年份滑块下界。
     */
    const val DEFAULT_MIN_YEAR = 1970

    /**
     * 评分滑块下界。
     */
    const val MIN_RATING = 0f

    /**
     * 评分滑块上界。
     */
    const val MAX_RATING = 10f

    /**
     * 评分滑块步进（`0.5` 分一档）。
     */
    const val RATING_STEP = 0.5f

    /**
     * 评分滑块的总分段数（`10.0 / 0.5 = 20` 档，Compose `steps` 为中间刻度数）。
     */
    const val RATING_SLIDER_STEPS = 19

    /**
     * 排名滑块非线性刻度停靠点，避免 Top 100 / Top 500 被压缩在滑块最左侧极窄区间。
     */
    val RANK_STOPS: List<Int> = listOf(
        1, 10, 25, 50, 100, 150, 200, 300, 500, 750, 1000, 1500, 2000, 3000, 5000, 10000,
    )

    /**
     * 排名滑块停靠点最大下标。
     */
    val MAX_RANK_STOP_INDEX: Int
        get() = RANK_STOPS.lastIndex

    private val YearTokenRegex = Regex("""(>=|<=|>|<)?\s*(\d{4})""")
    private val NumberTokenRegex = Regex("""(>=|<=|>|<)?\s*(\d+(?:\.\d+)?)""")

    /**
     * 将日期表达式列表解析为年份闭区间。
     *
     * 支持 `>=2020-01-01`、`<=2024-12-31`、`<2025-01-01`、`>=2020`、`2020` 等常见形式；
     * 未限定时返回 `minYear..maxYear`。
     *
     * @param tokens 接口日期条件列表。
     * @param minYear 滑块最小年份。
     * @param maxYear 滑块最大年份。
     */
    fun parseYearRange(
        tokens: List<String>,
        minYear: Int,
        maxYear: Int,
    ): IntRange {
        if (tokens.isEmpty() || minYear >= maxYear) return minYear..maxYear
        var start = minYear
        var end = maxYear
        for (raw in tokens) {
            val trimmed = raw.trim()
            val match = YearTokenRegex.find(trimmed) ?: continue
            val op = match.groupValues[1]
            val parsedYear = match.groupValues[2].toIntOrNull() ?: continue
            when (op) {
                ">=" -> start = maxOf(start, parsedYear)
                ">" -> start = maxOf(start, parsedYear + 1)
                "<=" -> end = minOf(end, parsedYear)
                "<" -> {
                    val isJanFirst = trimmed.endsWith("-01-01")
                    end = minOf(end, if (isJanFirst) parsedYear - 1 else parsedYear)
                }
                else -> {
                    start = parsedYear
                    end = parsedYear
                }
            }
        }
        val clampedStart = start.coerceIn(minYear, maxYear)
        val clampedEnd = end.coerceIn(clampedStart, maxYear)
        return clampedStart..clampedEnd
    }

    /**
     * 将年份区间格式化为 `filter.date` 条件列表。
     *
     * 当选满全范围时返回 `null`（表示不限年份）。
     *
     * @param startYear 起始年份（含）。
     * @param endYear 结束年份（含）。
     * @param minYear 滑块最小年份。
     * @param maxYear 滑块最大年份。
     * @param month 仅当 `startYear == endYear` 时生效的可选月份（`1..12`）。
     */
    fun formatDateRangeTokens(
        startYear: Int,
        endYear: Int,
        minYear: Int,
        maxYear: Int,
        month: Int = 0,
    ): PersistentList<String>? {
        val safeStart = startYear.coerceIn(minYear, maxYear)
        val safeEnd = endYear.coerceIn(safeStart, maxYear)
        if (safeStart <= minYear && safeEnd >= maxYear) return null
        if (safeStart == safeEnd && month in 1..12) {
            val mm = month.toString().padStart(2, '0')
            return persistentListOf(">=$safeStart-$mm-01", "<=$safeStart-$mm-31")
        }
        return persistentListOf(">=$safeStart-01-01", "<=$safeEnd-12-31")
    }

    /**
     * 将评分条件列表解析为连续评分浮点区间（按 [RATING_STEP] 对齐）。
     *
     * @param tokens 接口评分条件列表，如 `[">=7.5", "<=9.5"]`。
     * @param minBound 评分下界，默认 [MIN_RATING]。
     * @param maxBound 评分上界，默认 [MAX_RATING]。
     */
    fun parseRatingRange(
        tokens: List<String>,
        minBound: Float = MIN_RATING,
        maxBound: Float = MAX_RATING,
    ): ClosedFloatingPointRange<Float> {
        if (tokens.isEmpty()) return minBound..maxBound
        var start = minBound
        var end = maxBound
        for (raw in tokens) {
            val match = NumberTokenRegex.find(raw.trim()) ?: continue
            val op = match.groupValues[1]
            val value = match.groupValues[2].toFloatOrNull() ?: continue
            when (op) {
                ">=", ">" -> start = maxOf(start, value)
                "<=", "<" -> end = minOf(end, value)
                else -> {
                    start = value
                    end = value
                }
            }
        }
        val snappedStart = snapToStep(start.coerceIn(minBound, maxBound), RATING_STEP)
        val snappedEnd = snapToStep(end.coerceIn(snappedStart, maxBound), RATING_STEP)
        return snappedStart..snappedEnd
    }

    /**
     * 将评分滑块区间格式化为 `filter.rating` 条件列表；选满全范围时返回 `null`。
     *
     * @param start 评分下限。
     * @param end 评分上限。
     * @param minBound 评分下界，默认 [MIN_RATING]。
     * @param maxBound 评分上界，默认 [MAX_RATING]。
     */
    fun formatRatingRangeTokens(
        start: Float,
        end: Float,
        minBound: Float = MIN_RATING,
        maxBound: Float = MAX_RATING,
    ): PersistentList<String>? {
        val safeStart = snapToStep(start.coerceIn(minBound, maxBound), RATING_STEP)
        val safeEnd = snapToStep(end.coerceIn(safeStart, maxBound), RATING_STEP)
        val hasMin = safeStart > minBound + 0.01f
        val hasMax = safeEnd < maxBound - 0.01f
        if (!hasMin && !hasMax) return null
        return buildList {
            if (hasMin) add(">=${formatScore(safeStart)}")
            if (hasMax) add("<=${formatScore(safeEnd)}")
        }.let { list ->
            when (list.size) {
                1 -> persistentListOf(list[0])
                2 -> persistentListOf(list[0], list[1])
                else -> null
            }
        }
    }

    /**
     * 将排名条件列表解析为 [RANK_STOPS] 对应的索引区间。
     *
     * @param tokens 接口排名条件列表，如 `[">=10", "<=500"]`。
     */
    fun parseRankStopRange(tokens: List<String>): IntRange {
        if (tokens.isEmpty()) return 0..MAX_RANK_STOP_INDEX
        var startRank = RANK_STOPS.first()
        var endRank = RANK_STOPS.last()
        for (raw in tokens) {
            val match = NumberTokenRegex.find(raw.trim()) ?: continue
            val op = match.groupValues[1]
            val value = match.groupValues[2].toFloatOrNull()?.roundToInt() ?: continue
            when (op) {
                ">=", ">" -> startRank = maxOf(startRank, value)
                "<=", "<" -> endRank = minOf(endRank, value)
                else -> {
                    startRank = value
                    endRank = value
                }
            }
        }
        val startIdx = nearestRankStopIndex(startRank)
        val endIdx = nearestRankStopIndex(endRank).coerceAtLeast(startIdx)
        return startIdx..endIdx
    }

    /**
     * 将排名停靠点索引区间格式化为 `filter.rank` 条件列表；选满全范围时返回 `null`。
     *
     * @param startIndex 起始停靠点索引。
     * @param endIndex 结束停靠点索引。
     */
    fun formatRankRangeTokens(
        startIndex: Int,
        endIndex: Int,
    ): PersistentList<String>? {
        val safeStart = startIndex.coerceIn(0, MAX_RANK_STOP_INDEX)
        val safeEnd = endIndex.coerceIn(safeStart, MAX_RANK_STOP_INDEX)
        val hasMin = safeStart > 0
        val hasMax = safeEnd < MAX_RANK_STOP_INDEX
        if (!hasMin && !hasMax) return null
        val startRank = RANK_STOPS[safeStart]
        val endRank = RANK_STOPS[safeEnd]
        return when {
            hasMin && hasMax -> persistentListOf(">=$startRank", "<=$endRank")
            hasMin -> persistentListOf(">=$startRank")
            else -> persistentListOf("<=$endRank")
        }
    }

    /**
     * 根据停靠点索引返回对应的排名数值。
     *
     * @param index 停靠点索引。
     */
    fun stopIndexToRank(index: Int): Int = RANK_STOPS[index.coerceIn(0, MAX_RANK_STOP_INDEX)]

    /**
     * 查找最接近指定排名的 [RANK_STOPS] 索引。
     *
     * @param rank 实际排名数值。
     */
    fun nearestRankStopIndex(rank: Int): Int {
        var bestIdx = 0
        var bestDiff = Int.MAX_VALUE
        for (i in RANK_STOPS.indices) {
            val diff = abs(RANK_STOPS[i] - rank)
            if (diff < bestDiff) {
                bestDiff = diff
                bestIdx = i
            }
        }
        return bestIdx
    }

    /**
     * 格式化评分数值（整数去掉 `.0`，半星保留一位小数）。
     *
     * @param score 评分数值。
     */
    fun formatScore(score: Float): String {
        val snapped = snapToStep(score, RATING_STEP)
        val intPart = snapped.roundToInt()
        return if (abs(snapped - intPart) < 0.05f) {
            intPart.toString()
        } else {
            val tenths = (snapped * 10f).roundToInt()
            "${tenths / 10}.${abs(tenths % 10)}"
        }
    }

    /**
     * 按指定步长四舍五入对齐。
     *
     * @param value 原始数值。
     * @param step 步长。
     */
    fun snapToStep(value: Float, step: Float): Float {
        if (step <= 0f) return value
        return (value / step).roundToInt() * step
    }
}
