package top.xihale.bangumi.mini.shared.ui.component.navigation

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import top.xihale.bangumi.mini.shared.core.types.settings.SettingNavigationAnimation
import top.xihale.bangumi.mini.shared.data.manager.shared.currentSettings
import org.koin.compose.currentKoinScope

/**
 * 应用顶层页面导航宿主。
 *
 * @param navigator 全局导航控制器。
 * @param modifier 外部修饰符。
 */
@Composable
fun ScreenNavHost(
    navigator: Navigator,
    modifier: Modifier = Modifier,
) {
    val settings = currentSettings()
    val listDetailStrategy = rememberListDetailSceneStrategy<NavKey>()
    val transparentOverlayStrategy = remember { TransparentOverlaySceneStrategy<NavKey>() }
    val entryProvider = rememberKoinEntryProvider()

    NavDisplay(
        modifier = modifier,
        onBack = { navigator.goBack() },
        backStack = navigator.backStack,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator()
        ),
        entryProvider = entryProvider,
        sceneStrategies = listOf(transparentOverlayStrategy, listDetailStrategy),
        transitionSpec = {
            when (settings.ui.navigationAnimation) {
                SettingNavigationAnimation.FADE -> FadeNavTransitions.transitionSpec(this)
                SettingNavigationAnimation.SLIDE -> DefaultNavTransitions.transitionSpec(this)
                else -> EmptyNavTransitions.transitionSpec(this)
            }
        },
        popTransitionSpec = {
            when (settings.ui.navigationAnimation) {
                SettingNavigationAnimation.FADE -> FadeNavTransitions.popTransitionSpec(this)
                SettingNavigationAnimation.SLIDE -> DefaultNavTransitions.popTransitionSpec(this)
                else -> EmptyNavTransitions.popTransitionSpec(this)
            }
        },
        predictivePopTransitionSpec = { swipeEdge ->
            when (settings.ui.navigationAnimation) {
                SettingNavigationAnimation.FADE -> FadeNavTransitions.predictivePopTransitionSpec(this, swipeEdge)
                SettingNavigationAnimation.SLIDE -> DefaultNavTransitions.predictivePopTransitionSpec(this, swipeEdge)
                else -> EmptyNavTransitions.predictivePopTransitionSpec(this, swipeEdge)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun PagerNavHost(
    backStack: NavBackStack<NavKey>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val entryProvider = rememberKoinEntryProvider()

    NavDisplay(
        modifier = modifier,
        onBack = onBack,
        backStack = backStack,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator()
        ),
        entryProvider = entryProvider,
        transitionSpec = EmptyNavTransitions.transitionSpec,
        popTransitionSpec = EmptyNavTransitions.popTransitionSpec,
        predictivePopTransitionSpec = EmptyNavTransitions.predictivePopTransitionSpec
    )
}

/**
 * 缓存 Koin 中注册的 Navigation3 路由提供者，避免每次重组重复遍历并构建全部路由表。
 */
@Composable
private fun rememberKoinEntryProvider(): (NavKey) -> NavEntry<NavKey> {
    val koinScope = currentKoinScope()
    return remember(koinScope) {
        val entries = koinScope.getAll<EntryProviderScope<NavKey>.() -> Unit>()
        entryProvider {
            entries.forEach { it() }
        }
    }
}