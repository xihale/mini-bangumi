package top.xihale.bangumi.mini.features.preivew.gallery.business

import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.mvi.postToast
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.types.LoadingState
import top.xihale.bangumi.mini.shared.core.utils.toUiError
import top.xihale.bangumi.mini.shared.core.utils.onCompletion
import top.xihale.bangumi.mini.shared.data.repository.ChoreRepository
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import org.orbitmvi.orbit.syntax.Syntax

/**
 * [PreviewTextViewModel]
 *
 * @author why
 * @since 2025/1/12
 */
class PreviewTextViewModel(
    private val args: Screen.PreviewText,
    private val choreRepository: ChoreRepository,
) : BaseViewModel<PreviewTextState, PreviewTextSideEffect, PreviewTextEvent.Action>() {
    override fun initBaseState(): UiState<PreviewTextState> = initBaseLoadingState()

    override fun createInitialState() = PreviewTextState()

    override fun onEvent(event: PreviewTextEvent.Action) {
        when (event) {
            is PreviewTextEvent.Action.OnRefresh -> refresh(contentLoading = event.loading)
            is PreviewTextEvent.Action.OnToggleTranslate -> onToggleTranslate()
        }
    }

    private fun onToggleTranslate() = intent {
        if (state.data.showOrigin) {
            if (state.data.translateText.isBlank()) {
                reduceData { state.copy(loading = LoadingState.Loading) }
                choreRepository.translate(text = args.text, true)
                    .onCompletion { reduceData { state.copy(loading = LoadingState.NotLoading) } }
                    .onFailure { postToast { it.toUiError().resolve() } }
                    .onSuccess {
                        reduceData {
                            state.copy(translateText = it, showOrigin = false)
                        }
                    }
            } else {
                reduceData { state.copy(showOrigin = false) }
            }
        } else {
            reduceData { state.copy(showOrigin = true) }
        }
    }

    override suspend fun Syntax<UiState<PreviewTextState>, UiSideEffect<PreviewTextSideEffect>>.refreshSync() {
        reduceData { state.copy(originText = args.text) }
    }
}