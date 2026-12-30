package top.xihale.bangumi.mini.shared.ui.component.action

import kotlinx.collections.immutable.persistentListOf
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.types.ProfileMenu
import top.xihale.bangumi.mini.shared.core.types.SubjectDetailTab
import top.xihale.bangumi.mini.shared.core.types.SubjectSortBrowserType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.TopicType
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectBrowserBody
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

    private fun expectedTagBrowser(
        @SubjectType subjectType: Int,
        tag: String,
    ): Screen.SubjectBrowser = Screen.SubjectBrowser(
        body = SubjectBrowserBody(
            subjectType = subjectType,
            sort = SubjectSortBrowserType.COLLECTS,
            tags = persistentListOf(tag),
        )
    )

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
            "https://bgm.tv/rakuen",
            "https://bgm.tv/calendar",
            "https://bgm.tv/pm",
            "https://bgm.tv/wiki",
            "https://bgm.tv/character/678/collections",
            "https://bgm.tv/index/42/comments",
            "https://bgm.tv/user/sai/collections",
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
            "https://bgm.tv/rakuen",
            "https://bgm.tv/calendar",
            "https://bgm.tv/pm",
            "https://bgm.tv/wiki",
            "https://bgm.tv/character/678/collections",
            "https://bgm.tv/index/42/comments",
            "https://bgm.tv/user/sai/collections",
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
            "https://bangumi.tv/subject/12345/?from=test#top" to Screen.SubjectDetail(12345L),
            "https://chii.in/character/678" to Screen.MonoDetail(678L, MonoType.CHARACTER),
            "https://bgm.tv/person/910" to Screen.MonoDetail(910L, MonoType.PERSON),
            "https://bgm.tv/user/sai" to Screen.UserDetail("sai"),
            "https://bgm.tv/index/42" to Screen.IndexDetail(42L),
            "https://bgm.tv/anime/tag/sci-fi" to expectedTagBrowser(SubjectType.ANIME, "sci-fi"),
            "https://bgm.tv/group/topic/100" to Screen.TopicDetail(100L, TopicType.TYPE_GROUP),
            "https://bgm.tv/subject/topic/200" to Screen.TopicDetail(200L, TopicType.TYPE_SUBJECT),
            "https://bgm.tv/ep/300" to Screen.EpisodeDetail(300L),
            "https://bgm.tv/subject/ep/301" to Screen.EpisodeDetail(301L),
            "https://bgm.tv/blog/400" to Screen.BlogDetail(400L),
            "https://bgm.tv/group/boring" to Screen.GroupDetail("boring"),
            "/subject/12345" to Screen.SubjectDetail(12345L),
            "user/sai" to Screen.UserDetail("sai"),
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

    @Test
    fun supportedSubjectAndUserSubPathsOpenMatchingNativeTabs() {
        val cases = listOf(
            "https://bgm.tv/subject/12345/characters" to Screen.SubjectDetail(12345L, SubjectDetailTab.CHARACTER),
            "https://bgm.tv/subject/12345/persons" to Screen.SubjectDetail(12345L, SubjectDetailTab.PERSON),
            "https://bgm.tv/subject/12345/reviews" to Screen.SubjectDetail(12345L, SubjectDetailTab.BLOG),
            "https://bgm.tv/subject/12345/board" to Screen.SubjectDetail(12345L, SubjectDetailTab.TOPIC),
            "https://bgm.tv/subject/12345/comments" to Screen.SubjectDetail(12345L, SubjectDetailTab.RANT),
            "https://bgm.tv/subject/12345/index" to Screen.SubjectDetail(12345L, SubjectDetailTab.INDEX),
            "https://bgm.tv/subject/12345/stats" to Screen.SubjectDetail(12345L, SubjectDetailTab.CHART),
            "/user/sai/timeline" to Screen.UserDetail("sai", ProfileMenu.TIMELINE),
            "https://bgm.tv/user/sai/friends" to Screen.UserDetail("sai", ProfileMenu.FRIEND),
        )

        listOf(false, true).forEach { jumpWeb ->
            val (handler, navigated) = createHandler()
            cases.forEach { (link, _) ->
                assertTrue(
                    handler.openBgmLink(link, jumpWeb = jumpWeb),
                    "Expected native sub-path route for $link with jumpWeb = $jumpWeb",
                )
            }
            assertEquals(cases.map { it.second }, navigated)
        }
    }

    @Test
    fun tagRoutesParseSubjectTypeAndDecodedTagWithoutHijackingTagSubstrings() {
        val cases = listOf(
            "https://bgm.tv/anime/tag" to Screen.TagDetail(SubjectType.ANIME),
            "https://bgm.tv/book/tag" to Screen.TagDetail(SubjectType.BOOK),
            "https://bgm.tv/music/tag" to Screen.TagDetail(SubjectType.MUSIC),
            "https://bgm.tv/game/tag" to Screen.TagDetail(SubjectType.GAME),
            "https://bgm.tv/real/tag" to Screen.TagDetail(SubjectType.REAL),
            "https://bgm.tv/book/tag/mystery" to expectedTagBrowser(SubjectType.BOOK, "mystery"),
            "https://bgm.tv/music/tag/ost" to expectedTagBrowser(SubjectType.MUSIC, "ost"),
            "https://bgm.tv/game/tag/rpg" to expectedTagBrowser(SubjectType.GAME, "rpg"),
            "https://bgm.tv/real/tag/drama" to expectedTagBrowser(SubjectType.REAL, "drama"),
            "https://bgm.tv/anime/tag/%E7%A7%91%E5%B9%BB" to expectedTagBrowser(SubjectType.ANIME, "科幻"),
            "https://bgm.tv/anime/tag/sci%20fi" to expectedTagBrowser(SubjectType.ANIME, "sci fi"),
            "https://bgm.tv/user/vintage" to Screen.UserDetail("vintage"),
            "https://bgm.tv/group/stag" to Screen.GroupDetail("stag"),
            "https://bgm.tv/user/tagger/timeline" to Screen.UserDetail("tagger", ProfileMenu.TIMELINE),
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

    @Test
    fun invalidOrNonPositiveEntityIdsFallBackToOpenWebIfAllowed() {
        val invalidIdLinks = listOf(
            "https://bgm.tv/subject/0",
            "https://bgm.tv/subject/-5",
            "https://bgm.tv/subject/abc",
            "https://bgm.tv/subject/0/characters",
            "https://bgm.tv/character/0",
            "https://bgm.tv/character/new",
            "https://bgm.tv/person/0",
            "https://bgm.tv/index/0",
            "https://bgm.tv/index/foo",
            "https://bgm.tv/ep/0",
            "https://bgm.tv/subject/ep/abc",
            "https://bgm.tv/blog/0",
            "https://bgm.tv/group/topic/0",
            "https://bgm.tv/subject/topic/abc",
            "https://bgm.tv/anime/tag/%20",
        )

        val (webViewHandler, webViewNavigated) = createHandler()
        invalidIdLinks.forEach { link ->
            assertFalse(
                webViewHandler.openBgmLink(link, jumpWeb = false),
                "Expected jumpWeb = false to keep invalid-ID link $link inside WebView",
            )
        }
        assertEquals(emptyList(), webViewNavigated)

        val (richTextHandler, richTextNavigated) = createHandler()
        invalidIdLinks.forEach { link ->
            assertTrue(
                richTextHandler.openBgmLink(link, jumpWeb = true),
                "Expected jumpWeb = true to open Screen.Web for invalid-ID link $link",
            )
        }
        assertEquals<List<Screen>>(
            invalidIdLinks.map { Screen.Web(it) },
            richTextNavigated,
        )
    }

    @Test
    fun deepLinkHostsRouteSupportedPathsToNativeAndUnsupportedPathsToWeb() {
        val nativeCases = listOf(
            "http://bgm.tv/subject/12345" to Screen.SubjectDetail(12345L),
            "https://bangumi.tv/user/sai" to Screen.UserDetail("sai"),
            "http://chii.in/character/678" to Screen.MonoDetail(678L, MonoType.CHARACTER),
        )
        val unsupportedBangumiPaths = listOf(
            "https://bgm.tv",
            "https://bgm.tv/",
            "http://bangumi.tv/",
            "https://chii.in/unknown/path",
        )

        nativeCases.forEach { (url, expectedScreen) ->
            assertEquals(BgmLinkRouteResult.Native(expectedScreen), BgmLinkRouter.resolve(url))
        }
        unsupportedBangumiPaths.forEach { url ->
            val resolved = BgmLinkRouter.resolve(url)
            assertTrue(
                resolved is BgmLinkRouteResult.Web,
                "Expected unsupported Bangumi path $url to resolve to Web, got $resolved",
            )
        }

        val (handler, navigated) = createHandler()
        nativeCases.forEach { (url, _) ->
            assertTrue(handler.openBgmLink(url, jumpWeb = true))
        }
        unsupportedBangumiPaths.forEach { url ->
            assertTrue(handler.openBgmLink(url, jumpWeb = true))
        }

        val expectedScreens = nativeCases.map { it.second } + unsupportedBangumiPaths.map { url ->
            val webResult = BgmLinkRouter.resolve(url) as BgmLinkRouteResult.Web
            Screen.Web(webResult.url)
        }
        assertEquals(expectedScreens, navigated)
    }

    @Test
    fun emptyAndMalformedUrlsReturnFalseWithoutThrowing() {
        val malformedLinks = listOf(
            "",
            "   ",
            "http://",
            "https://",
            "//",
            "https://[::1",
            "https://bgm.tv:notaport/subject/12345",
        )

        listOf(false, true).forEach { jumpWeb ->
            val (handler, navigated) = createHandler()
            malformedLinks.forEach { link ->
                assertFalse(
                    handler.openBgmLink(link, jumpWeb = jumpWeb),
                    "Expected malformed link '$link' to return false with jumpWeb = $jumpWeb",
                )
            }
            assertEquals(emptyList(), navigated)
        }
    }
}
