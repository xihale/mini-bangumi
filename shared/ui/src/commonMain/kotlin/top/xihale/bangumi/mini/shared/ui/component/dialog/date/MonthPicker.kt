package top.xihale.bangumi.mini.shared.ui.component.dialog.date

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_all
import top.xihale.bangumi.mini.core_resource.resources.global_cancel
import top.xihale.bangumi.mini.core_resource.resources.global_confirm
import top.xihale.bangumi.mini.core_resource.resources.month_picker_month_fmt
import top.xihale.bangumi.mini.core_resource.resources.month_picker_title
import top.xihale.bangumi.mini.core_resource.resources.month_picker_year_fmt
import top.xihale.bangumi.mini.shared.core.utils.currentYear
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.AlertDialogState
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.BgmAlertDialog
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.currentInDarkTheme
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums

@Composable
fun <T> WheelPicker(
    items: List<T>,
    selectedItem: T,
    onItemLabel: @Composable (T) -> String,
    onItemSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    visibleCount: Int = 5,
    itemHeight: Dp = 40.dp,
) {
    require(visibleCount % 2 == 1) { "visibleCount should be odd to have a unique center." }

    val itemHeightPx = with(LocalDensity.current) { itemHeight.toPx() }
    val halfVisible = visibleCount / 2

    val initialIndex = items.indexOf(selectedItem).coerceAtLeast(0)
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = initialIndex,
        initialFirstVisibleItemScrollOffset = 0
    )
    val hapticFeedback = LocalHapticFeedback.current
    val centeredFirstVisibleItemIndex by remember {
        derivedStateOf {
            if (listState.firstVisibleItemScrollOffset > itemHeightPx / 2) {
                listState.firstVisibleItemIndex + 1
            } else {
                listState.firstVisibleItemIndex
            }
        }
    }

    LaunchedEffect(centeredFirstVisibleItemIndex) {
        if (centeredFirstVisibleItemIndex != initialIndex) {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onItemSelected(items[centeredFirstVisibleItemIndex])
        }
    }

    LaunchedEffect(Unit) {
        snapshotFlow { listState.isScrollInProgress }
            .collect { isScrollInProgress ->
                if (!isScrollInProgress) {
                    // 这里避免用户滑动打断 animateScroll 抛出的 CancellationException 终止收集，手动捕获一下
                    try {
                        if (listState.firstVisibleItemScrollOffset > itemHeightPx / 2) {
                            listState.animateScrollToItem(listState.firstVisibleItemIndex + 1, 0)
                        } else {
                            listState.animateScrollToItem(listState.firstVisibleItemIndex, 0)
                        }
                    } catch (_: Exception) {
                    }
                }
            }
    }

    val inDarkTheme = currentInDarkTheme()

    Box(modifier = modifier) {
        // 中心高亮条置于滚轮文字下方，避免深色主题下遮罩压暗前景数字
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .height(itemHeight)
                .clip(MaterialTheme.shapes.medium)
                .background(
                    MaterialTheme.colorScheme.primaryContainer.copy(
                        alpha = if (inDarkTheme) 0.65f else 0.42f,
                    ),
                ),
        )

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
        ) {
            items(halfVisible) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(itemHeight),
                )
            }
            itemsIndexed(items) { index, item ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(itemHeight),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = onItemLabel(item),
                        textAlign = TextAlign.Center,
                        color = if (index == centeredFirstVisibleItemIndex) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        style = if (index == centeredFirstVisibleItemIndex) {
                            MaterialTheme.typography.titleMedium.tabularNums().copy(fontWeight = FontWeight.SemiBold)
                        } else {
                            MaterialTheme.typography.bodyMedium.tabularNums()
                        },
                    )
                }
            }
            items(halfVisible) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(itemHeight),
                )
            }
        }
    }
}

/**
 * 年月滚轮选择弹窗，统一使用 `strings.xml` 文案、等宽数字与胶囊按钮。
 *
 * @param dialogState 弹窗显示状态。
 * @param currentMonth 初始月份（0 表示全部）。
 * @param currentYear 初始年份（0 表示全部）。
 * @param onConfirm 确认选择回调，参数依次为年份与月份。
 * @param wheelHeight 滚轮总高度。
 * @param wheelVisibleCount 滚轮可见行数（需为奇数）。
 */
@Composable
fun MonthPicker(
    dialogState: AlertDialogState,
    currentMonth: Int,
    currentYear: Int,
    onConfirm: (Int, Int) -> Unit,
    wheelHeight: Dp = 200.dp,
    wheelVisibleCount: Int = 5,
) {
    var month by remember { mutableStateOf(currentMonth) }
    var year by remember { mutableStateOf(currentYear) }
    val years = remember {
        buildList {
            add(0)
            addAll((1970..currentYear() + 5).reversed())
        }
    }
    val months = remember { (0..12).toList() }

    BgmAlertDialog(
        state = dialogState,
        title = {
            Text(
                modifier = Modifier.padding(vertical = 8.dp),
                text = stringResource(Res.string.month_picker_title),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(wheelHeight),
                horizontalArrangement = Arrangement.spacedBy(ContentMargin),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WheelPicker(
                    modifier = Modifier.weight(1f),
                    items = years,
                    selectedItem = year,
                    onItemSelected = { year = it },
                    visibleCount = wheelVisibleCount,
                    itemHeight = wheelHeight / wheelVisibleCount,
                    onItemLabel = {
                        if (it == 0) stringResource(Res.string.global_all)
                        else stringResource(Res.string.month_picker_year_fmt, it)
                    }
                )

                WheelPicker(
                    modifier = Modifier.weight(1f),
                    items = months,
                    selectedItem = month,
                    onItemSelected = { month = it },
                    visibleCount = wheelVisibleCount,
                    itemHeight = wheelHeight / wheelVisibleCount,
                    onItemLabel = {
                        if (it == 0) stringResource(Res.string.global_all)
                        else stringResource(Res.string.month_picker_month_fmt, it)
                    }
                )
            }
        },
        cancel = {
            TextButton(
                shape = MaterialTheme.shapes.small,
                onClick = {
                    month = currentMonth
                    year = currentYear
                    dialogState.dismiss()
                }
            ) {
                Text(text = stringResource(Res.string.global_cancel))
            }
        },
        confirm = {
            Button(
                shape = MaterialTheme.shapes.small,
                onClick = {
                    onConfirm(year, month)
                    dialogState.dismiss()
                }
            ) {
                Text(text = stringResource(Res.string.global_confirm))
            }
        }
    )
}
