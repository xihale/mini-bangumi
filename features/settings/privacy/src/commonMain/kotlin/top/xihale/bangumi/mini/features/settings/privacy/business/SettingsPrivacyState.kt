package top.xihale.bangumi.mini.features.settings.privacy.business

import androidx.compose.runtime.Immutable
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUserPrivacy

/**
 * [SettingsPrivacyState]
 *
 * @author why
 * @since 2025/1/12
 */
@Immutable
data class SettingsPrivacyState(
    val privacy: ComposeUserPrivacy = ComposeUserPrivacy.Empty,
    val loading: Boolean = false,
)
