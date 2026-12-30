package top.xihale.bangumi.mini.features.subject.detail.business

import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.subject_tab_blog
import top.xihale.bangumi.mini.core_resource.resources.subject_tab_recommendation
import top.xihale.bangumi.mini.core_resource.resources.subject_tab_topic
import top.xihale.bangumi.mini.shared.core.types.SubjectDetailTab
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * [SubjectDetailState] 标签页列表构建与排序测试。
 */
class SubjectDetailStateTabsTest {

    @Test
    fun allSubjectTypesIncludeTopicAndBlogTabsImmediatelyAfterRant() {
        val allTypes = listOf(
            SubjectType.UNKNOWN,
            SubjectType.BOOK,
            SubjectType.ANIME,
            SubjectType.MUSIC,
            SubjectType.GAME,
            SubjectType.REAL,
        )

        allTypes.forEach { subjectType ->
            val state = SubjectDetailState(
                id = 100L,
                subject = ComposeSubject(id = 100L, type = subjectType),
            )
            val tabs = state.buildTabs()
            val tabTypes = tabs.map { it.type }

            val rantIndex = tabTypes.indexOf(SubjectDetailTab.RANT)
            val topicIndex = tabTypes.indexOf(SubjectDetailTab.TOPIC)
            val blogIndex = tabTypes.indexOf(SubjectDetailTab.BLOG)
            val relatedIndex = tabTypes.indexOf(SubjectDetailTab.RELATED)
            val recommendationIndex = tabTypes.indexOf(SubjectDetailTab.RECOMMENDATION)

            assertTrue(rantIndex >= 0, "RANT tab missing for subjectType=$subjectType")
            assertEquals(rantIndex + 1, topicIndex, "TOPIC tab should follow RANT for subjectType=$subjectType")
            assertEquals(rantIndex + 2, blogIndex, "BLOG tab should follow TOPIC for subjectType=$subjectType")
            assertTrue(relatedIndex >= 0, "RELATED tab missing for subjectType=$subjectType")
            assertEquals(relatedIndex + 1, recommendationIndex, "RECOMMENDATION tab should follow RELATED for subjectType=$subjectType")
            assertEquals(Res.string.subject_tab_topic, tabs[topicIndex].label)
            assertEquals(Res.string.subject_tab_blog, tabs[blogIndex].label)
            assertEquals(Res.string.subject_tab_recommendation, tabs[recommendationIndex].label)
        }
    }

    @Test
    fun animeSubjectTabsMatchExpectedOrder() {
        val tabs = buildSubjectDetailTabs(SubjectType.ANIME)
        assertEquals(
            listOf(
                SubjectDetailTab.OVERVIEW,
                SubjectDetailTab.EPISODE,
                SubjectDetailTab.PREVIEW,
                SubjectDetailTab.RANT,
                SubjectDetailTab.TOPIC,
                SubjectDetailTab.BLOG,
                SubjectDetailTab.CHARACTER,
                SubjectDetailTab.PERSON,
                SubjectDetailTab.RELATED,
                SubjectDetailTab.RECOMMENDATION,
                SubjectDetailTab.INDEX,
                SubjectDetailTab.CHART,
            ),
            tabs.map { it.type },
        )
    }

    @Test
    fun bookAndGameSubjectTabsOmitEpisodeAndPreviewButKeepTopicAndBlog() {
        listOf(SubjectType.BOOK, SubjectType.GAME).forEach { subjectType ->
            val tabs = buildSubjectDetailTabs(subjectType)
            assertEquals(
                listOf(
                    SubjectDetailTab.OVERVIEW,
                    SubjectDetailTab.RANT,
                    SubjectDetailTab.TOPIC,
                    SubjectDetailTab.BLOG,
                    SubjectDetailTab.CHARACTER,
                    SubjectDetailTab.PERSON,
                    SubjectDetailTab.RELATED,
                    SubjectDetailTab.RECOMMENDATION,
                    SubjectDetailTab.INDEX,
                    SubjectDetailTab.CHART,
                ),
                tabs.map { it.type },
            )
        }
    }

    @Test
    fun deepLinkToTopicOrBlogResolvesNonNegativePageIndexBeforeSubjectLoads() {
        val tabs = buildSubjectDetailTabs(SubjectType.UNKNOWN)
        assertTrue(tabs.indexOfFirst { it.type == SubjectDetailTab.TOPIC } >= 0)
        assertTrue(tabs.indexOfFirst { it.type == SubjectDetailTab.BLOG } >= 0)
        assertTrue(tabs.indexOfFirst { it.type == SubjectDetailTab.RECOMMENDATION } >= 0)
    }
}
