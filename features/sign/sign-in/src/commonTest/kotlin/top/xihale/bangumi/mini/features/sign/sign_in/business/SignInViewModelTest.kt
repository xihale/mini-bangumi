package top.xihale.bangumi.mini.features.sign.sign_in.business

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import top.xihale.bangumi.mini.shared.data.model.request.bgm.LoginParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeAuthToken
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeLoginForm
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeLoginResult
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.repository.SignRepository
import top.xihale.bangumi.mini.shared.test.fixtures.StubUserRepository
import top.xihale.bangumi.mini.shared.test.fixtures.TestUserManagerFactory
import top.xihale.bangumi.mini.shared.test.fixtures.awaitCondition
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * 验证登录成功保存用户时仅通过 JSON 接口查询基础资料，不触发网页主页 HTML 抓取。
 */
class SignInViewModelTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun onSaveUserCallsFetchUserByUsernameAndNeverCallsFetchUserInfo() = runBlocking {
        val loginUser = ComposeUser(
            username = "alice",
            nickname = "Alice",
            formHash = "gh123",
        )
        val loginResult = ComposeLoginResult(
            success = true,
            composeUser = loginUser,
            message = "ok",
        )
        val signRepo = object : SignRepository {
            override suspend fun fetchLoginForm(): Result<ComposeLoginForm> = Result.success(
                ComposeLoginForm(
                    hasLogin = false,
                ),
            )

            override suspend fun fetchVerifyCodeImage(): Result<ByteArray> = Result.success(byteArrayOf())

            override suspend fun sendLogin(param: LoginParam): Result<ComposeLoginResult> = Result.success(loginResult)
        }

        val userRepository = RecordingSignInUserRepository(
            token = ComposeAuthToken(accessToken = "access-1", refreshToken = "refresh-1", userId = 99L),
            profile = ComposeUser(id = 99L, username = "alice", group = 10, sign = "hello bgm"),
        )
        val userManager = TestUserManagerFactory.create(userRepository = userRepository)
        val viewModel = SignInViewModel(
            signRepo = signRepo,
            userManager = userManager,
            userRepository = userRepository,
        )

        try {
            // Trigger container creation & refreshSync -> fetchLoginForm(hasLogin=true) -> onSaveUser
            viewModel.onEvent(SignInEvent.Action.OnSignIn)

            awaitCondition(pollMs = 20L) {
                userManager.isLogin && userManager.userInfo.id == 99L
            }

            assertEquals(listOf("alice"), userRepository.fetchUserByUsernameCalls)
            assertTrue(
                userRepository.fetchUserInfoCalls.isEmpty(),
                "SignInViewModel.onSaveUser must not call fetchUserInfo (GET user/{username} HTML)",
            )
            assertEquals(10, userManager.userInfo.group)
            assertEquals("hello bgm", userManager.userInfo.sign)
            assertEquals("access-1", userManager.userToken.accessToken)
        } finally {
            viewModel.container.cancel()
            userManager.cancel()
        }
    }

    private class RecordingSignInUserRepository(
        private val token: ComposeAuthToken,
        private val profile: ComposeUser,
    ) : StubUserRepository() {
        val fetchUserInfoCalls = mutableListOf<String>()
        val fetchUserByUsernameCalls = mutableListOf<String>()

        override suspend fun submitRequestToken(formHash: String): Result<ComposeAuthToken> = Result.success(token)

        override suspend fun fetchUserInfo(username: String): Result<ComposeUser> {
            fetchUserInfoCalls += username
            return Result.success(profile)
        }

        override suspend fun fetchUserByUsername(username: String): Result<ComposeUser> {
            fetchUserByUsernameCalls += username
            return Result.success(profile)
        }
    }
}
