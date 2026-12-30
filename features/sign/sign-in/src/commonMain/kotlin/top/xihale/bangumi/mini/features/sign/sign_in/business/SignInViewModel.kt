package top.xihale.bangumi.mini.features.sign.sign_in.business

import androidx.compose.ui.text.input.TextFieldValue
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.mvi.postEffect
import top.xihale.bangumi.mini.shared.core.mvi.postToast
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.types.LoadingState
import top.xihale.bangumi.mini.shared.core.utils.debugLog
import top.xihale.bangumi.mini.shared.core.utils.toUiError
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.request.bgm.LoginParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeLoginResult
import top.xihale.bangumi.mini.shared.data.repository.SignRepository
import top.xihale.bangumi.mini.shared.data.repository.UserRepository
import kotlinx.collections.immutable.toImmutableMap
import org.orbitmvi.orbit.syntax.Syntax

/**
 * [SignInViewModel]
 *
 * @author why
 * @since 2025/1/12
 */
class SignInViewModel(
    private val signRepo: SignRepository,
    private val userManager: UserManager,
    private val userRepository: UserRepository,
) : BaseViewModel<SignInState, SignInSideEffect, SignInEvent.Action>() {

    override fun createInitialState() = SignInState()

    override suspend fun Syntax<UiState<SignInState>, UiSideEffect<SignInSideEffect>>.refreshSync() {
        onRefreshVerifyCodeImage()
    }

    override fun onEvent(event: SignInEvent.Action) {
        when (event) {
            is SignInEvent.Action.OnEmailChange -> onEmailChange(event.email)
            is SignInEvent.Action.OnPasswordChange -> onPasswordChange(event.password)
            is SignInEvent.Action.OnCodeChange -> onCodeChange(event.code)
            is SignInEvent.Action.OnSignIn -> onSignIn()
            is SignInEvent.Action.OnRefreshVerifyCode -> onRefreshVerifyCodeImage()
            is SignInEvent.Action.OnReceiveTurnstileToken -> onReceiveTurnstileToken(event.token)
        }
    }

    private fun onReceiveTurnstileToken(token: String) = intent {
        reduceData { state.copy(turnstileToken = token) }
    }

    private fun onCodeChange(value: TextFieldValue) = intent {
        reduceData { state.copy(code = value) }
    }

    private fun onPasswordChange(value: TextFieldValue) = intent {
        reduceData { state.copy(password = value) }
    }

    private fun onEmailChange(value: TextFieldValue) = intent {
        reduceData { state.copy(email = value) }
    }

    private fun onRefreshVerifyCodeImage() = intent {
        reduceData {
            state.copy(
                codeState = LoadingState.Loading,
                codeImage = byteArrayOf(),
                code = TextFieldValue()
            )
        }

        // 拉取登录表单
        signRepo.fetchLoginForm()
            .onFailure {
                postToast { it.toUiError().resolve() }

                reduceData {
                    state.copy(
                        codeState = LoadingState.Error(it),
                        codeImage = byteArrayOf(),
                        code = TextFieldValue()
                    )
                }
            }
            .onSuccess { loginForm ->
                // 当前用户已经登录成功，无需再登录
                if (loginForm.hasLogin && loginForm.loginInfo != ComposeLoginResult.Empty && loginForm.loginInfo.success) {
                    reduceData { state.copy(codeState = LoadingState.NotLoading) }

                    onSaveUser(loginForm.loginInfo)
                } else {
                    signRepo.fetchVerifyCodeImage()
                        .onFailure {
                            reduceData {
                                state.copy(
                                    codeState = LoadingState.Error(it),
                                    codeImage = byteArrayOf(),
                                    code = TextFieldValue()
                                )
                            }
                        }
                        .onSuccess {
                            reduceData {
                                state.copy(
                                    codeState = LoadingState.NotLoading,
                                    codeImage = it,
                                    code = TextFieldValue(),
                                    otherForms = loginForm.forms.toImmutableMap()
                                )
                            }
                        }
                }
            }
    }

    private fun onSignIn() = intent {
        reduceData { state.copy(loggingRunning = true) }
        /*      userRepository.submitLogin(
                  NextWebLoginParam(
                      email = state.data.email.text,
                      password = state.data.password.text,
                      turnstileToken = state.data.turnstileToken
                  )
              ).map {
                  ComposeLoginResult(success = true, composeUser = it, message = "登录成功~")
              }*/

        signRepo.sendLogin(
            param = state.data.let {
                LoginParam(
                    email = it.email.text,
                    password = it.password.text,
                    code = it.code.text,
                    otherForms = it.otherForms
                )
            }
        ).onFailure {
            postToast { it.toUiError().resolve() }

            reduceData {
                state.copy(
                    loggingRunning = false,
                    loginResult = ComposeLoginResult.Empty,
                    code = TextFieldValue(),
                    codeImage = byteArrayOf()
                )
            }

            // 刷新验证码
            onRefreshVerifyCodeImage()
        }.onSuccess {
            // 登录成功保存用户
            if (it.success) onSaveUser(it) else {
                // 刷新验证码
                onRefreshVerifyCodeImage()

                // 登录失败了
                reduceData {
                    state.copy(
                        loggingRunning = false,
                        code = TextFieldValue(),
                        codeImage = byteArrayOf(),
                        loginResult = it
                    )
                }

                postEffect { SignInSideEffect.OnLoginResult(it) }
            }
        }
    }

    /**
     * 获取授权，保存用户信息
     */
    private fun onSaveUser(loginInfo: ComposeLoginResult) = intent {
        runCatching {
            val user = loginInfo.composeUser
            val token = userRepository.submitRequestToken(user.formHash).getOrThrow()
            val info = userRepository.fetchUserByUsername(user.username).getOrThrow()
            user.copy(id = info.id, group = info.group, sign = info.sign) to token
        }.onFailure {
            reduceData { state.copy(loggingRunning = false, loginResult = ComposeLoginResult.Empty) }
            postToast { it.toUiError().resolve() }
        }.onSuccess {
            val (userInfo, userToken) = it

            // 保存用户信息
            userManager.login(userInfo, userToken)

            reduceData { state.copy(loggingRunning = false, loginResult = loginInfo) }

            postEffect { SignInSideEffect.OnLoginResult(loginInfo) }

            debugLog { "登录用户: id=${userInfo.id}, username=${userInfo.username}, hasToken=${userToken.accessToken.isNotBlank()}" }
        }
    }
}