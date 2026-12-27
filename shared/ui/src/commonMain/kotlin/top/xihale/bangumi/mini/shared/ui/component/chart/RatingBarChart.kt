package top.xihale.bangumi.mini.shared.ui.component.chart

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.subject_score_empty
import top.xihale.bangumi.mini.core_resource.resources.subject_score_format
import top.xihale.bangumi.mini.shared.core.utils.toFixed
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.kts.isMediumScreen
import top.xihale.bangumi.mini.shared.ui.kts.isSmallScreen
import kotlinx.collections.immutable.ImmutableMap
import org.jetbrains.compose.resources.stringResource

@Composable
fun RatingBarChart(
    rating: ImmutableMap<Int, Int>,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(
            when {
                isSmallScreen -> ContentMargin
                isMediumScreen -> ContentMargin * 2
                else -> ContentMargin * 4
            }
        ),
        verticalAlignment = Alignment.Bottom
    ) {
        val maxCount = remember(rating) { (rating.values.maxOrNull() ?: 1).coerceAtLeast(1) }
        val totalCount = remember(rating) { rating.values.sum() }
        val ratingMap = remember(rating) {
            rating.entries.sortedByDescending { it.key }
        }

        ratingMap.forEach { (score, count) ->
            val tooltipState = rememberTooltipState(isPersistent = false)
            val percent = if (totalCount == 0) 0.0 else count / totalCount.toDouble() * 100
            val tipText = if (percent == 0.0) stringResource(Res.string.subject_score_empty) else {
                stringResource(
                    Res.string.subject_score_format,
                    percent.toFixed(2).toString(),
                    totalCount
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                TooltipBox(
                    state = tooltipState,
                    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above, 4.dp),
                    tooltip = {
                        PlainTooltip(
                            modifier = Modifier.padding(horizontal = ContentMargin),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            shape = MaterialTheme.shapes.small,
                            shadowElevation = 1.dp
                        ) {
                            Text(
                                modifier = Modifier.padding(ContentMarginHalf),
                                text = tipText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                ) {
                    var isPressed by remember { mutableStateOf(false) }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight()
                            .graphicsLayer { alpha = if (isPressed) 0.75f else 1f }
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onPress = {
                                        isPressed = true
                                        try {
                                            awaitRelease()
                                        } finally {
                                            isPressed = false
                                        }
                                    }
                                )
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        val ratio = (count.toFloat() / maxCount).coerceIn(0f, 1f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(ratio)
                                    .background(MaterialTheme.colorScheme.primary)
                                    .align(Alignment.BottomCenter)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = score.toString(),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}
