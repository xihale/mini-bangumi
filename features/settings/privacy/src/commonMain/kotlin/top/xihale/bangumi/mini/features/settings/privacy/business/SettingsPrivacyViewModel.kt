package top.xihale.bangumi.mini.features.settings.privacy.business

import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_ok
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.mvi.postToast
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.mvi.reduceError
import top.xihale.bangumi.mini.shared.core.utils.toUiError
import top.xihale.bangumi.mini.shared.data.model.request.bgm.toPrivacyUpdate
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUserPrivacy
import top.xihale.bangumi.mini.shared.data.repository.UserRepository
import org.jetbrains.compose.resources.getString
import org.orbitmvi.orbit.syntax.Syntax

/**
 * [SettingsPrivacyViewModel]
 *
 * @author why
 * @since 2025/1/12
 */
class SettingsPrivacyViewModel(
    private val userRepository: UserRepository,
) : BaseViewModel<SettingsPrivacyState, SettingsPrivacySideEffect, SettingsPrivacyEvent.Action>() {

    override fun initBaseState(): UiState<SettingsPrivacyState> =
        initBaseLoadingState()

    override fun createInitialState() = SettingsPrivacyState()

    override suspend fun Syntax<UiState<SettingsPrivacyState>, UiSideEffect<SettingsPrivacySideEffect>>.refreshSync() {
        userRepository.fetchUserPrivacy()
            .onFailure { reduceError { it } }
            .onSuccess { privacy ->
                reduceData { state.copy(privacy = privacy) }
            }
    }

    override fun onEvent(event: SettingsPrivacyEvent.Action) {
        when (event) {
            is SettingsPrivacyEvent.Action.OnRefresh -> refresh(contentLoading = event.loading)
            is SettingsPrivacyEvent.Action.OnUpdatePrivacy -> onUpdatePrivacy(event.privacy)
        }
    }

    private fun onUpdatePrivacy(privacy: ComposeUserPrivacy) = intent {
        val previousPrivacy = state.data.privacy
        if (state.data.loading) return@intent
        val update = privacy.toPrivacyUpdate(previousPrivacy) ?: return@intent
        reduceData { state.copy(privacy = privacy, loading = true) }

        userRepository.submitUserPrivacy(update)
            .onFailure {
                reduceData { state.copy(privacy = previousPrivacy, loading = false) }
                postToast { it.toUiError().resolve() }
            }
            .onSuccess { updated ->
                reduceData { state.copy(privacy = updated, loading = false) }
                postToast { getString(Res.string.global_ok) }
            }
    }
}