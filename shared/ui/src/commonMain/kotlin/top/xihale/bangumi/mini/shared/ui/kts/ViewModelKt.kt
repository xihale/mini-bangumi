package top.xihale.bangumi.mini.shared.ui.kts

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.lifecycle.Lifecycle
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.ui.component.navigation.Navigator
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.popup.LocalPopupLoadingState
import top.xihale.bangumi.mini.shared.ui.component.popup.LocalPopupTipState
import top.xihale.bangumi.mini.shared.ui.component.popup.PopupLoadingState
import top.xihale.bangumi.mini.shared.ui.component.popup.PopupTipState
import org.koin.mp.KoinPlatform
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.compose.collectSideEffect

@Suppress("ComposableNaming")
@Composable
inline fun <STATE : Any, SIDE_EFFECT : Any> OrbitContainerHost<UiState<STATE>, UiState<STATE>, UiSideEffect<SIDE_EFFECT>>.collectBaseSideEffect(
    lifecycleState: Lifecycle.State = Lifecycle.State.STARTED,
    crossinline onToastEffect: suspend (PopupTipState, UiSideEffect.Toast<SIDE_EFFECT>) -> Unit,
    crossinline onLoadingEffect: suspend (PopupLoadingState, UiSideEffect.Loading<SIDE_EFFECT>) -> Unit,
    crossinline onRequireLoginEffect: suspend () -> Unit = {
        KoinPlatform.getKoin().get<Navigator>().navigate(Screen.SignIn)
    },
    crossinline sideEffect: (suspend (sideEffect: SIDE_EFFECT) -> Unit),
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val popupTipState = LocalPopupTipState.current
    val loadingState = LocalPopupLoadingState.current

    collectSideEffect(lifecycleState) {
        keyboardController?.hide()
        when (it) {
            is UiSideEffect.Loading -> onLoadingEffect(loadingState, it)
            is UiSideEffect.Toast -> onToastEffect(popupTipState, it)
            is UiSideEffect.RequireLogin -> onRequireLoginEffect()
            is UiSideEffect.Wrapped -> sideEffect(it.effect)
        }
    }
}

@Suppress("ComposableNaming")
@Composable
inline fun <STATE : Any, SIDE_EFFECT : Any> OrbitContainerHost<UiState<STATE>, UiState<STATE>, UiSideEffect<SIDE_EFFECT>>.collectBaseSideEffect(
    lifecycleState: Lifecycle.State = Lifecycle.State.STARTED,
    crossinline sideEffect: (suspend (sideEffect: SIDE_EFFECT) -> Unit),
) {
    collectBaseSideEffect(
        lifecycleState = lifecycleState,
        onToastEffect = { state, effect -> state.showToast(effect.message) },
        onLoadingEffect = { state, effect -> if (effect.isLoading) state.show() else state.dismiss() },
        sideEffect = sideEffect,
    )
}