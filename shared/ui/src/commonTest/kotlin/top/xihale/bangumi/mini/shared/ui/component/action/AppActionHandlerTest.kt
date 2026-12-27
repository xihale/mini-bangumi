package top.xihale.bangumi.mini.shared.ui.component.action

import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.types.TopicType
import top.xihale.bangumi.mini.shared.libnative.component.EmptyActionHandler
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppActionHandlerTest {

    private fun createHandler(): Pair<AppActionHandler, MutableList<Screen>> {
        val navigated = mutableListOf<Screen>()
        val handler = AppActionHandler(EmptyActionHandler)
        handler.registerScreenRouter { navigated.add(it) }
        return handler to navigated
    }

    @Test
    fun webViewOnlyRoutesRespectJumpWebFalseAndStayInActiveWebView() {
        val (handler, navigated) = createHandler()
        val webOnlyLinks = listOf(
            "https://example.com/article",
            "https://bgm.tv/group/topic/new",
            "https://bgm.tv/rakuen/topiclist",
            "https://bgm.tv/blog/create",
            "https://bgm.tv/group/boring/members",
            "https://bgm.tv/subject/12345/ep",
        )

        webOnlyLinks.forEach { link ->
            assertFalse(
                handler.openBgmLink(link, jumpWeb = false),
                "Expected jumpWeb = false to keep $link inside the active WebView",
            )
        }
        assertEquals(emptyList(), navigated)
    }

    @Test
    fun webViewOnlyRoutesPushScreenWebWhenJumpWebTrue() {
        val (handler, navigated) = createHandler()
        val webOnlyLinks = listOf(
            "https://example.com/article",
            "https://bgm.tv/group/topic/new",
            "https://bgm.tv/rakuen/topiclist",
            "https://bgm.tv/blog/create",
            "https://bgm.tv/group/boring/members",
            "https://bgm.tv/subject/12345/ep",
        )

        webOnlyLinks.forEach { link ->
            assertTrue(
                handler.openBgmLink(link, jumpWeb = true),
                "Expected jumpWeb = true to open Screen.Web for $link",
            )
        }
        assertEquals<List<Screen>>(
            webOnlyLinks.map { Screen.Web(it) },
            navigated,
        )
    }

    @Test
    fun nativeBangumiRoutesAlwaysOpenNativeScreensRegardlessOfJumpWeb() {
        val cases = listOf(
            "https://bgm.tv/subject/12345" to Screen.SubjectDetail(12345L),
            "https://bgm.tv/character/678" to Screen.MonoDetail(678L, MonoType.CHARACTER),
            "https://bgm.tv/person/910" to Screen.MonoDetail(910L, MonoType.PERSON),
            "https://bgm.tv/user/sai" to Screen.UserDetail("sai"),
            "https://bgm.tv/index/42" to Screen.IndexDetail(42L),
            "https://bgm.tv/anime/tag/sci-fi" to Screen.TagDetail(),
            "https://bgm.tv/group/topic/100" to Screen.TopicDetail(100L, TopicType.TYPE_GROUP),
            "https://bgm.tv/subject/topic/200" to Screen.TopicDetail(200L, TopicType.TYPE_SUBJECT),
            "https://bgm.tv/ep/300" to Screen.EpisodeDetail(300L),
            "https://bgm.tv/subject/ep/301" to Screen.EpisodeDetail(301L),
            "https://bgm.tv/blog/400" to Screen.BlogDetail(400L),
            "https://bgm.tv/group/boring" to Screen.GroupDetail("boring"),
        )

        listOf(false, true).forEach { jumpWeb ->
            val (handler, navigated) = createHandler()
            cases.forEach { (link, _) ->
                assertTrue(
                    handler.openBgmLink(link, jumpWeb = jumpWeb),
                    "Expected native route for $link with jumpWeb = $jumpWeb",
                )
            }
            assertEquals(cases.map { it.second }, navigated)
        }
    }
}
