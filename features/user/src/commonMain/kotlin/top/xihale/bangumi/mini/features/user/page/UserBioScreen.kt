package top.xihale.bangumi.mini.features.user.page

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_copy_success
import top.xihale.bangumi.mini.core_resource.resources.global_empty_content
import top.xihale.bangumi.mini.core_resource.resources.profile_network_service
import top.xihale.bangumi.mini.core_resource.resources.user_bio_title
import top.xihale.bangumi.mini.features.user.business.UserEvent
import top.xihale.bangumi.mini.features.user.business.UserState
import top.xihale.bangumi.mini.shared.core.utils.parseHtmlHexColor
import top.xihale.bangumi.mini.shared.data.manager.bbcodeToHtml
import top.xihale.bangumi.mini.shared.libnative.System
import top.xihale.bangumi.mini.shared.ui.component.action.LocalActionHandler
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptyState
import top.xihale.bangumi.mini.shared.ui.component.popup.LocalPopupTipState
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpScrollState as rememberScrollState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.component.text.BgmLinkedText
import top.xihale.bangumi.mini.shared.ui.component.text.SectionTitle
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf

/**
 * 用户空间“个人介绍” Tab 页面，展示社交网络胶囊与 BBCode 个人简介。
 *
 * @param state 当前用户主页状态。
 * @param onUiEvent UI 导航事件回调。
 * @param onActionEvent 业务动作事件回调。
 */
@Composable
fun UserBioScreen(
    state: UserState,
    onUiEvent: (UserEvent.UI) -> Unit,
    onActionEvent: (UserEvent.Action) -> Unit,
) {
    if (state.user.networkServices.isEmpty() && state.user.bio.isBlank()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = zenContentBottomPadding()),
            contentAlignment = Alignment.Center,
        ) {
            ZenEmptyState(
                title = stringResource(Res.string.global_empty_content),
                onAction = null,
            )
        }
        return
    }

    val summary by produceState(stringResource(Res.string.user_bio_title), state.user.bio) {
        value = withContext(Dispatchers.Default) {
            state.user.bio.bbcodeToHtml()
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                top = ContentMarginHalf,
                bottom = zenContentBottomPadding(),
            ),
        verticalArrangement = Arrangement.spacedBy(ContentMargin)
    ) {
        if (state.user.networkServices.isNotEmpty()) {
            SectionTitle(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
                text = stringResource(Res.string.profile_network_service),
                showMore = false
            )

            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ContentMargin),
                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                verticalArrangement = Arrangement.spacedBy(ContentMarginHalf)
            ) {
                val actionHandler = LocalActionHandler.current
                val clipboard = LocalClipboard.current
                val scope = rememberCoroutineScope()
                val popupTipState = LocalPopupTipState.current
                val fallbackContainer = MaterialTheme.colorScheme.secondaryContainer
                val fallbackLabel = MaterialTheme.colorScheme.onSecondaryContainer
                val surfaceColor = MaterialTheme.colorScheme.surface
                val onSurfaceColor = MaterialTheme.colorScheme.onSurface

                state.user.networkServices.forEach { service ->
                    val hasLink = service.url.isNotBlank()
                    val parsedColor = remember(service.color) { parseHtmlHexColor(service.color) }
                    val containerColor = parsedColor ?: fallbackContainer
                    val labelColor = remember(parsedColor, fallbackLabel, surfaceColor, onSurfaceColor) {
                        when {
                            parsedColor == null -> fallbackLabel
                            parsedColor.luminance() > 0.55f -> {
                                if (surfaceColor.luminance() > 0.5f) onSurfaceColor else surfaceColor
                            }
                            else -> {
                                if (onSurfaceColor.luminance() > 0.5f) onSurfaceColor else surfaceColor
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier.heightIn(min = 32.dp),
                        shape = MaterialTheme.shapes.small,
                        color = containerColor,
                        contentColor = labelColor,
                        onClick = {
                            if (hasLink) {
                                actionHandler.openInBrowser(service.url + service.account)
                            } else {
                                scope.launch {
                                    clipboard.setClipEntry(System.createClipEntry(service.account))
                                    popupTipState.showToast(getString(Res.string.global_copy_success))
                                }
                            }
                        },
                    ) {
                        Box(
                            modifier = Modifier.padding(
                                horizontal = ContentMarginHalf + 4.dp,
                                vertical = 6.dp,
                            ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "${service.title}: ${service.account}",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Medium,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        if (state.user.bio.isNotBlank()) {
            BgmLinkedText(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ContentMargin),
                text = summary
            )
        }
    }
}
