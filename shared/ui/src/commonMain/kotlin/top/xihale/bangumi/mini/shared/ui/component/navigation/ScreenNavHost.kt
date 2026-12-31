package top.xihale.bangumi.mini.shared.ui.component.navigation

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigation3.ui.NavDisplay
import top.xihale.bangumi.mini.shared.core.types.settings.SettingNavigationAnimation
import top.xihale.bangumi.mini.shared.data.manager.shared.currentSettings
import top.xihale.bangumi.mini.shared.ui.theme.LocalReducedMotion
import org.koin.compose.currentKoinScope

/**
 * 在顶层 [ScreenNavHost] 与嵌套 [PagerNavHost] 之间共享已构建的路由表，
 * 避免预测性返回重建主页面时再次遍历并构建全部 Koin 路由定义。
 */
private val LocalKoinEntryProvider = staticCompositionLocalOf<((NavKey) -> NavEntry<NavKey>)? > { null }

/**
 * 根据系统减弱动态效果状态解析实际生效的页面转场模式。
 * 减弱动态效果开启时禁用空间位移与容器展开转场，回退为无空间位移切换。
 *
 * @param navigationAnimation 用户配置的页面转场动画模式。
 * @param reducedMotion 当前系统是否启用减弱动态效果。
 */
@SettingNavigationAnimation
internal fun resolveEffectiveNavigationAnimation(
    @SettingNavigationAnimation navigationAnimation: Int,
    reducedMotion: Boolean,
): Int {
    if (!reducedMotion) return navigationAnimation
    return when (navigationAnimation) {
        SettingNavigationAnimation.CONTAINER_TRANSFORM,
        SettingNavigationAnimation.SLIDE,
        -> SettingNavigationAnimation.NONE

        else -> navigationAnimation
    }
}

/**
 * 应用顶层页面导航宿主。
 *
 * 使用 [SharedTransitionLayout] 包裹顶层 [NavDisplay]，并注入 [LocalSharedTransitionScope]、
 * [LocalRootAnimatedContentScope] 与 [LocalContainerTransformEnabled]，
 * 使主页面内嵌 [PagerNavHost] 中的列表卡片也能直接与顶层详情页执行共享元素容器展开。
 *
 * @param navigator 全局导航控制器。
 * @param modifier 外部修饰符。
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun ScreenNavHost(
    navigator: Navigator,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = LocalReducedMotion.current
    val navigationAnimation = currentSettings().ui.navigationAnimation
    val effectiveNavigationAnimation = resolveEffectiveNavigationAnimation(
        navigationAnimation = navigationAnimation,
        reducedMotion = reducedMotion,
    )
    val containerTransformEnabled = !reducedMotion &&
        SettingNavigationAnimation.isContainerTransform(effectiveNavigationAnimation)
    val listDetailStrategy = rememberListDetailSceneStrategy<NavKey>()
    val transparentOverlayStrategy = remember { TransparentOverlaySceneStrategy<NavKey>() }
    val sceneStrategies = remember(transparentOverlayStrategy, listDetailStrategy) {
        listOf(transparentOverlayStrategy, listDetailStrategy)
    }
    val saveableDecorator = rememberSaveableStateHolderNavEntryDecorator<NavKey>()
    val viewModelDecorator = rememberViewModelStoreNavEntryDecorator<NavKey>()
    val rootAnimatedScopeDecorator = remember {
        NavEntryDecorator<NavKey> { entry ->
            val rootScope = if (LocalOverlayDismissController.current != null) {
                null
            } else {
                LocalNavAnimatedContentScope.current
            }
            CompositionLocalProvider(LocalRootAnimatedContentScope provides rootScope) {
                entry.Content()
            }
        }
    }
    val entryDecorators = remember(rootAnimatedScopeDecorator, saveableDecorator, viewModelDecorator) {
        listOf(rootAnimatedScopeDecorator, saveableDecorator, viewModelDecorator)
    }
    val entryProvider = rememberKoinEntryProvider()
    val onBack: () -> Unit = remember(navigator) { { navigator.goBack() } }
    val transitionSpec = remember(effectiveNavigationAnimation) {
        when (effectiveNavigationAnimation) {
            SettingNavigationAnimation.CONTAINER_TRANSFORM -> ContainerTransformNavTransitions.transitionSpec
            SettingNavigationAnimation.FADE -> FadeNavTransitions.transitionSpec
            SettingNavigationAnimation.SLIDE -> DefaultNavTransitions.transitionSpec
            else -> EmptyNavTransitions.transitionSpec
        }
    }
    val popTransitionSpec = remember(effectiveNavigationAnimation) {
        when (effectiveNavigationAnimation) {
            SettingNavigationAnimation.CONTAINER_TRANSFORM -> ContainerTransformNavTransitions.popTransitionSpec
            SettingNavigationAnimation.FADE -> FadeNavTransitions.popTransitionSpec
            SettingNavigationAnimation.SLIDE -> DefaultNavTransitions.popTransitionSpec
            else -> EmptyNavTransitions.popTransitionSpec
        }
    }
    val predictivePopTransitionSpec = remember(effectiveNavigationAnimation) {
        when (effectiveNavigationAnimation) {
            SettingNavigationAnimation.CONTAINER_TRANSFORM -> ContainerTransformNavTransitions.predictivePopTransitionSpec
            SettingNavigationAnimation.FADE -> FadeNavTransitions.predictivePopTransitionSpec
            SettingNavigationAnimation.SLIDE -> DefaultNavTransitions.predictivePopTransitionSpec
            else -> EmptyNavTransitions.predictivePopTransitionSpec
        }
    }

    SharedTransitionLayout(modifier = modifier) {
        CompositionLocalProvider(
            LocalKoinEntryProvider provides entryProvider,
            LocalSharedTransitionScope provides this,
            LocalContainerTransformEnabled provides containerTransformEnabled,
        ) {
            NavDisplay(
                modifier = Modifier.fillMaxSize(),
                onBack = onBack,
                backStack = navigator.backStack,
                entryDecorators = entryDecorators,
                entryProvider = entryProvider,
                sceneStrategies = sceneStrategies,
                transitionSpec = transitionSpec,
                popTransitionSpec = popTransitionSpec,
                predictivePopTransitionSpec = predictivePopTransitionSpec,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun PagerNavHost(
    backStack: NavBackStack<NavKey>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val navigationAnimation = currentSettings().ui.navigationAnimation
    val animationEnabled = isPagerCrossfadeEnabled(navigationAnimation)
    val entryProvider = LocalKoinEntryProvider.current ?: rememberKoinEntryProvider()
    val saveableDecorator = rememberSaveableStateHolderNavEntryDecorator<NavKey>()
    val viewModelDecorator = rememberViewModelStoreNavEntryDecorator<NavKey>()
    val entryDecorators = remember(saveableDecorator, viewModelDecorator) {
        listOf(saveableDecorator, viewModelDecorator)
    }
    val transitionSpec = remember(animationEnabled) {
        if (animationEnabled) {
            TabCrossfadeNavTransitions.transitionSpec
        } else {
            EmptyNavTransitions.transitionSpec
        }
    }
    val popTransitionSpec = remember(animationEnabled) {
        if (animationEnabled) {
            TabCrossfadeNavTransitions.popTransitionSpec
        } else {
            EmptyNavTransitions.popTransitionSpec
        }
    }
    val predictivePopTransitionSpec = remember(animationEnabled) {
        if (animationEnabled) {
            TabCrossfadeNavTransitions.predictivePopTransitionSpec
        } else {
            EmptyNavTransitions.predictivePopTransitionSpec
        }
    }

    NavDisplay(
        modifier = modifier,
        onBack = onBack,
        backStack = backStack,
        entryDecorators = entryDecorators,
        entryProvider = entryProvider,
        transitionSpec = transitionSpec,
        popTransitionSpec = popTransitionSpec,
        predictivePopTransitionSpec = predictivePopTransitionSpec,
    )
}

/**
 * 判断一级主 Tab 容器 [PagerNavHost] 是否启用交叉淡入淡出转场。
 *
 * @param navigationAnimation 当前导航动画设置值，取值见 [SettingNavigationAnimation]。
 */
internal fun isPagerCrossfadeEnabled(@SettingNavigationAnimation navigationAnimation: Int): Boolean {
    return navigationAnimation != SettingNavigationAnimation.NONE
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