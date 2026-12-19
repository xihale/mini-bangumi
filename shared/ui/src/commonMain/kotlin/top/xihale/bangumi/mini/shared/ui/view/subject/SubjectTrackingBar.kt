package top.xihale.bangumi.mini.shared.ui.view.subject

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.subject_track_input_disable_tip
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.BgmAlertInputDialog
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.rememberAlertInputDialogState
import top.xihale.bangumi.mini.shared.ui.component.popup.LocalPopupTipState
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import top.xihale.bangumi.mini.shared.ui.theme.ThinBorderStrokeVariant
import top.xihale.bangumi.mini.shared.ui.theme.colorCollectionDoneContainer
import top.xihale.bangumi.mini.shared.ui.theme.colorCollectionDoneText
import org.jetbrains.compose.resources.stringResource

/**
 * 条目进度条
 *
 * @param onInputChangeConfirm 输入完成回调，为空时禁止点击输入进度
 * @param inputDisabledText 禁止手动输入进度时，点击的提示信息
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SubjectTrackingBar(
    status: Int,
    total: Int,
    button: String,
    onClickIncrease: () -> Unit,
    modifier: Modifier = Modifier,
    inputDisabledText: String = stringResource(Res.string.subject_track_input_disable_tip),
    onInputChangeConfirm: ((Int) -> Unit)? = null,
    width: Dp = 120.dp,
    strokeWidth: Dp = 28.dp,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.SpaceBetween,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = horizontalArrangement
    ) {
        val inputDialogState = rememberAlertInputDialogState()
        val popupTipState = LocalPopupTipState.current
        val haptic = LocalHapticFeedback.current
        val targetProgress = when {
            total > 0 -> (status / total.toFloat()).coerceIn(0f, 1f)
            status > 0 -> 1f
            else -> 0f
        }
        val animatedProgress by animateFloatAsState(
            targetValue = targetProgress,
            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
            label = "TrackingProgress",
        )

        BgmAlertInputDialog(
            state = inputDialogState,
            onConfirm = {
                onInputChangeConfirm?.invoke(it.value.toIntOrNull() ?: 0)
            }
        )

        Box(
            modifier = Modifier
                .wrapContentWidth()
                .height(strokeWidth)
                .border(ThinBorderStrokeVariant, shape = MaterialTheme.shapes.small)
                .clip(MaterialTheme.shapes.small)
                .clickable(onClick = {
                    if (onInputChangeConfirm != null) inputDialogState.show {
                        it.copy(
                            title = "进度",
                            singleLine = true,
                            onlyNumber = true,
                            value = status.toString(),
                        )
                    } else {
                        popupTipState.showToast(inputDisabledText)
                    }
                }),
            contentAlignment = Alignment.CenterStart
        ) {
            LinearProgressIndicator(
                modifier = Modifier
                    .width(width)
                    .fillMaxHeight(),
                gapSize = 0.dp,
                color = colorCollectionDoneContainer,
                trackColor = colorCollectionDoneContainer.copy(alpha = 0.5f),
                strokeCap = StrokeCap.Square,
                drawStopIndicator = {},
                progress = { animatedProgress }
            )
            Text(
                modifier = Modifier.padding(horizontal = 12.dp),
                text = "${status}/${if (total == 0) "*" else total}",
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = colorCollectionDoneText,
                    fontWeight = FontWeight.Medium
                )
            )
        }

        Box(
            modifier = Modifier
                .padding(start = ContentMargin)
                .height(strokeWidth)
                .border(ButtonDefaults.outlinedButtonBorder(), shape = MaterialTheme.shapes.small)
                .clip(MaterialTheme.shapes.small)
                .clickable(onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClickIncrease()
                })
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = button,
                maxLines = 1,
                modifier = Modifier.basicMarquee(Int.MAX_VALUE, spacing = MarqueeSpacing(ContentMarginHalf)),
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.primary
                )
            )
        }
    }
}

@Preview
@Composable
private fun PreviewSubjectTrackingBar() {
    PreviewColumn {
        SubjectTrackingBar(
            modifier = Modifier.padding(16.dp),
            status = 5,
            total = 12,
            button = "看到 5",
            onClickIncrease = {}
        )
        SubjectTrackingBar(
            modifier = Modifier.padding(16.dp),
            status = 12,
            total = 12,
            button = "看到 12",
            onClickIncrease = {}
        )
        SubjectTrackingBar(
            modifier = Modifier.padding(16.dp),
            status = 5,
            total = 0,
            button = "看到 5",
            onClickIncrease = {}
        )
    }
}
