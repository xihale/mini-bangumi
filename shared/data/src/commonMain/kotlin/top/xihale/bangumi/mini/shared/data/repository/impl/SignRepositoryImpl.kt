package top.xihale.bangumi.mini.shared.data.repository.impl

import top.xihale.bangumi.mini.shared.core.utils.runResult
import top.xihale.bangumi.mini.shared.data.api.client.ApiClient
import top.xihale.bangumi.mini.shared.data.model.request.bgm.LoginParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeLoginForm
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeLoginResult
import top.xihale.bangumi.mini.shared.data.parser.SignParser
import top.xihale.bangumi.mini.shared.data.repository.SignRepository
import top.xihale.bangumi.mini.shared.libnative.System
import io.ktor.client.statement.bodyAsBytes

/**
 * [SignRepositoryImpl]
 *
 * @author why
 * @since 2025/1/14
 */
class SignRepositoryImpl(
    private val client: ApiClient,
    private val signParser: SignParser,
) : SignRepository {

    override suspend fun fetchOnlineCount(): Result<Int> = runResult {
        with(signParser) {
            client.bgmWebApi
                .fetchMain()
                .fetchMainConverted()
        }
    }

    override suspend fun fetchLoginForm(): Result<ComposeLoginForm> = runResult {
        with(signParser) {
            client.bgmWebApi
                .fetchLoginForm()
                .fetchLoginFormConverted(client.config.bgmHost)
        }
    }

    override suspend fun fetchVerifyCodeImage(): Result<ByteArray> = runResult {
        client.bgmWebApi
            .fetchVerifyCodeImage(mapOf(System.currentTimeMillis().toString() to ""))
            .bodyAsBytes()
    }

    override suspend fun sendLogin(param: LoginParam): Result<ComposeLoginResult> = runResult {
        val forms = param.otherForms.toMutableMap()
        forms["email"] = param.email
        forms["password"] = param.password
        forms["captcha_challenge_field"] = param.code

        with(signParser) {
            client.bgmWebApi
                .sendLogin(referer = client.config.bgmHost, param = forms)
                .sendLoginConverted()
        }
    }
}