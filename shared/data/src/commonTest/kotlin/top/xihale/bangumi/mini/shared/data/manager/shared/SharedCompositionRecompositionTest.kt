package top.xihale.bangumi.mini.shared.data.manager.shared

import androidx.compose.runtime.AbstractApplier
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Composition
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.snapshots.Snapshot
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeSetting
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeUnRead
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.model.response.chore.ComposeAppRelease
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * [SharedStateProvider] 与各切片 `CompositionLocal` 的重组隔离回归测试。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SharedCompositionRecompositionTest {

    @Test
    fun unreadAndReleaseUpdatesDoNotRecomposeRootSettingsOrUserConsumers() = runTest {
        val stateFlow = MutableStateFlow(SharedState())
        var rootRecompositions = 0
        var settingsRecompositions = 0
        var userRecompositions = 0
        var unreadRecompositions = 0
        var appReleaseRecompositions = 0

        var observedSettings = ComposeSetting.Default
        var observedUser = ComposeUser.Empty
        var observedIsLogin = false
        var observedUnread = ComposeUnRead.Empty
        var observedAppReleaseState = SharedAppReleaseState()

        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        val frameClock = BroadcastFrameClock()
        val recomposer = Recomposer(testDispatcher + frameClock)
        val recomposerJob = launch(context = testDispatcher + frameClock, start = CoroutineStart.UNDISPATCHED) {
            recomposer.runRecomposeAndApplyChanges()
        }
        val composition = Composition(NoOpApplier(), recomposer)

        var frameTimeNanos = 0L
        fun flushComposition() {
            advanceUntilIdle()
            Snapshot.sendApplyNotifications()
            advanceUntilIdle()
            while (frameClock.hasAwaiters) {
                frameTimeNanos += 16_000_000L
                frameClock.sendFrame(frameTimeNanos)
                advanceUntilIdle()
                Snapshot.sendApplyNotifications()
                advanceUntilIdle()
            }
        }

        try {
            composition.setContent {
                RootHost(
                    stateFlow = stateFlow,
                    onRootRecompose = { rootRecompositions++ },
                    onSettingsRecompose = {
                        settingsRecompositions++
                        observedSettings = it
                    },
                    onUserRecompose = { user, isLogin ->
                        userRecompositions++
                        observedUser = user
                        observedIsLogin = isLogin
                    },
                    onUnreadRecompose = {
                        unreadRecompositions++
                        observedUnread = it
                    },
                    onAppReleaseRecompose = {
                        appReleaseRecompositions++
                        observedAppReleaseState = it
                    },
                )
            }
            flushComposition()

            assertEquals(1, rootRecompositions)
            assertEquals(1, settingsRecompositions)
            assertEquals(1, userRecompositions)
            assertEquals(1, unreadRecompositions)
            assertEquals(1, appReleaseRecompositions)
            assertFalse(observedIsLogin)

            // 1. 仅更新未读计数：仅未读消费者重组
            val nextUnread = ComposeUnRead(notifyCount = 3, pmCount = 2)
            stateFlow.value = stateFlow.value.copy(unread = nextUnread)
            flushComposition()

            assertEquals(1, rootRecompositions)
            assertEquals(1, settingsRecompositions)
            assertEquals(1, userRecompositions)
            assertEquals(2, unreadRecompositions)
            assertEquals(1, appReleaseRecompositions)
            assertEquals(nextUnread, observedUnread)

            // 2. 仅更新版本发布信息：仅版本更新消费者重组
            val nextRelease = ComposeAppRelease(
                tagName = "v1.2.3",
                body = "versionCode: 2026122901",
                htmlUrl = "https://example.com/release",
            )
            stateFlow.value = stateFlow.value.copy(appRelease = nextRelease)
            flushComposition()

            assertEquals(1, rootRecompositions)
            assertEquals(1, settingsRecompositions)
            assertEquals(1, userRecompositions)
            assertEquals(2, unreadRecompositions)
            assertEquals(2, appReleaseRecompositions)
            assertEquals(SharedAppReleaseState(appRelease = nextRelease, isCheckingAppRelease = false), observedAppReleaseState)

            // 3. 仅切换手动检查更新状态：仅版本更新消费者重组
            stateFlow.value = stateFlow.value.copy(isCheckingAppRelease = true)
            flushComposition()

            assertEquals(1, rootRecompositions)
            assertEquals(1, settingsRecompositions)
            assertEquals(1, userRecompositions)
            assertEquals(2, unreadRecompositions)
            assertEquals(3, appReleaseRecompositions)
            assertEquals(SharedAppReleaseState(appRelease = nextRelease, isCheckingAppRelease = true), observedAppReleaseState)

            // 4. 仅更新登录用户：仅用户与登录态消费者重组
            val loggedInUser = ComposeUser(id = 42L, username = "test_user", nickname = "Test User")
            stateFlow.value = stateFlow.value.copy(user = loggedInUser)
            flushComposition()

            assertEquals(1, rootRecompositions)
            assertEquals(1, settingsRecompositions)
            assertEquals(2, userRecompositions)
            assertEquals(2, unreadRecompositions)
            assertEquals(3, appReleaseRecompositions)
            assertEquals(loggedInUser, observedUser)
            assertTrue(observedIsLogin)

            // 5. 仅更新设置：仅设置消费者重组
            val updatedSettings = ComposeSetting(
                ui = ComposeSetting.UIConfig(zenMode = !ComposeSetting.Default.ui.zenMode),
            )
            stateFlow.value = stateFlow.value.copy(settings = updatedSettings)
            flushComposition()

            assertEquals(1, rootRecompositions)
            assertEquals(2, settingsRecompositions)
            assertEquals(2, userRecompositions)
            assertEquals(2, unreadRecompositions)
            assertEquals(3, appReleaseRecompositions)
            assertEquals(updatedSettings, observedSettings)
        } finally {
            composition.dispose()
            recomposer.cancel()
            recomposerJob.cancel()
            Dispatchers.resetMain()
        }
    }
}

@Composable
private fun RootHost(
    stateFlow: StateFlow<SharedState>,
    onRootRecompose: () -> Unit,
    onSettingsRecompose: (ComposeSetting) -> Unit,
    onUserRecompose: (ComposeUser, Boolean) -> Unit,
    onUnreadRecompose: (ComposeUnRead) -> Unit,
    onAppReleaseRecompose: (SharedAppReleaseState) -> Unit,
) {
    onRootRecompose()
    SharedStateProvider(stateFlow = stateFlow) {
        SettingsConsumer(onRecompose = onSettingsRecompose)
        UserConsumer(onRecompose = onUserRecompose)
        UnreadConsumer(onRecompose = onUnreadRecompose)
        AppReleaseConsumer(onRecompose = onAppReleaseRecompose)
    }
}

@Composable
private fun SettingsConsumer(
    onRecompose: (ComposeSetting) -> Unit,
) {
    onRecompose(currentSettings())
}

@Composable
private fun UserConsumer(
    onRecompose: (ComposeUser, Boolean) -> Unit,
) {
    onRecompose(currentUser(), currentIsLogin())
}

@Composable
private fun UnreadConsumer(
    onRecompose: (ComposeUnRead) -> Unit,
) {
    onRecompose(currentUnread())
}

@Composable
private fun AppReleaseConsumer(
    onRecompose: (SharedAppReleaseState) -> Unit,
) {
    onRecompose(currentAppReleaseState())
}

private class NoOpApplier : AbstractApplier<Unit>(Unit) {
    override fun insertTopDown(index: Int, instance: Unit) = Unit
    override fun insertBottomUp(index: Int, instance: Unit) = Unit
    override fun remove(index: Int, count: Int) = Unit
    override fun move(from: Int, to: Int, count: Int) = Unit
    override fun onClear() = Unit
}
