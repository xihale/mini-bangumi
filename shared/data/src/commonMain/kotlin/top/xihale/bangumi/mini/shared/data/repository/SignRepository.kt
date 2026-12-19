package top.xihale.bangumi.mini.shared.data.repository

import top.xihale.bangumi.mini.shared.data.model.request.bgm.LoginParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeLoginForm
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeLoginResult

/**
 * [SignRepository]
 *
 * @author why
 * @since 2025/1/14
 */
interface SignRepository {
    suspend fun fetchOnlineCount(): Result<Int>

    suspend fun fetchLoginForm(): Result<ComposeLoginForm>

    suspend fun fetchVerifyCodeImage(): Result<ByteArray>

    suspend fun sendLogin(param: LoginParam): Result<ComposeLoginResult>
}