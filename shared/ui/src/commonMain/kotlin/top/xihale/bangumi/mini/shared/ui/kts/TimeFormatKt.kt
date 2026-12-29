package top.xihale.bangumi.mini.shared.ui.kts

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import org.jetbrains.compose.resources.stringResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.time_days_ago
import top.xihale.bangumi.mini.core_resource.resources.time_hours_ago
import top.xihale.bangumi.mini.core_resource.resources.time_just_now
import top.xihale.bangumi.mini.core_resource.resources.time_minutes_ago
import top.xihale.bangumi.mini.core_resource.resources.time_months_ago
import top.xihale.bangumi.mini.core_resource.resources.time_seconds_ago
import top.xihale.bangumi.mini.core_resource.resources.time_years_ago
import top.xihale.bangumi.mini.shared.core.utils.RelativeTime
import top.xihale.bangumi.mini.shared.core.utils.toRelativeTime

/**
 * 将语言无关的 [RelativeTime] 分桶结果解析为当前语言环境的本地化相对时间文本。
 */
@Composable
fun RelativeTime.formatRelativeTime(): String = when (this) {
    RelativeTime.Empty -> ""
    RelativeTime.JustNow -> stringResource(Res.string.time_just_now)
    is RelativeTime.SecondsAgo -> stringResource(Res.string.time_seconds_ago, value)
    is RelativeTime.MinutesAgo -> stringResource(Res.string.time_minutes_ago, value)
    is RelativeTime.HoursAgo -> stringResource(Res.string.time_hours_ago, value)
    is RelativeTime.DaysAgo -> stringResource(Res.string.time_days_ago, value)
    is RelativeTime.MonthsAgo -> stringResource(Res.string.time_months_ago, value)
    is RelativeTime.YearsAgo -> stringResource(Res.string.time_years_ago, value)
    is RelativeTime.Date -> formatted
}

/**
 * 在组合中记忆时间戳对应的 [RelativeTime] 分桶结果，并解析为本地化相对时间文本。
 */
@Composable
fun Long.rememberRelativeTimeText(): String {
    val relativeTime = remember(this) { toRelativeTime() }
    return relativeTime.formatRelativeTime()
}
