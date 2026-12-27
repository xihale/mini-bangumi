package top.xihale.bangumi.mini.shared.ui.component.action

import top.xihale.bangumi.mini.shared.data.constant.WebConstant
import top.xihale.bangumi.mini.shared.data.constant.episodeWebUrl
import top.xihale.bangumi.mini.shared.libnative.component.EmptyActionHandler
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppActionHandlerTest {

    private fun createHandler(): Pair<AppActionHandler, MutableList<Screen>> {
        val navigatedScreens = mutableListOf<Screen>()
        val handler = AppActionHandler(EmptyActionHandler).apply {
            registerScreenRouter { screen -> navigatedScreens += screen }
        }
        return handler to navigatedScreens
    }

    @Test
    fun testEpisodeWebUrlNormalizesHostAndFallsBackToDefault() {
        assertEquals("https://bgm.tv/ep/12345", episodeWebUrl(12345L))
        assertEquals("https://bgm.tv/ep/12345", episodeWebUrl(12345L, WebConstant.URL_BASE_WEB))
        assertEquals("https://bangumi.tv/ep/12345", episodeWebUrl(12345L, "https://bangumi.tv/"))
        assertEquals("https://bangumi.tv/ep/12345", episodeWebUrl(12345L, "https://bangumi.tv"))
        assertEquals("https://chii.in/ep/12345", episodeWebUrl(12345L, "  https://chii.in///  "))
        assertEquals("https://bgm.tv/ep/12345", episodeWebUrl(12345L, ""))
        assertEquals("https://bgm.tv/ep/12345", episodeWebUrl(12345L, "   "))
        assertEquals("https://bgm.tv/ep/12345", episodeWebUrl(12345L, "/"))
    }

    @Test
    fun testOpenBgmLinkAbsoluteEpisodeUrlsAcrossBangumiHosts() {
        val urls = listOf(
            "https://bgm.tv/ep/12345",
            "https://bangumi.tv/ep/12345",
            "https://chii.in/ep/12345",
            "https://bgm.tv/ep/12345#post_99",
        )

        urls.forEach { targetUrl ->
            val (handler, navigated) = createHandler()
            assertTrue(handler.openBgmLink(targetUrl, jumpWeb = true))
            assertEquals(listOf<Screen>(Screen.Web(targetUrl)), navigated)
        }
    }

    @Test
    fun testOpenBgmLinkRelativeEpisodeUrl() {
        val (handler, navigated) = createHandler()

        assertTrue(handler.openBgmLink("/ep/12345", jumpWeb = true))
        assertEquals(listOf<Screen>(Screen.Web("https://bgm.tv/ep/12345")), navigated)
    }

    @Test
    fun testOpenBgmLinkEpisodeDoesNotStackWebScreenWhenJumpWebIsFalse() {
        val urls = listOf(
            "https://bgm.tv/ep/12345",
            "https://bangumi.tv/ep/12345",
            "https://chii.in/ep/12345",
            "/ep/12345",
        )

        urls.forEach { targetUrl ->
            val (handler, navigated) = createHandler()
            assertFalse(handler.openBgmLink(targetUrl, jumpWeb = false))
            assertTrue(navigated.isEmpty())
        }
    }

    @Test
    fun testOpenBgmLinkCustomBangumiHost() {
        val customUrl = "https://mirror.bgm.example/ep/12345"

        val (handlerJump, navigatedJump) = createHandler()
        assertTrue(handlerJump.openBgmLink(customUrl, jumpWeb = true))
        assertEquals(listOf<Screen>(Screen.Web(customUrl)), navigatedJump)

        val (handlerInPlace, navigatedInPlace) = createHandler()
        assertFalse(handlerInPlace.openBgmLink(customUrl, jumpWeb = false))
        assertTrue(navigatedInPlace.isEmpty())
    }

    @Test
    fun testOpenBgmLinkDoesNotFalselyMatchNonEpisodePathsContainingEp() {
        val (userHandler, userNavigated) = createHandler()
        assertTrue(userHandler.openBgmLink("https://bgm.tv/user/stephen", jumpWeb = true))
        assertEquals(listOf<Screen>(Screen.UserDetail("stephen")), userNavigated)

        val (epUsernameHandler, epUsernameNavigated) = createHandler()
        assertTrue(epUsernameHandler.openBgmLink("https://bgm.tv/user/ep", jumpWeb = true))
        assertEquals(listOf<Screen>(Screen.UserDetail("ep")), epUsernameNavigated)

        val (subjectHandler, subjectNavigated) = createHandler()
        assertTrue(subjectHandler.openBgmLink("https://bgm.tv/subject/12345?from=ep", jumpWeb = true))
        assertEquals(listOf<Screen>(Screen.SubjectDetail(12345L)), subjectNavigated)
    }
}
