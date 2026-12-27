package top.xihale.bangumi.mini.shared.data

import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.PrivacyAudience
import top.xihale.bangumi.mini.shared.core.types.ScoreStarType
import top.xihale.bangumi.mini.shared.core.types.WikiSubjectRevisionKey
import top.xihale.bangumi.mini.shared.core.utils.defaultJson
import top.xihale.bangumi.mini.shared.data.api.client.createApiKtorfit
import top.xihale.bangumi.mini.shared.data.api.next.createCollectionApi
import top.xihale.bangumi.mini.shared.data.api.next.createSearchApi
import top.xihale.bangumi.mini.shared.data.api.next.createGroupApi
import top.xihale.bangumi.mini.shared.data.api.next.createSubjectApi
import top.xihale.bangumi.mini.shared.data.api.next.createRelationshipApi
import top.xihale.bangumi.mini.shared.data.api.next.createTimelineApi
import top.xihale.bangumi.mini.shared.data.api.next.createUserApi
import top.xihale.bangumi.mini.shared.data.api.next.createWikiApi
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CreateGroupTopicRequest
import top.xihale.bangumi.mini.shared.data.model.request.bgm.UpdatePrivacyParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.UpdatePrivacySettings
import top.xihale.bangumi.mini.shared.data.model.request.bgm.wiki.PatchSubjectWikiParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.wiki.WikiSubjectPatch
import top.xihale.bangumi.mini.shared.data.model.request.bgm.wiki.WikiSubjectExpectedRevision
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectSearchBody
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.content.OutgoingContent
import io.ktor.http.contentType
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NextApiContractTest {
    @Test
    fun sendsPrivacyPatchWithoutReadOnlyFields(): Unit = runBlocking {
        val engine = MockEngine { request ->
            assertEquals(HttpMethod.Patch, request.method)
            assertEquals("/p1/privacy", request.url.encodedPath)
            val body = (request.body as OutgoingContent.ByteArrayContent).bytes().decodeToString()
            val json = defaultJson.parseToJsonElement(body).jsonObject
            assertEquals(setOf("settings"), json.keys)
            assertEquals(setOf("privateMessage"), json.getValue("settings").jsonObject.keys)
            respond(
                content = """{"settings":{},"preferences":{}}""",
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val client = createClient(engine)
        try {
            val api = createApiKtorfit(client, "https://next.bgm.tv/").createUserApi()
            api.patchPrivacy(UpdatePrivacyParam(settings = UpdatePrivacySettings(privateMessage = PrivacyAudience.FRIENDS)))
        } finally {
            client.close()
        }
    }

    @Test
    fun sendsWikiAndSearchRequestsWithCurrentWireNames(): Unit = runBlocking {
        val engine = MockEngine { request ->
            val body = (request.body as OutgoingContent.ByteArrayContent).bytes().decodeToString()
            val json = defaultJson.parseToJsonElement(body).jsonObject
            when (request.url.encodedPath) {
                "/p1/wiki/subjects/42" -> {
                    assertEquals(HttpMethod.Patch, request.method)
                    assertEquals(setOf("nsfw"), json.getValue("subject").jsonObject.keys)
                    assertEquals("false", json.getValue("subject").jsonObject.getValue("nsfw").toString())
                    assertEquals("null", json.getValue("expectedRevision").jsonObject.getValue("infobox").toString())
                    respond(content = "", headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
                }
                "/p1/search/subjects" -> {
                    assertEquals("2", request.url.parameters["offset"])
                    assertEquals("10", request.url.parameters["limit"])
                    val filter = json.getValue("filter").jsonObject
                    assertTrue("date" in filter)
                    assertTrue("metaTags" in filter)
                    assertFalse("air_date" in filter)
                    respond(
                        content = """{"data":[],"total":0}""",
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                }
                else -> error("未预期的请求：${request.url}")
            }
        }
        val client = createClient(engine)
        try {
            val ktorfit = createApiKtorfit(client, "https://next.bgm.tv/")
            ktorfit.createWikiApi().patchSubjectInfo(
                subjectID = 42,
                param = PatchSubjectWikiParam(
                    commitMessage = "更新",
                    subject = WikiSubjectPatch(nsfw = false),
                    expectedRevision = WikiSubjectExpectedRevision(
                        explicitNullFields = setOf(WikiSubjectRevisionKey.INFOBOX),
                    ),
                ),
            )
            ktorfit.createSearchApi().searchSubjects(
                body = SubjectSearchBody(
                    keyword = "动画",
                    filter = SubjectSearchBody.SubjectSearchFilter(
                        date = persistentListOf(">=2020-01-01"),
                        metaTags = persistentListOf("科幻"),
                    ),
                ),
                offset = 2,
                limit = 10,
            )
        } finally {
            client.close()
        }
    }

    @Test
    fun decodesFriendListAndCreatedTopicIds(): Unit = runBlocking {
        val engine = MockEngine { request ->
            val response = when (request.url.encodedPath) {
                "/p1/friendlist" -> """{"friendlist":[4294967296]}"""
                "/p1/groups/example/topics", "/p1/subjects/4294967296/topics" -> """{"id":4294967297}"""
                else -> error("未预期的请求：${request.url}")
            }
            respond(response, headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
        }
        val client = createClient(engine)
        try {
            val ktorfit = createApiKtorfit(client, "https://next.bgm.tv/")
            val request = CreateGroupTopicRequest("正文", "标题", "令牌")
            assertEquals(listOf(4294967296L), ktorfit.createRelationshipApi().getFriendlist().friendlist)
            assertEquals(4294967297L, ktorfit.createGroupApi().createGroupTopic("example", request).id)
            assertEquals(4294967297L, ktorfit.createSubjectApi().createSubjectTopic(4294967296L, request).id)
        } finally {
            client.close()
        }
    }

    @Test
    fun eventStreamUsesExecutableStatement() = runBlocking {
        val engine = MockEngine { request ->
            assertEquals("/p1/timeline/-/events", request.url.encodedPath)
            assertEquals("friends", request.url.parameters["mode"])
            respond(
                content = "data: {\"event\":\"connected\"}\n\n",
                headers = headersOf(HttpHeaders.ContentType, "text/event-stream"),
            )
        }
        val client = createClient(engine)
        try {
            val api = createApiKtorfit(client, "https://next.bgm.tv/").createTimelineApi()
            api.getTimelineEvents(mode = "friends").execute { response ->
                assertTrue(response.bodyAsText().contains("connected"))
            }
        } finally {
            client.close()
        }
    }

    @Test
    fun sendsCollectionClearPayloadExplicitlyAndOmitsNullFieldsOnPartialUpdate(): Unit = runBlocking {
        val capturedBodies = mutableListOf<String>()
        val engine = MockEngine { request ->
            assertEquals(HttpMethod.Put, request.method)
            assertEquals("/p1/collections/subjects/42", request.url.encodedPath)
            capturedBodies += (request.body as OutgoingContent.ByteArrayContent).bytes().decodeToString()
            respond(
                content = "",
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val client = createClient(engine)
        try {
            val api = createApiKtorfit(client, "https://next.bgm.tv/").createCollectionApi()

            // 显式清空评分、吐槽与标签
            api.updateSubjectCollection(
                subjectID = 42,
                param = CollectionSubjectParam(
                    type = CollectionType.WISH,
                    rate = ScoreStarType.TYPE_0,
                    comment = "",
                    isPrivate = false,
                    tags = persistentListOf(),
                ),
            )

            // 局部更新仅携带 type，其余 null 字段必须省略
            api.updateSubjectCollection(
                subjectID = 42,
                param = CollectionSubjectParam(type = CollectionType.DONE),
            )
        } finally {
            client.close()
        }

        assertEquals(2, capturedBodies.size)

        val clearJson = defaultJson.parseToJsonElement(capturedBodies[0]).jsonObject
        assertEquals(setOf("type", "rate", "comment", "private", "tags"), clearJson.keys)
        assertEquals(CollectionType.WISH, clearJson.getValue("type").jsonPrimitive.int)
        assertEquals(0, clearJson.getValue("rate").jsonPrimitive.int)
        assertEquals("", clearJson.getValue("comment").jsonPrimitive.content)
        assertEquals("false", clearJson.getValue("private").jsonPrimitive.content)
        assertTrue(clearJson.getValue("tags").jsonArray.isEmpty())
        assertFalse("progress" in clearJson)

        val partialJson = defaultJson.parseToJsonElement(capturedBodies[1]).jsonObject
        assertEquals(setOf("type"), partialJson.keys)
        assertEquals(CollectionType.DONE, partialJson.getValue("type").jsonPrimitive.int)
    }

    private fun createClient(engine: MockEngine): HttpClient = HttpClient(engine) {
        install(ContentNegotiation) {
            json(defaultJson)
        }
        defaultRequest {
            contentType(ContentType.Application.Json)
        }
    }
}
