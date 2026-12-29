package top.xihale.bangumi.mini.shared.data.repository.impl

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.error_invalid_parameter
import top.xihale.bangumi.mini.core_resource.resources.user_pm_body_empty_error
import top.xihale.bangumi.mini.core_resource.resources.user_pm_form_hash_missing_error
import top.xihale.bangumi.mini.core_resource.resources.user_pm_subject_empty_error
import top.xihale.bangumi.mini.shared.core.exception.UiMessageException
import top.xihale.bangumi.mini.shared.core.utils.UiError
import top.xihale.bangumi.mini.shared.core.utils.defaultJson
import top.xihale.bangumi.mini.shared.data.api.client.createApiKtorfit
import top.xihale.bangumi.mini.shared.data.api.next.createRelationshipApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * [UserRepositoryImpl] 社交关系接口契约与新私信参数校验单元测试。
 */
class UserRepositorySocialActionsTest {

    @Test
    fun blankFormHashFailsFastWithoutInvokingSendMessage(): Unit = runBlocking {
        var sendCalled = false
        val result = UserRepositoryImpl.submitNewPrivateMessageInternal(
            formHash = "   ",
            receiverUsername = "target_user",
            title = "打个招呼",
            body = "你好",
            sendMessage = { _, _, _ ->
                sendCalled = true
                Result.success(Unit)
            },
        )

        assertTrue(result.isFailure)
        assertEquals(false, sendCalled)
        val exception = assertIs<UiMessageException>(result.exceptionOrNull())
        val error = assertIs<UiError.Resource>(exception.uiError)
        assertEquals(Res.string.user_pm_form_hash_missing_error, error.res)
    }

    @Test
    fun blankTitleBodyOrReceiverFailsFastBeforeNetworkCall(): Unit = runBlocking {
        var sendCalled = false
        val send: suspend (String, String, Map<String, String>) -> Result<Unit> = { _, _, _ ->
            sendCalled = true
            Result.success(Unit)
        }

        val blankTitle = UserRepositoryImpl.submitNewPrivateMessageInternal(
            formHash = "abc12345",
            receiverUsername = "target_user",
            title = " ",
            body = "正文",
            sendMessage = send,
        )
        val blankBody = UserRepositoryImpl.submitNewPrivateMessageInternal(
            formHash = "abc12345",
            receiverUsername = "target_user",
            title = "标题",
            body = "\n\t",
            sendMessage = send,
        )
        val blankReceiver = UserRepositoryImpl.submitNewPrivateMessageInternal(
            formHash = "abc12345",
            receiverUsername = "",
            title = "标题",
            body = "正文",
            sendMessage = send,
        )

        assertEquals(false, sendCalled)
        assertEquals(
            Res.string.user_pm_subject_empty_error,
            assertIs<UiError.Resource>(assertIs<UiMessageException>(blankTitle.exceptionOrNull()).uiError).res,
        )
        assertEquals(
            Res.string.user_pm_body_empty_error,
            assertIs<UiError.Resource>(assertIs<UiMessageException>(blankBody.exceptionOrNull()).uiError).res,
        )
        assertEquals(
            Res.string.error_invalid_parameter,
            assertIs<UiError.Resource>(assertIs<UiMessageException>(blankReceiver.exceptionOrNull()).uiError).res,
        )
    }

    @Test
    fun validNewPmBuildsExpectedFormFieldsAndTrimsWhitespace(): Unit = runBlocking {
        var capturedText: String? = null
        var capturedTopic: String? = null
        var capturedInputs: Map<String, String>? = null

        val result = UserRepositoryImpl.submitNewPrivateMessageInternal(
            formHash = "  a351f454  ",
            receiverUsername = "  alice  ",
            title = "  你好  ",
            body = "  很高兴认识你  ",
            sendMessage = { text, topic, inputs ->
                capturedText = text
                capturedTopic = topic
                capturedInputs = inputs
                Result.success(Unit)
            },
        )

        assertTrue(result.isSuccess)
        assertEquals("很高兴认识你", capturedText)
        assertEquals("你好", capturedTopic)
        assertEquals(
            mapOf(
                "formhash" to "a351f454",
                "msg_receivers" to "alice",
                "submit" to "发送",
            ),
            capturedInputs,
        )
    }

    @Test
    fun relationshipApiEndpointsMatchExpectedMethodsAndPayloads(): Unit = runBlocking {
        val requests = mutableListOf<Pair<HttpMethod, String>>()
        val engine = MockEngine { request ->
            requests += request.method to request.url.encodedPath
            when (request.method to request.url.encodedPath) {
                HttpMethod.Get to "/p1/friendlist" -> respond(
                    content = """{"friendlist":[101,202]}""",
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                )

                HttpMethod.Get to "/p1/blocklist" -> respond(
                    content = """{"blocklist":[303]}""",
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                )

                HttpMethod.Put to "/p1/friends/alice" -> respond(
                    content = """{"status":"ok","id":101}""",
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                )

                HttpMethod.Delete to "/p1/friends/alice" -> respond(
                    content = """{"status":"ok","id":101}""",
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                )

                HttpMethod.Put to "/p1/blocklist/alice" -> respond(
                    content = """{"blocklist":[303,101]}""",
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                )

                HttpMethod.Delete to "/p1/blocklist/alice" -> respond(
                    content = """{"blocklist":[303]}""",
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                )

                else -> error("未预期的请求：${request.method} ${request.url.encodedPath}")
            }
        }
        val client = HttpClient(engine) {
            install(ContentNegotiation) {
                json(defaultJson)
            }
            defaultRequest {
                contentType(ContentType.Application.Json)
            }
        }
        try {
            val api = createApiKtorfit(client, "https://next.bgm.tv/").createRelationshipApi()

            assertEquals(listOf(101L, 202L), api.getFriendlist().friendlist)
            assertEquals(listOf(303L), api.getBlocklist().blocklist)
            assertEquals("ok", api.addFriend("alice").status)
            assertEquals("ok", api.removeFriend("alice").status)
            assertEquals(listOf(303L, 101L), api.addUserToBlocklist("alice").blocklist)
            assertEquals(listOf(303L), api.removeUserFromBlocklist("alice").blocklist)

            assertEquals(
                listOf(
                    HttpMethod.Get to "/p1/friendlist",
                    HttpMethod.Get to "/p1/blocklist",
                    HttpMethod.Put to "/p1/friends/alice",
                    HttpMethod.Delete to "/p1/friends/alice",
                    HttpMethod.Put to "/p1/blocklist/alice",
                    HttpMethod.Delete to "/p1/blocklist/alice",
                ),
                requests,
            )
        } finally {
            client.close()
        }
    }
}
