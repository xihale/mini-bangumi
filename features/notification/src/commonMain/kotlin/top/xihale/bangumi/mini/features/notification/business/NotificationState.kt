package top.xihale.bangumi.mini.features.notification.business

import androidx.compose.runtime.Immutable
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeNotice
import kotlinx.collections.immutable.persistentListOf

/**
 * [NotificationState]
 *
 * @author why
 * @since 2025/1/12
 */
@Immutable
data class NotificationState(
    val pageUrl: String = "",
    val notifications: SerializeList<ComposeNotice> = persistentListOf(),
)
