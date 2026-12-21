package top.xihale.bangumi.mini.features.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.rememberNavBackStack
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.orbitmvi.orbit.compose.collectAsState
import top.xihale.bangumi.mini.features.main.business.MainEvent
import top.xihale.bangumi.mini.features.main.business.MainState
import top.xihale.bangumi.mini.features.main.business.MainViewModel
import top.xihale.bangumi.mini.shared.data.manager.shared.LocalHideNavIcon
import top.xihale.bangumi.mini.shared.data.manager.shared.LocalSharedState
import top.xihale.bangumi.mini.shared.data.manager.shared.currentSettings
import top.xihale.bangumi.mini.shared.ui.component.navigation.PagerNavHost
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.current
import top.xihale.bangumi.mini.shared.ui.component.navigation.moveTop
import top.xihale.bangumi.mini.shared.ui.component.navigation.stateConfiguration
import top.xihale.bangumi.mini.shared.ui.component.scroll.LocalZenBottomBarPadding
import top.xihale.bangumi.mini.shared.ui.component.scroll.LocalZenChromeState
import top.xihale.bangumi.mini.shared.ui.component.scroll.ZenFloatingBottomBarHeight
import top.xihale.bangumi.mini.shared.ui.component.scroll.ZenFloatingBottomBarMarginBottom
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberZenChromeState
import top.xihale.bangumi.mini.shared.ui.kts.isWideScreen
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import top.xihale.bangumi.mini.shared.ui.view.zen.ComposeZenNavItem
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFloatingBottomBar

/**
 * 主页面路由入口，绑定 [MainViewModel] 状态并分发导航事件。
 *
 * @param viewModel 主框架状态控制器。
 * @param onNavUp 返回上一级回调。
 * @param onNavScreen 跳转目标页面回调。
 */
@Composable
fun MainRoute(
    viewModel: MainViewModel,
    onNavUp: () -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    val state by viewModel.collectAsState()

    state.data.run {
        MainScreen(
            state = this,
            onUiEvent = {
                when (it) {
                    MainEvent.UI.OnNavUp -> onNavUp()
                    is MainEvent.UI.OnNavScreen -> onNavScreen(it.screen)
                }
            },
            onActionEvent = {},
        )
    }
}

/**
 * 应用主框架，窄屏采用悬浮胶囊底栏，宽屏采用侧边导航栏，并统一挂载 Zen 沉浸式滚动状态。
 *
 * @param state 主框架界面状态。
 * @param onUiEvent 界面导航事件回调。
 * @param onActionEvent 业务动作事件回调。
 */
@Composable
fun MainScreen(
    state: MainState,
    onUiEvent: (MainEvent.UI) -> Unit,
    onActionEvent: (MainEvent.Action) -> Unit,
) {
    val bottomTabs = state.rememberBottomTabs()
    val startDestination = remember(bottomTabs, state.defaultSelected) {
        bottomTabs.getOrNull(state.defaultSelected) ?: bottomTabs.first()
    }
    val backStack = rememberNavBackStack(stateConfiguration, startDestination.first)
    val isWideScreen = isWideScreen
    val zenChromeState = rememberZenChromeState(enabled = currentSettings().ui.zenMode)
    val appState = LocalSharedState.current
    val unreadCnt = appState.unread.total

    LaunchedEffect(backStack.current) {
        zenChromeState.expand()
    }

    if (isWideScreen) {
        val navigationContentMargin = ContentMargin
        val railItemColors = NavigationSuiteDefaults.itemColors(
            navigationRailItemColors = NavigationRailItemDefaults.colors(
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )

        NavigationSuiteScaffold(
            visibleFraction = null,
            navigationSuiteItems = {
                bottomTabs.forEach { item ->
                    val selected = backStack.current == item.first
                    item(
                        modifier = Modifier.padding(bottom = navigationContentMargin),
                        label = {
                            Text(
                                text = stringResource(item.second.label),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        icon = {
                            Icon(
                                painter = painterResource(item.second.icon),
                                contentDescription = stringResource(item.second.label),
                            )
                        },
                        selected = selected,
                        colors = railItemColors,
                        badge = {
                            if (unreadCnt > 0 && item.first == Screen.Profile) {
                                Badge {
                                    Text(
                                        text = unreadCnt.toString(),
                                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                                        maxLines = 1,
                                    )
                                }
                            }
                        },
                        onClick = { backStack.moveTop(item.first) }
                    )
                }
            },
            content = {
                CompositionLocalProvider(
                    LocalHideNavIcon provides true,
                    LocalZenChromeState provides zenChromeState,
                    LocalZenBottomBarPadding provides 0.dp,
                ) {
                    PagerNavHost(
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(zenChromeState.nestedScrollConnection),
                        backStack = backStack,
                        onBack = {
                            if (backStack.current != startDestination.first) {
                                backStack.moveTop(startDestination.first)
                            } else {
                                onUiEvent(MainEvent.UI.OnNavUp)
                            }
                        }
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(0.5.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                )
            }
        )
    } else {
        val currentDestination = backStack.current
        val navItems = remember(bottomTabs, currentDestination, unreadCnt) {
            bottomTabs.map { item ->
                ComposeZenNavItem(
                    key = item.second.type,
                    label = item.second.label,
                    icon = item.second.icon,
                    selected = currentDestination == item.first,
                    hasUnreadBadge = unreadCnt > 0 && item.first == Screen.Profile,
                    onClick = { backStack.moveTop(item.first) },
                )
            }.toImmutableList()
        }
        val reservedDockPadding = ZenFloatingBottomBarHeight + ZenFloatingBottomBarMarginBottom

        Box(modifier = Modifier.fillMaxSize()) {
            CompositionLocalProvider(
                LocalHideNavIcon provides true,
                LocalZenChromeState provides zenChromeState,
                LocalZenBottomBarPadding provides reservedDockPadding,
            ) {
                PagerNavHost(
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(zenChromeState.nestedScrollConnection),
                    backStack = backStack,
                    onBack = {
                        if (backStack.current != startDestination.first) {
                            backStack.moveTop(startDestination.first)
                        } else {
                            onUiEvent(MainEvent.UI.OnNavUp)
                        }
                    }
                )
            }

            ZenFloatingBottomBar(
                modifier = Modifier.align(Alignment.BottomCenter),
                items = navItems,
                collapseFraction = { zenChromeState.collapseFraction },
            )
        }
    }
}
