package top.xihale.bangumi.mini.shared.core.utils

import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * [Long.toRelativeTime] 相对时间分桶阈值单元测试。
 */
class TimeKtTest {

    private val second = 1_000L
    private val minute = 60 * second
    private val hour = 60 * minute
    private val day = 24 * hour
    private val month = 30 * day
    private val year = 365 * day

    // 2026-06-15T12:00:00Z
    private val fixedNow = 1_781_524_800_000L

    @Test
    fun returnsEmptyForZeroOrNegativeTimestamp() {
        assertEquals(RelativeTime.Empty, 0L.toRelativeTime(now = fixedNow, timeZone = TimeZone.UTC))
        assertEquals(RelativeTime.Empty, (-1L).toRelativeTime(now = fixedNow, timeZone = TimeZone.UTC))
    }

    @Test
    fun returnsJustNowForFutureAndSubTenSecondDiffs() {
        assertEquals(RelativeTime.JustNow, (fixedNow + 5_000L).toRelativeTime(now = fixedNow, timeZone = TimeZone.UTC))
        assertEquals(RelativeTime.JustNow, fixedNow.toRelativeTime(now = fixedNow, timeZone = TimeZone.UTC))
        assertEquals(RelativeTime.JustNow, (fixedNow - 9_999L).toRelativeTime(now = fixedNow, timeZone = TimeZone.UTC))
    }

    @Test
    fun returnsSecondsAgoBetweenTenSecondsAndOneMinute() {
        assertEquals(
            RelativeTime.SecondsAgo(10L),
            (fixedNow - 10_000L).toRelativeTime(now = fixedNow, timeZone = TimeZone.UTC),
        )
        assertEquals(
            RelativeTime.SecondsAgo(59L),
            (fixedNow - (minute - 1L)).toRelativeTime(now = fixedNow, timeZone = TimeZone.UTC),
        )
    }

    @Test
    fun returnsMinutesAgoBetweenOneMinuteAndOneHour() {
        assertEquals(
            RelativeTime.MinutesAgo(1L),
            (fixedNow - minute).toRelativeTime(now = fixedNow, timeZone = TimeZone.UTC),
        )
        assertEquals(
            RelativeTime.MinutesAgo(59L),
            (fixedNow - (hour - 1L)).toRelativeTime(now = fixedNow, timeZone = TimeZone.UTC),
        )
    }

    @Test
    fun returnsHoursAgoBetweenOneHourAndOneDay() {
        assertEquals(
            RelativeTime.HoursAgo(1L),
            (fixedNow - hour).toRelativeTime(now = fixedNow, timeZone = TimeZone.UTC),
        )
        assertEquals(
            RelativeTime.HoursAgo(23L),
            (fixedNow - (day - 1L)).toRelativeTime(now = fixedNow, timeZone = TimeZone.UTC),
        )
    }

    @Test
    fun returnsDaysAgoBetweenOneDayAndThirtyDays() {
        assertEquals(
            RelativeTime.DaysAgo(1L),
            (fixedNow - day).toRelativeTime(now = fixedNow, timeZone = TimeZone.UTC),
        )
        assertEquals(
            RelativeTime.DaysAgo(29L),
            (fixedNow - (month - 1L)).toRelativeTime(now = fixedNow, timeZone = TimeZone.UTC),
        )
    }

    @Test
    fun returnsMonthsAgoBetweenThirtyDaysAndOneYear() {
        assertEquals(
            RelativeTime.MonthsAgo(1L),
            (fixedNow - month).toRelativeTime(now = fixedNow, timeZone = TimeZone.UTC),
        )
        assertEquals(
            RelativeTime.MonthsAgo(12L),
            (fixedNow - (year - 1L)).toRelativeTime(now = fixedNow, timeZone = TimeZone.UTC),
        )
    }

    @Test
    fun returnsYearsAgoBetweenOneYearAndTwoYears() {
        assertEquals(
            RelativeTime.YearsAgo(1L),
            (fixedNow - year).toRelativeTime(now = fixedNow, timeZone = TimeZone.UTC),
        )
        assertEquals(
            RelativeTime.YearsAgo(1L),
            (fixedNow - (2 * year - 1L)).toRelativeTime(now = fixedNow, timeZone = TimeZone.UTC),
        )
    }

    @Test
    fun returnsFormattedDateAtAndBeyondTwoYears() {
        val twoYearsAgo = fixedNow - 2 * year
        assertEquals(
            RelativeTime.Date(twoYearsAgo.formatDate("yyyy-MM-dd", TimeZone.UTC)),
            twoYearsAgo.toRelativeTime(now = fixedNow, timeZone = TimeZone.UTC),
        )
        // 2020-01-05T00:00:00Z
        val fixedOldTimestamp = 1_578_182_400_000L
        assertEquals(
            RelativeTime.Date("2020-01-05"),
            fixedOldTimestamp.toRelativeTime(now = fixedNow, timeZone = TimeZone.UTC),
        )
    }
}
