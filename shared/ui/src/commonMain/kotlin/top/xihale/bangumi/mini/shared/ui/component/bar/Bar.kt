package top.xihale.bangumi.mini.shared.ui.component.bar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_back
import top.xihale.bangumi.mini.core_resource.resources.ic_action_arrow_back
import top.xihale.bangumi.mini.shared.core.utils.clickWithoutRipped
import top.xihale.bangumi.mini.shared.data.manager.shared.LocalHideNavIcon
import top.xihale.bangumi.mini.shared.data.manager.shared.currentSettings
import top.xihale.bangumi.mini.shared.ui.component.scroll.LocalScrollUpState
import top.xihale.bangumi.mini.shared.ui.component.scroll.LocalZenChromeState
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource


@Composable
fun BgmTopAppBar(
    modifier: Modifier = Modifier,
    title: String? = null,
    titleContent: @Composable BoxScope.() -> Unit = {
        if (title != null) Text(
            text = title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    },
    onNavigationClick: () -> Unit = {},
    navigationIcon: (@Composable () -> Unit)? = if (LocalHideNavIcon.current) null else {
        {
            IconButton(onClick = onNavigationClick) {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_action_arrow_back),
                    contentDescription = stringResource(Res.string.global_back)
                )
            }
        }
    },
    actions: @Composable RowScope.() -> Unit = {},
    expandedHeight: Dp = TopAppBarDefaults.TopAppBarExpandedHeight,
    windowInsets: WindowInsets = WindowInsets.statusBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
    colors: TopAppBarColors = TopAppBarDefaults.topAppBarColors(),
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    val scrollTopState = LocalScrollUpState.current
    val zenChromeState = LocalZenChromeState.current
    val scrollUpEnabled = currentSettings().ui.topAppBarScrollUp
    val scope = rememberCoroutineScope()

    TopAppBar(
        title = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickWithoutRipped {
                        zenChromeState?.expand()
                        if (scrollUpEnabled) scope.launch { scrollTopState.scrollTop() }
                    },
                content = titleContent
            )
        },
        modifier = modifier,
        navigationIcon = navigationIcon ?: {},
        actions = actions,
        expandedHeight = expandedHeight,
        windowInsets = windowInsets,
        colors = colors,
        scrollBehavior = scrollBehavior
    )
}

@Composable
fun BgmLargeTopAppBar(
    modifier: Modifier = Modifier,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    title: String? = null,
    titleContent: @Composable BoxScope.() -> Unit = {
        if (title != null) {
            val progress = scrollBehavior?.state?.collapsedFraction ?: 0f
            Text(
                modifier = Modifier.padding(horizontal = (ContentMargin - 16.dp) * (1 - progress)),
                text = title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    },
    onNavigationClick: () -> Unit = {},
    navigationIcon: (@Composable () -> Unit)? = {
        IconButton(onClick = onNavigationClick) {
            Icon(
                imageVector = vectorResource(Res.drawable.ic_action_arrow_back),
                contentDescription = stringResource(Res.string.global_back)
            )
        }
    },
    actions: @Composable RowScope.() -> Unit = {},
    collapsedHeight: Dp = TopAppBarDefaults.LargeAppBarCollapsedHeight,
    expandedHeight: Dp = TopAppBarDefaults.LargeAppBarExpandedHeight,
    windowInsets: WindowInsets = WindowInsets.statusBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
    colors: TopAppBarColors = TopAppBarDefaults.topAppBarColors(),
) {
    val scrollTopState = LocalScrollUpState.current
    val zenChromeState = LocalZenChromeState.current
    val scrollUpEnabled = currentSettings().ui.topAppBarScrollUp
    val scope = rememberCoroutineScope()

    LargeTopAppBar(
        title = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickWithoutRipped {
                        zenChromeState?.expand()
                        if (scrollUpEnabled) scope.launch { scrollTopState.scrollTop() }
                    },
                content = titleContent
            )
        },
        modifier = modifier,
        navigationIcon = navigationIcon ?: {},
        actions = actions,
        collapsedHeight = collapsedHeight,
        expandedHeight = expandedHeight,
        windowInsets = windowInsets,
        colors = colors,
        scrollBehavior = scrollBehavior
    )
}
