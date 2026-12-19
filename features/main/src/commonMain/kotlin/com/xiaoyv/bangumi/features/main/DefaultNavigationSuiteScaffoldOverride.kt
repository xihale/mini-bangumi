package com.xiaoyv.bangumi.features.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveComponentOverrideApi
import androidx.compose.material3.adaptive.navigationsuite.LocalNavigationSuiteScaffoldOverride
import androidx.compose.material3.adaptive.navigationsuite.NavigationItemIcon
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldOverride
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldOverrideScope
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScope
import androidx.compose.material3.adaptive.navigationsuite.rememberStateOfItems
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.xiaoyv.bangumi.shared.core.types.settings.SettingBottomBarAppearance
import com.xiaoyv.bangumi.shared.ui.theme.ContentMargin
import com.xiaoyv.bangumi.shared.ui.theme.ContentMarginHalf
import com.xiaoyv.bangumi.shared.ui.theme.bgmColors

/**
 * 浮动胶囊式 Material 3 导航栏覆盖实现，遵循 `DESIGN.md`：
 * Pure Paper / Obsidian `cardSurface` 底、`0.5.dp` `cardBorder`、`0.dp` 色调抬升与 Refined Bangumi Sakura 选中胶囊。
 */
@ExperimentalMaterial3AdaptiveComponentOverrideApi
object DefaultNavigationSuiteScaffoldOverride : NavigationSuiteScaffoldOverride {
    @Composable
    override fun NavigationSuiteScaffoldOverrideScope.NavigationSuiteScaffold() {
        val haptic = LocalHapticFeedback.current
        val colors = bgmColors

        Surface(color = containerColor, contentColor = contentColor) {
            Box(modifier = modifier) {
                val scope by rememberStateOfItems(navigationSuiteItems)

                Box(
                    modifier = Modifier.matchParentSize(),
                    content = { content() }
                )

                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = ContentMargin, vertical = ContentMargin),
                    shape = CircleShape,
                    color = colors.cardSurface,
                    border = BorderStroke(0.5.dp, colors.cardBorder),
                    tonalElevation = 0.dp,
                    shadowElevation = 1.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = ContentMarginHalf, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        scope.itemList.forEach {
                            val itemColor = if (it.selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            val pillColor = if (it.selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                Color.Transparent
                            }
                            Column(
                                modifier = it.modifier
                                    .clip(CircleShape)
                                    .background(pillColor)
                                    .clickable {
                                        if (!it.selected) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        it.onClick()
                                    }
                                    .padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                CompositionLocalProvider(LocalContentColor provides itemColor) {
                                    NavigationItemIcon(icon = it.icon, badge = it.badge)
                                }

                                ProvideContentColorTextStyle(
                                    contentColor = itemColor,
                                    textStyle = MaterialTheme.typography.labelMedium,
                                    content = {
                                        it.label?.invoke()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3AdaptiveComponentOverrideApi::class)
@Composable
fun BgmNavigationSuiteScaffold(
    @SettingBottomBarAppearance appearance: Int,
    navigationSuiteItems: NavigationSuiteScope.() -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit = {},
) {
    val scaffoldOverride = when (appearance) {
        SettingBottomBarAppearance.LIQUID_GLASS -> DefaultNavigationSuiteScaffoldOverride
        else -> androidx.compose.material3.adaptive.navigationsuite.DefaultNavigationSuiteScaffoldOverride
    }

    CompositionLocalProvider(
        LocalNavigationSuiteScaffoldOverride provides scaffoldOverride,
    ) {
        NavigationSuiteScaffold(
            navigationSuiteItems = navigationSuiteItems,
            modifier = modifier,
            content = content,
        )
    }
}

@Composable
internal fun ProvideContentColorTextStyle(
    contentColor: Color,
    textStyle: TextStyle,
    content: @Composable () -> Unit,
) {
    val mergedStyle = LocalTextStyle.current.merge(textStyle).copy(color = contentColor)
    CompositionLocalProvider(
        LocalContentColor provides contentColor,
        LocalTextStyle provides mergedStyle,
        content = content,
    )
}
