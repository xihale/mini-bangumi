package top.xihale.bangumi.mini.shared.data.api.client.plugin

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondOk
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AuthDouBanPluginTest {

    @Test
    fun generateSignProducesExpectedHmacSha1ForAsciiKey() {
        val (sig, ts) = generateSign(
            requestUrl = "https://frodo.douban.com/api/v2/search/suggestion",
            method = "get",
            key = "douban-secret-key",
            time = 1747492232_987L,
        )

        assertEquals("1747492232", ts)
        assertEquals("EwugsAu/miJvVl2VY0mr8t6Elf8=", sig)
    }

    @Test
    fun generateSignProducesExpectedHmacSha1ForNonAsciiKey() {
        val (sig, ts) = generateSign(
            requestUrl = "https://frodo.douban.com/api/v2/search/suggestion",
            method = "GET",
            key = "豆瓣密钥-αβγ-🔑",
            time = 1747492232_000L,
        )

        assertEquals("1747492232", ts)
        assertEquals("S3DxVEF3x9NuMyX1HsIA4zFgY38=", sig)
    }

    @Test
    fun authDouBanPluginSignsDouBanRequestsForAsciiAndNonAsciiKeys() = runTest {
        val testKeys = listOf(
            "douban-secret-key",
            "豆瓣密钥-αβγ-🔑",
        )

        for (signingKey in testKeys) {
            var capturedRequest: HttpRequestData? = null
            val client = HttpClient(
                MockEngine { request ->
                    capturedRequest = request
                    respondOk()
                },
            ) {
                install(AuthDouBanPlugin) {
                    agent = "DouBanTestAgent/1.0"
                    key = signingKey
                }
            }

            try {
                client.get("https://frodo.douban.com/api/v2/search/suggestion") {
                    header(HttpHeaders.Authorization, "Bearer should-be-removed")
                }

                val request = assertNotNull(capturedRequest)
                val ts = assertNotNull(request.url.parameters["_ts"])
                val sig = assertNotNull(request.url.parameters["_sig"])
                val tsSeconds = assertNotNull(ts.toLongOrNull())
                assertTrue(tsSeconds > 0L)

                val (expectedSig, expectedTs) = generateSign(
                    requestUrl = "https://frodo.douban.com/api/v2/search/suggestion",
                    method = "GET",
                    key = signingKey,
                    time = tsSeconds * 1000L,
                )
                assertEquals(expectedTs, ts)
                assertEquals(expectedSig, sig)
                assertEquals("DouBanTestAgent/1.0", request.headers[HttpHeaders.UserAgent])
                assertNull(request.headers[HttpHeaders.Authorization])
            } finally {
                client.close()
            }
        }
    }

    @Test
    fun authDouBanPluginLeavesNonDouBanRequestsUntouched() = runTest {
        var capturedRequest: HttpRequestData? = null
        val client = HttpClient(
            MockEngine { request ->
                capturedRequest = request
                respondOk()
            },
        ) {
            install(AuthDouBanPlugin) {
                agent = "DouBanTestAgent/1.0"
                key = "douban-secret-key"
            }
        }

        try {
            client.get("https://api.bgm.tv/v0/subjects/1") {
                header(HttpHeaders.Authorization, "Bearer keep-me")
            }

            val request = assertNotNull(capturedRequest)
            assertNull(request.url.parameters["_sig"])
            assertNull(request.url.parameters["_ts"])
            assertEquals("Bearer keep-me", request.headers[HttpHeaders.Authorization])
        } finally {
            client.close()
        }
    }
}
