package top.xihale.bangumi.mini.features.mono.page.business

import androidx.compose.runtime.Immutable
import top.xihale.bangumi.mini.shared.data.model.request.list.mono.ListMonoParam

/**
 * [MonoPageState]
 *
 * @author why
 * @since 2025/1/12
 */
@Immutable
data class MonoPageState(
    val param: ListMonoParam = ListMonoParam.Empty,
)
