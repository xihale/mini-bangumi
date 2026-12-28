package top.xihale.bangumi.mini.shared.data.repository.impl

import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.KSerializer
import top.xihale.bangumi.mini.shared.core.exception.ApiHttpException
import top.xihale.bangumi.mini.shared.core.types.settings.SettingUpdateChannel
import top.xihale.bangumi.mini.shared.data.api.ChoreApi
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeParade
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.model.response.chore.ComposeAppRelease
import top.xihale.bangumi.mini.shared.data.model.response.chore.ComposeBangumiStatus
import top.xihale.bangumi.mini.shared.data.repository.DatabaseRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * [fetchAppReleaseWithCooldown] 更新通道路由与 404 冷却期绕过单元测试。
 */
class AppReleaseRepositoryTest {

    @Test
    fun previewChannelQueriesReleasesListAndFiltersDrafts() = runBlocking {
        val db = InMemoryLongDatabaseRepository()
        val api = FakeChoreApi(
            releasesResult = {
                listOf(
                    ComposeAppRelease(
                        tagName = "v0.0.1-beta.1",
                        body = "versionCode: 2026120718",
                        isPreRelease = true,
                        isDraft = false,
                        publishedAt = "2026-12-21T00:00:00Z",
                    ),
                    ComposeAppRelease(
                        tagName = "v0.0.1-beta.2-draft",
                        body = "versionCode: 2026129999",
                        isPreRelease = true,
                        isDraft = true,
                        publishedAt = "2026-12-25T00:00:00Z",
                    ),
                    ComposeAppRelease(
                        tagName = "pre-release",
                        body = "versionCode: 2026122201",
                        isPreRelease = true,
                        isDraft = false,
                        publishedAt = "2026-12-22T00:00:00Z",
                    ),
                )
            },
        )

        val result = fetchAppReleaseWithCooldown(
            channel = SettingUpdateChannel.PREVIEW,
            forceRefresh = false,
            databaseRepository = db,
            nowProvider = { 1_000L },
            requestChoreApi = { block -> runCatching { api.block() } },
        )

        assertTrue(result.isSuccess)
        assertEquals("pre-release", result.getOrThrow().tagName)
        assertEquals(1, api.releasesCalls)
        assertEquals(0, api.latestCalls)
    }

    @Test
    fun notFoundCachesSixHourCooldownAndBlocksAutomaticCheck() = runBlocking {
        val db = InMemoryLongDatabaseRepository()
        var now = 10_000L
        val api = FakeChoreApi(
            latestResult = { throw ApiHttpException(code = HttpStatusCode.NotFound.value) },
        )

        val first = fetchAppReleaseWithCooldown(
            channel = SettingUpdateChannel.RELEASE,
            forceRefresh = false,
            databaseRepository = db,
            nowProvider = { now },
            requestChoreApi = { block -> runCatching { api.block() } },
        )
        assertTrue(first.isFailure)
        assertEquals(1, api.latestCalls)
        assertEquals(
            now + RELEASE_NOT_FOUND_COOLDOWN_MS,
            db.getLong("$RELEASE_NOT_FOUND_KEY_PREFIX${SettingUpdateChannel.RELEASE}", 0L),
        )

        now += 60_000L
        val second = fetchAppReleaseWithCooldown(
            channel = SettingUpdateChannel.RELEASE,
            forceRefresh = false,
            databaseRepository = db,
            nowProvider = { now },
            requestChoreApi = { block -> runCatching { api.block() } },
        )
        assertTrue(second.isFailure)
        assertIs<ApiHttpException>(second.exceptionOrNull())
        assertEquals(HttpStatusCode.NotFound.value, (second.exceptionOrNull() as ApiHttpException).code)
        // 冷却期内自动检查不应再次发起网络请求
        assertEquals(1, api.latestCalls)
    }

    @Test
    fun forceRefreshClearsAndBypassesActive404Cooldown() = runBlocking {
        val db = InMemoryLongDatabaseRepository()
        val cacheKey = "$RELEASE_NOT_FOUND_KEY_PREFIX${SettingUpdateChannel.RELEASE}"
        val now = 10_000L
        db.put(cacheKey, now + RELEASE_NOT_FOUND_COOLDOWN_MS)

        val expected = ComposeAppRelease(
            tagName = "v1.0.0",
            body = "versionCode: 2027010101",
            publishedAt = "2027-01-01T00:00:00Z",
        )
        val api = FakeChoreApi(
            latestResult = { expected },
        )

        val result = fetchAppReleaseWithCooldown(
            channel = SettingUpdateChannel.RELEASE,
            forceRefresh = true,
            databaseRepository = db,
            nowProvider = { now },
            requestChoreApi = { block -> runCatching { api.block() } },
        )

        assertTrue(result.isSuccess)
        assertEquals(expected, result.getOrThrow())
        assertEquals(1, api.latestCalls)
        assertEquals(0L, db.getLong(cacheKey, -1L))
    }

    @Test
    fun forceRefreshStillRecordsFreshCooldownWhenEndpointReturns404() = runBlocking {
        val db = InMemoryLongDatabaseRepository()
        val cacheKey = "$RELEASE_NOT_FOUND_KEY_PREFIX${SettingUpdateChannel.RELEASE}"
        val now = 50_000L
        db.put(cacheKey, now + 1_000L)

        val api = FakeChoreApi(
            latestResult = { throw ApiHttpException(code = HttpStatusCode.NotFound.value) },
        )

        val result = fetchAppReleaseWithCooldown(
            channel = SettingUpdateChannel.RELEASE,
            forceRefresh = true,
            databaseRepository = db,
            nowProvider = { now },
            requestChoreApi = { block -> runCatching { api.block() } },
        )

        assertTrue(result.isFailure)
        assertEquals(1, api.latestCalls)
        assertEquals(now + RELEASE_NOT_FOUND_COOLDOWN_MS, db.getLong(cacheKey, 0L))
    }

    private class FakeChoreApi(
        private val latestResult: suspend () -> ComposeAppRelease = { error("Unused") },
        private val releasesResult: suspend () -> List<ComposeAppRelease> = { error("Unused") },
    ) : ChoreApi {
        var latestCalls = 0
        var releasesCalls = 0

        override suspend fun fetchBangumiStatus(): ComposeBangumiStatus = error("Unused")

        override suspend fun fetchLatestAppRelease(): ComposeAppRelease {
            latestCalls += 1
            return latestResult()
        }

        override suspend fun fetchPreReleaseAppRelease(): ComposeAppRelease = error("Unused")

        override suspend fun fetchAppReleases(): List<ComposeAppRelease> {
            releasesCalls += 1
            return releasesResult()
        }

        override suspend fun fetchSubjectParade(subjectId: Long): ComposeParade = error("Unused")
    }

    private class InMemoryLongDatabaseRepository : DatabaseRepository {
        private val longs = mutableMapOf<String, Long>()

        override suspend fun fetchCurrentUser(): ComposeUser = ComposeUser.Empty
        override suspend fun sendSaveUser(composeUser: ComposeUser) = Unit
        override suspend fun getString(key: String, default: String): String = default
        override suspend fun getBoolean(key: String, default: Boolean): Boolean = default
        override suspend fun getLong(key: String, default: Long): Long = longs[key] ?: default
        override suspend fun getShort(key: String, default: Short): Short = default
        override suspend fun getInt(key: String, default: Int): Int = default
        override suspend fun getFloat(key: String, default: Float): Float = default
        override suspend fun <T> get(key: String, default: T, deserializable: KSerializer<T>): T = default
        override suspend fun put(key: String, value: String) = Unit
        override suspend fun put(key: String, value: Boolean) = Unit
        override suspend fun put(key: String, value: Long) {
            longs[key] = value
        }

        override suspend fun put(key: String, value: Short) = Unit
        override suspend fun put(key: String, value: Int) = Unit
        override suspend fun put(key: String, value: Float) = Unit
        override suspend fun <T> put(key: String, data: T, serializable: KSerializer<T>) = Unit
        override suspend fun clearSubjectPreviewMappings() = Unit
        override suspend fun deleteExpiredSerializable(expireBeforeMs: Long) = Unit
        override suspend fun querySearchHistory(): List<String> = emptyList()
        override suspend fun saveSearchHistory(keyword: String, timestamp: Long) = Unit
        override suspend fun deleteSearchHistory(keyword: String) = Unit
        override suspend fun clearSearchHistory() = Unit
    }
}
