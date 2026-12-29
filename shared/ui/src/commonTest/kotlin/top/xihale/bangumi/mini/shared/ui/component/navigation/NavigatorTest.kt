package top.xihale.bangumi.mini.shared.ui.component.navigation

import top.xihale.bangumi.mini.shared.core.types.PublishPostType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * [Navigator] 受保护路由拦截、登录成功后恢复目标路由与取消登录清理待跳转状态的单元测试。
 */
class NavigatorTest {

    @Test
    fun protectedRouteRedirectsToSignInAndResumesAfterSignInSuccess() {
        var loggedIn = false
        var now = 1_000L
        val navigator = Navigator(
            startDestination = Screen.Main,
            isLoginProvider = { loggedIn },
            nowProvider = { now },
        )

        navigator.navigate(Screen.MessageMain)
        assertEquals(listOf<Any>(Screen.Main, Screen.SignIn), navigator.backStack.toList())

        // 重复点击受保护入口不会叠压多个 SignIn 页面
        now += 1_000L
        navigator.navigate(Screen.Notification)
        assertEquals(listOf<Any>(Screen.Main, Screen.SignIn), navigator.backStack.toList())

        loggedIn = true
        navigator.onSignInSuccess()
        assertEquals(listOf<Any>(Screen.Main, Screen.Notification), navigator.backStack.toList())
    }

    @Test
    fun onSignInSuccessPreservesLaunchModeAndStackAction() {
        var loggedIn = false
        var now = 1_000L
        val navigator = Navigator(
            startDestination = Screen.Main,
            isLoginProvider = { loggedIn },
            nowProvider = { now },
        )

        navigator.navigate(Screen.Timeline)
        now += 1_000L
        val target = Screen.PublishMain(type = PublishPostType.TIMELINE_STATUS)
        navigator.navigate(
            route = target,
            launchMode = LaunchMode.SINGLE_TOP,
            stackAction = StackAction.PopUpTo(destination = Screen.Main, inclusive = false),
        )
        assertEquals(
            listOf<Any>(Screen.Main, Screen.Timeline, Screen.SignIn),
            navigator.backStack.toList(),
        )

        loggedIn = true
        navigator.onSignInSuccess()
        assertEquals(
            listOf<Any>(Screen.Main, target),
            navigator.backStack.toList(),
        )
    }

    @Test
    fun goBackFromSignInClearsPendingRoute() {
        var loggedIn = false
        var now = 1_000L
        val navigator = Navigator(
            startDestination = Screen.Main,
            isLoginProvider = { loggedIn },
            nowProvider = { now },
        )

        navigator.navigate(Screen.Tracking)
        assertEquals(listOf<Any>(Screen.Main, Screen.SignIn), navigator.backStack.toList())

        // 用户取消登录，返回上一页并清除待恢复路由
        assertTrue(navigator.goBack())
        assertEquals(listOf<Any>(Screen.Main), navigator.backStack.toList())

        // 之后从其它页面直接进入登录页并登录成功，应正常返回原页面而非跳转到旧的 Tracking
        now += 1_000L
        navigator.navigate(Screen.Timeline)
        now += 1_000L
        navigator.navigate(Screen.SignIn)
        assertEquals(
            listOf<Any>(Screen.Main, Screen.Timeline, Screen.SignIn),
            navigator.backStack.toList(),
        )

        loggedIn = true
        navigator.onSignInSuccess()
        assertEquals(
            listOf<Any>(Screen.Main, Screen.Timeline),
            navigator.backStack.toList(),
        )
    }

    @Test
    fun onSignInSuccessWithoutPendingRouteFallsBackToGoBack() {
        var now = 1_000L
        val navigator = Navigator(
            startDestination = Screen.Main,
            isLoginProvider = { false },
            nowProvider = { now },
        )

        navigator.navigate(Screen.Timeline)
        now += 1_000L
        navigator.navigate(Screen.SignIn)
        assertEquals(
            listOf<Any>(Screen.Main, Screen.Timeline, Screen.SignIn),
            navigator.backStack.toList(),
        )

        navigator.onSignInSuccess()
        assertEquals(listOf<Any>(Screen.Main, Screen.Timeline), navigator.backStack.toList())
    }

    @Test
    fun protectedRouteNavigatesDirectlyWhenLoggedIn() {
        val navigator = Navigator(
            startDestination = Screen.Main,
            isLoginProvider = { true },
            nowProvider = { 1_000L },
        )

        navigator.navigate(Screen.MessageMain)
        assertEquals(listOf<Any>(Screen.Main, Screen.MessageMain), navigator.backStack.toList())
    }
}
