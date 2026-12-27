package top.xihale.bangumi.mini.shared.data.repository.impl

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.HttpTimeout
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * [probeHostReachable] 公开免鉴权连通性探测单元测试。
 */
class HostReachabilityProbeTest {

    @Test
    fun returnsTrueFor2xx3xxAnd4xxResponsesWithoutAuthHeaders() = runBlocking {
        val statuses = listOf(
            HttpStatusCode.OK,
            HttpStatusCode.Found,
            HttpStatusCode.Unauthorized,
            HttpStatusCode.Forbidden,
            HttpStatusCode.NotFound,
        )

        statuses.forEach { statusCode ->
            var capturedMethod: HttpMethod? = null
            var capturedAuthHeader: String? = "unexpected"
            val client = HttpClient(
                MockEngine { request ->
                    capturedMethod = request.method
                    capturedAuthHeader = request.headers[HttpHeaders.Authorization]
                    respond(content = "", status = statusCode)
                }
            ) {
                install(HttpTimeout)
            }

            try {
                val reachable = probeHostReachable(
                    httpClient = client,
                    hostUrl = "https://bgm.tv/",
                    timeoutMillis = 1_000L,
                )
                assertTrue(reachable, "HTTP ${statusCode.value} should be treated as reachable")
                assertEquals(HttpMethod.Head, capturedMethod)
                assertNull(capturedAuthHeader)
            } finally {
                client.close()
            }
        }
    }

    @Test
    fun returnsFalseOnConnectionOrDnsFailure() = runBlocking {
        val client = HttpClient(
            MockEngine {
                throw IllegalStateException("Unable to resolve host bgm.tv")
            }
        ) {
            install(HttpTimeout)
        }

        try {
            val reachable = probeHostReachable(
                httpClient = client,
                hostUrl = "https://bgm.tv/",
                timeoutMillis = 1_000L,
            )
            assertFalse(reachable)
        } finally {
            client.close()
        }
    }

    @Test
    fun returnsFalseOnTimeout() = runBlocking {
        val client = HttpClient(
            MockEngine {
                delay(500L)
                respond(content = "", status = HttpStatusCode.OK)
            }
        ) {
            install(HttpTimeout)
        }

        try {
            val reachable = probeHostReachable(
                httpClient = client,
                hostUrl = "https://bgm.tv/",
                timeoutMillis = 50L,
            )
            assertFalse(reachable)
        } finally {
            client.close()
        }
    }
}
