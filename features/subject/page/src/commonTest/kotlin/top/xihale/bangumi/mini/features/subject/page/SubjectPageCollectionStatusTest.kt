package top.xihale.bangumi.mini.features.subject.page

import kotlinx.collections.immutable.persistentListOf
import top.xihale.bangumi.mini.features.subject.page.business.resolveDiscoveryCollectionSubjectType
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.SubjectSortBrowserType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.list.ListSubjectType
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.ListSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectBrowserBody
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectSearchBody
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectInterest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

/**
 * 发现页收藏状态类型解析与条目状态覆盖逻辑单元测试。
 */
class SubjectPageCollectionStatusTest {

    @Test
    fun resolveDiscoveryCollectionSubjectTypeHandlesBrowserSearchAndNonDiscovery() {
        val browserAnime = ListSubjectParam(
            type = ListSubjectType.BROWSER,
            browser = SubjectBrowserBody(
                subjectType = SubjectType.ANIME,
                sort = SubjectSortBrowserType.RANK,
            ),
        )
        assertEquals(SubjectType.ANIME, resolveDiscoveryCollectionSubjectType(browserAnime))

        val searchSingleType = ListSubjectParam(
            type = ListSubjectType.SEARCH,
            search = SubjectSearchBody(
                keyword = "eva",
                filter = SubjectSearchBody.SubjectSearchFilter(
                    type = persistentListOf(SubjectType.BOOK),
                ),
            ),
        )
        assertEquals(SubjectType.BOOK, resolveDiscoveryCollectionSubjectType(searchSingleType))

        val searchAllTypes = ListSubjectParam(
            type = ListSubjectType.SEARCH,
            search = SubjectSearchBody(
                keyword = "eva",
                filter = SubjectSearchBody.SubjectSearchFilter(type = null),
            ),
        )
        assertEquals(SubjectType.UNKNOWN, resolveDiscoveryCollectionSubjectType(searchAllTypes))

        val searchMultipleTypes = ListSubjectParam(
            type = ListSubjectType.SEARCH,
            search = SubjectSearchBody(
                keyword = "eva",
                filter = SubjectSearchBody.SubjectSearchFilter(
                    type = persistentListOf(SubjectType.ANIME, SubjectType.BOOK),
                ),
            ),
        )
        assertEquals(SubjectType.UNKNOWN, resolveDiscoveryCollectionSubjectType(searchMultipleTypes))

        val userCollection = ListSubjectParam(type = ListSubjectType.USER_COLLECTION)
        assertNull(resolveDiscoveryCollectionSubjectType(userCollection))

        val personWork = ListSubjectParam(type = ListSubjectType.PERSON_WORK)
        assertNull(resolveDiscoveryCollectionSubjectType(personWork))
    }

    @Test
    fun withResolvedCollectionStatusOverlaysLiveStatusAndClearsWhenUncollectedOrLoggedOut() {
        val rawSubject = ComposeSubject(
            id = 42L,
            type = SubjectType.ANIME,
            interest = ComposeSubjectInterest(type = CollectionType.UNKNOWN),
        )

        val hydrated = rawSubject.withResolvedCollectionStatus(
            collectionStatusMap = mapOf(42L to CollectionType.DOING),
            applyOverlay = true,
        )
        assertEquals(CollectionType.DOING, hydrated.interest.type)

        val clearedAfterLogout = hydrated.withResolvedCollectionStatus(
            collectionStatusMap = emptyMap(),
            applyOverlay = true,
        )
        assertEquals(CollectionType.UNKNOWN, clearedAfterLogout.interest.type)

        val unchangedWhenDisabled = hydrated.withResolvedCollectionStatus(
            collectionStatusMap = emptyMap(),
            applyOverlay = false,
        )
        assertSame(hydrated, unchangedWhenDisabled)
        assertEquals(CollectionType.DOING, unchangedWhenDisabled.interest.type)
    }
}
