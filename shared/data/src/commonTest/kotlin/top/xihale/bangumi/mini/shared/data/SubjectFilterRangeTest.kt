package top.xihale.bangumi.mini.shared.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectBrowserBody
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectFilterRange
import top.xihale.bangumi.mini.shared.core.types.SubjectSortBrowserType
import top.xihale.bangumi.mini.shared.core.types.SubjectType

/**
 * 连续区间筛选解析与格式化单元测试。
 */
class SubjectFilterRangeTest {

    @Test
    fun parseAndFormatYearRange() {
        assertEquals(1970..2027, SubjectFilterRange.parseYearRange(emptyList(), 1970, 2027))
        assertEquals(
            2020..2024,
            SubjectFilterRange.parseYearRange(listOf(">=2020-01-01", "<=2024-12-31"), 1970, 2027),
        )
        assertEquals(
            2022..2022,
            SubjectFilterRange.parseYearRange(listOf(">=2022-01-01", "<2023-01-01"), 1970, 2027),
        )
        assertNull(SubjectFilterRange.formatDateRangeTokens(1970, 2027, 1970, 2027))
        assertEquals(
            listOf(">=2018-01-01", "<=2025-12-31"),
            SubjectFilterRange.formatDateRangeTokens(2018, 2025, 1970, 2027)?.toList(),
        )
        assertEquals(
            listOf(">=2024-04-01", "<=2024-04-31"),
            SubjectFilterRange.formatDateRangeTokens(2024, 2024, 1970, 2027, month = 4)?.toList(),
        )
    }

    @Test
    fun parseAndFormatRatingRange() {
        assertEquals(0f..10f, SubjectFilterRange.parseRatingRange(emptyList()))
        assertEquals(7.5f..9.5f, SubjectFilterRange.parseRatingRange(listOf(">=7.5", "<=9.5")))
        assertNull(SubjectFilterRange.formatRatingRangeTokens(0f, 10f))
        assertEquals(listOf(">=8"), SubjectFilterRange.formatRatingRangeTokens(8f, 10f)?.toList())
        assertEquals(listOf(">=7.5", "<=9"), SubjectFilterRange.formatRatingRangeTokens(7.5f, 9f)?.toList())
    }

    @Test
    fun parseAndFormatRankRange() {
        val lastIdx = SubjectFilterRange.MAX_RANK_STOP_INDEX
        assertEquals(0..lastIdx, SubjectFilterRange.parseRankStopRange(emptyList()))
        assertNull(SubjectFilterRange.formatRankRangeTokens(0, lastIdx))
        val top500Idx = SubjectFilterRange.nearestRankStopIndex(500)
        assertEquals(listOf("<=500"), SubjectFilterRange.formatRankRangeTokens(0, top500Idx)?.toList())
        val top50Idx = SubjectFilterRange.nearestRankStopIndex(50)
        assertEquals(listOf(">=50", "<=500"), SubjectFilterRange.formatRankRangeTokens(top50Idx, top500Idx)?.toList())
    }

    @Test
    fun subjectBrowserBodyYearRangeRoutesToSearchApi() {
        val singleYear = SubjectBrowserBody(
            subjectType = SubjectType.ANIME,
            sort = SubjectSortBrowserType.RANK,
            year = 2024,
        )
        assertEquals(false, singleYear.requiresSearchApi())
        assertEquals(listOf(">=2024-01-01", "<2025-01-01"), singleYear.searchData()?.toList())

        val rangeYear = singleYear.copy(year = 2020, yearEnd = 2025)
        assertEquals(true, rangeYear.requiresSearchApi())
        assertEquals(listOf(">=2020-01-01", "<=2025-12-31"), rangeYear.searchData()?.toList())
    }
}
