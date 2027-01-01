package top.xihale.bangumi.mini.features.settings.main.component

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_unknown
import top.xihale.bangumi.mini.core_resource.resources.ic_action_keyboard_arrow_right
import top.xihale.bangumi.mini.core_resource.resources.ic_section_network
import top.xihale.bangumi.mini.core_resource.resources.settings_bgm_status_current
import top.xihale.bangumi.mini.core_resource.resources.settings_bgm_status_hint_degraded
import top.xihale.bangumi.mini.core_resource.resources.settings_bgm_status_hint_down
import top.xihale.bangumi.mini.core_resource.resources.settings_bgm_status_hint_ok
import top.xihale.bangumi.mini.core_resource.resources.settings_bgm_status_hint_unknown
import top.xihale.bangumi.mini.core_resource.resources.settings_bgm_status_title
import top.xihale.bangumi.mini.core_resource.resources.settings_bgm_status_updated_at
import top.xihale.bangumi.mini.core_resource.resources.settings_bgm_status_view_detail
import top.xihale.bangumi.mini.features.settings.main.business.SettingsMainEvent
import top.xihale.bangumi.mini.features.settings.main.business.SettingsMainState
import top.xihale.bangumi.mini.shared.core.utils.formatDate
import top.xihale.bangumi.mini.shared.data.constant.WebConstant
import top.xihale.bangumi.mini.shared.data.model.response.chore.ComposeBangumiStatus
import top.xihale.bangumi.mini.shared.ui.component.action.LocalActionHandler
import top.xihale.bangumi.mini.shared.ui.theme.LocalReducedMotion
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import top.xihale.bangumi.mini.shared.ui.theme.semanticColors
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

private data class StatusDotInfo(
    val color: Color,
    val breathing: Boolean,
)

@Composable
fun BangumiStatusTopBarAction(
    state: SettingsMainState,
    onActionEvent: (SettingsMainEvent.Action) -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 22.dp,
) {
    val actionHandler = LocalActionHandler.current

    val data = state.bangumiStatus
    val loading = state.statusLoading
    val requestFailed = state.statusFailed

    val titleText = stringResource(Res.string.settings_bgm_status_title)
    val currentStatusText = stringResource(Res.string.settings_bgm_status_current)
    val viewDetailText = stringResource(Res.string.settings_bgm_status_view_detail)
    val unknownText = stringResource(Res.string.global_unknown)

    var expanded by remember { mutableStateOf(false) }

    LaunchedEffect(expanded) {
        if (expanded) onActionEvent(SettingsMainEvent.Action.OnFetchBangumiStatus)
    }

    Box(modifier = modifier) {
        IconButton(onClick = { expanded = true }) {
            Box(modifier = Modifier.size(iconSize)) {
                val status = data?.status?.takeIf { it.isNotBlank() }
                val indicatorStatus = if (requestFailed) null else status
                val showIconOnly = requestFailed.not() && (indicatorStatus == null || indicatorStatus == "ok")

                if (showIconOnly) {
                    Icon(
                        modifier = Modifier.matchParentSize(),
                        painter = painterResource(Res.drawable.ic_section_network),
                        contentDescription = titleText,
                    )
                } else {
                    val dotInfo = statusDotInfo(indicatorStatus)
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .breathing(dotInfo.breathing)
                            .background(dotInfo.color, CircleShape)
                    )
                }
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            Column(
                modifier = Modifier
                    .widthIn(min = 280.dp, max = 360.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.titleMedium,
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = currentStatusText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val dotInfo = statusDotInfo(if (requestFailed) null else data?.status?.takeIf { it.isNotBlank() })
                            StatusBreathingDot(color = dotInfo.color, breathing = dotInfo.breathing)
                            Spacer(Modifier.width(6.dp))

                            TextButton(
                                onClick = {
                                    expanded = false
                                    actionHandler.openInBrowser(WebConstant.URL_BGM_STATUS_WEB)
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                colors = ButtonDefaults.textButtonColors(),
                            ) {
                                Text(text = viewDetailText)
                                Icon(
                                    modifier = Modifier.size(18.dp),
                                    imageVector = vectorResource(Res.drawable.ic_action_keyboard_arrow_right),
                                    contentDescription = null,
                                )
                            }

                            if (loading && data == null) {
                                Spacer(Modifier.width(8.dp))
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                )
                            }
                        }
                    }

                    val hintOk = stringResource(Res.string.settings_bgm_status_hint_ok)
                    val hintDegraded = stringResource(Res.string.settings_bgm_status_hint_degraded)
                    val hintDown = stringResource(Res.string.settings_bgm_status_hint_down)
                    val hintUnknown = stringResource(Res.string.settings_bgm_status_hint_unknown)

                    val semanticColors = MaterialTheme.semanticColors
                    val activeStatus = if (requestFailed) null else data?.status?.takeIf { it.isNotBlank() }
                    val inactiveHintColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    val okHintColor = semanticColors.statusDoing
                    val degradedHintColor = semanticColors.statusOnHold
                    val downHintColor = MaterialTheme.colorScheme.error
                    val unknownActiveHintColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.9f)

                    val hintText = remember(
                        hintOk,
                        hintDegraded,
                        hintDown,
                        hintUnknown,
                        activeStatus,
                        inactiveHintColor,
                        okHintColor,
                        degradedHintColor,
                        downHintColor,
                        unknownActiveHintColor,
                    ) {
                        buildAnnotatedString {
                            fun appendLine(text: String, active: Boolean, activeColor: Color) {
                                withStyle(SpanStyle(color = if (active) activeColor else inactiveHintColor)) {
                                    append(text)
                                }
                                append('\n')
                            }

                            appendLine(
                                text = hintOk,
                                active = activeStatus == "ok",
                                activeColor = okHintColor,
                            )
                            appendLine(
                                text = hintDegraded,
                                active = activeStatus == "degraded",
                                activeColor = degradedHintColor,
                            )
                            appendLine(
                                text = hintDown,
                                active = activeStatus == "down",
                                activeColor = downHintColor,
                            )
                            withStyle(
                                SpanStyle(
                                    color = if (activeStatus == null || (activeStatus != "ok" && activeStatus != "degraded" && activeStatus != "down"))
                                        unknownActiveHintColor
                                    else inactiveHintColor
                                )
                            ) {
                                append(hintUnknown)
                            }
                        }
                    }

                    Text(
                        text = hintText,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                val updatedAtText = data?.updatedAt
                    ?.takeIf { it > 0 }
                    ?.let { (it * 1000L).formatDate("yyyy-MM-dd HH:mm") }
                    ?: unknownText

                Text(
                    text = stringResource(Res.string.settings_bgm_status_updated_at, updatedAtText),
                    style = MaterialTheme.typography.bodySmall.tabularNums(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun StatusBreathingDot(
    color: Color,
    breathing: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 10.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .breathing(breathing)
            .background(color, CircleShape)
    )
}

/**
 * 判断 Bangumi 服务状态指示点是否应启用呼吸闪烁提示；正常稳态 `"ok"` 不做无限呼吸动画。
 *
 * @param status Bangumi 服务状态字符串，例如 `"ok"`、`"degraded"`、`"down"` 或 `null`。
 */
internal fun shouldStatusDotBreathe(status: String?): Boolean {
    return status != "ok"
}

/**
 * 判断状态指示点是否应启动无限呼吸过渡动画。
 *
 * @param enabled 当前状态本身是否需要呼吸提示。
 * @param reducedMotion 当前系统是否启用减弱动态效果。
 */
internal fun shouldRunStatusBreathing(
    enabled: Boolean,
    reducedMotion: Boolean,
): Boolean {
    return enabled && !reducedMotion
}

@Composable
private fun statusDotInfo(status: String?): StatusDotInfo {
    val semanticColors = MaterialTheme.semanticColors
    val breathing = shouldStatusDotBreathe(status)
    return when (status) {
        "ok" -> StatusDotInfo(color = semanticColors.statusDoing, breathing = breathing)
        "degraded" -> StatusDotInfo(color = semanticColors.statusOnHold, breathing = breathing)
        "down" -> StatusDotInfo(color = MaterialTheme.colorScheme.error, breathing = breathing)
        else -> StatusDotInfo(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), breathing = breathing)
    }
}

@Composable
private fun Modifier.breathing(enabled: Boolean): Modifier {
    if (!shouldRunStatusBreathing(enabled = enabled, reducedMotion = LocalReducedMotion.current)) {
        return this
    }
    val transition = rememberInfiniteTransition(label = "BangumiStatusBreathing")
    val alphaState = transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "alpha",
    )
    val scaleState = transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "scale",
    )
    return this.graphicsLayer {
        alpha = alphaState.value
        val scale = scaleState.value
        scaleX = scale
        scaleY = scale
    }
}

@Preview
@Composable
private fun PreviewBangumiStatusTopBarAction() {
    PreviewColumn {
        BangumiStatusTopBarAction(
            state = SettingsMainState(
                bangumiStatus = ComposeBangumiStatus(
                    message = "Operational",
                    status = "ok",
                    updatedAt = 1710000000L,
                ),
                statusLoading = false,
                statusFailed = false
            ),
            onActionEvent = {}
        )
    }
}
