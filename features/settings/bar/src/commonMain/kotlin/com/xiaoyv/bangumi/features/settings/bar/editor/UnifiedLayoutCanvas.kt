package com.xiaoyv.bangumi.features.settings.bar.editor

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.xiaoyv.bangumi.core_resource.resources.Res
import com.xiaoyv.bangumi.core_resource.resources.ic_action_close
import com.xiaoyv.bangumi.core_resource.resources.ic_action_delete
import com.xiaoyv.bangumi.core_resource.resources.ic_action_undo
import com.xiaoyv.bangumi.core_resource.resources.settings_bar_appearance
import com.xiaoyv.bangumi.core_resource.resources.settings_bar_canvas_add_bottom
import com.xiaoyv.bangumi.core_resource.resources.settings_bar_canvas_add_home
import com.xiaoyv.bangumi.core_resource.resources.settings_bar_canvas_badge_both
import com.xiaoyv.bangumi.core_resource.resources.settings_bar_canvas_badge_bottom
import com.xiaoyv.bangumi.core_resource.resources.settings_bar_canvas_badge_home
import com.xiaoyv.bangumi.core_resource.resources.settings_bar_canvas_drop_remove
import com.xiaoyv.bangumi.core_resource.resources.settings_bar_canvas_empty_home
import com.xiaoyv.bangumi.core_resource.resources.settings_bar_canvas_pool_title
import com.xiaoyv.bangumi.core_resource.resources.settings_bar_canvas_tip
import com.xiaoyv.bangumi.core_resource.resources.settings_bar_editor_reset
import com.xiaoyv.bangumi.core_resource.resources.settings_bar_home_action_columns
import com.xiaoyv.bangumi.core_resource.resources.settings_bar_home_actions
import com.xiaoyv.bangumi.core_resource.resources.settings_bar_tab
import com.xiaoyv.bangumi.shared.core.types.settings.SettingBottomBarAppearance
import com.xiaoyv.bangumi.shared.data.model.response.bgm.ComposeSetting
import com.xiaoyv.bangumi.shared.ui.component.layout.adaptive.AdaptiveGrid
import com.xiaoyv.bangumi.shared.ui.composition.TabTokens
import com.xiaoyv.bangumi.shared.ui.theme.ContentMargin
import com.xiaoyv.bangumi.shared.ui.theme.ContentMarginHalf
import kotlinx.collections.immutable.toPersistentList
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/**
 * 统一的「迷你手机画布 + 组件池」自由拖拽布局编辑器
 *
 * 底栏与首页快捷入口共用同一套 [LayoutComponent] 组件目录，
 * 支持 首页 ↔ 底栏 ↔ 组件池 三向任意拖拽重排、跨区移动、添加与删除。
 *
 * @param config 当前底栏与主页配置
 * @param controller 跨区域拖拽控制器
 * @param onUpdate 配置变更回调
 */
@Composable
fun UnifiedLayoutCanvas(
    config: ComposeSetting.HomeTabConfig,
    controller: LayoutCanvasController,
    onUpdate: (ComposeSetting.HomeTabConfig) -> Unit,
    modifier: Modifier = Modifier,
) {
    val components = remember { buildLayoutComponents() }
    val componentMap = remember(components) { components.associateBy { it.type } }
    val bottomValidTypes = remember(components) {
        components.filter { it.allowInBottomBar }.map { it.type }.toSet()
    }
    val homeValidTypes = remember(components) {
        components.filter { it.allowInHomeActions }.map { it.type }.toSet()
    }

    val homeTypes = remember(config.homeActions, homeValidTypes) {
        config.homeActions.filter { it in homeValidTypes }
    }
    val bottomTypes = remember(config, bottomValidTypes) {
        config.activeBottomTabTypes(bottomValidTypes)
    }
    val defaultIndex = config.defaultSelected.coerceIn(0, bottomTypes.lastIndex)
    val columns = config.homeActionColumns.coerceIn(2, 6)

    val latestConfig by rememberUpdatedState(config)
    val latestOnUpdate by rememberUpdatedState(onUpdate)

    LaunchedEffect(homeTypes.size) {
        controller.clearStaleSlots(LayoutZone.HOME_ACTIONS, homeTypes.size)
    }
    LaunchedEffect(bottomTypes.size) {
        controller.clearStaleSlots(LayoutZone.BOTTOM_BAR, bottomTypes.size)
    }

    val finishDrop: (DragPayload) -> Unit = { payload ->
        val targetZone = controller.hoveredZone()
        if (targetZone != null && controller.canDropInto(payload, targetZone, bottomTypes.size)) {
            val count = when (targetZone) {
                LayoutZone.HOME_ACTIONS -> homeTypes.size
                LayoutZone.BOTTOM_BAR -> bottomTypes.size
                LayoutZone.POOL -> 0
            }
            val slotIndex = controller.hoveredSlotIndex(targetZone, count)
            val updated = applyCanvasDrop(
                config = latestConfig,
                payload = payload,
                targetZone = targetZone,
                targetIndex = slotIndex,
                bottomValidTypes = bottomValidTypes,
                homeValidTypes = homeValidTypes,
            )
            latestOnUpdate(updated)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = ContentMargin),
        verticalArrangement = Arrangement.spacedBy(ContentMargin),
    ) {
        CanvasToolbar(
            appearance = config.appearance,
            columns = columns,
            onAppearanceChange = { onUpdate(config.copy(appearance = it)) },
            onColumnsChange = { onUpdate(config.copy(homeActionColumns = it)) },
            onReset = { onUpdate(ComposeSetting.HomeTabConfig.Default) },
        )

        PhonePreviewCanvas(
            homeTypes = homeTypes,
            bottomTypes = bottomTypes,
            defaultIndex = defaultIndex,
            columns = columns,
            componentMap = componentMap,
            controller = controller,
            onSelectDefaultTab = { index -> onUpdate(config.copy(defaultSelected = index)) },
            onRemoveHomeItem = { index ->
                val updated = homeTypes.toMutableList().apply { removeAt(index) }
                onUpdate(config.copy(homeActions = updated.toPersistentList()))
            },
            onRemoveBottomItem = { index ->
                if (bottomTypes.size > 1) {
                    val updated = bottomTypes.toMutableList().apply { removeAt(index) }
                    onUpdate(config.withBottomTabTypes(updated, bottomValidTypes))
                }
            },
            onDrop = finishDrop,
        )

        UnifiedComponentPool(
            components = components,
            homeTypes = homeTypes,
            bottomTypes = bottomTypes,
            controller = controller,
            onAddToHome = { type ->
                if (type !in homeTypes) {
                    onUpdate(config.copy(homeActions = (homeTypes + type).toPersistentList()))
                }
            },
            onAddToBottom = { type ->
                if (type !in bottomTypes && bottomTypes.size < MAX_BOTTOM_BAR_TABS) {
                    onUpdate(config.withBottomTabTypes(bottomTypes + type, bottomValidTypes))
                }
            },
            onDrop = finishDrop,
        )

        Text(
            text = stringResource(Res.string.settings_bar_canvas_tip),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

/**
 * 顶部紧凑控制条：外观切换、列数选择与恢复默认
 */
@Composable
private fun CanvasToolbar(
    appearance: Int,
    columns: Int,
    onAppearanceChange: (Int) -> Unit,
    onColumnsChange: (Int) -> Unit,
    onReset: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(Res.string.settings_bar_appearance),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    SingleChoiceSegmentedButtonRow {
                        val items = TabTokens.settingBottomBarAppearanceItems
                        items.forEachIndexed { index, item ->
                            SegmentedButton(
                                selected = item.type == appearance,
                                onClick = { onAppearanceChange(item.type) },
                                shape = SegmentedButtonDefaults.itemShape(index, items.size),
                                icon = {},
                            ) {
                                Text(
                                    text = item.displayText(),
                                    maxLines = 1,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onReset,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_action_undo),
                            contentDescription = stringResource(Res.string.settings_bar_editor_reset),
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(Res.string.settings_bar_home_action_columns),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SingleChoiceSegmentedButtonRow {
                    val options = TabTokens.homeActionColumnsItems
                    options.forEachIndexed { index, option ->
                        SegmentedButton(
                            selected = option.type == columns,
                            onClick = { onColumnsChange(option.type) },
                            shape = SegmentedButtonDefaults.itemShape(index, options.size),
                            icon = {},
                        ) {
                            Text(
                                text = option.labelText,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 迷你手机画布：同时呈现「首页快捷入口」与「底部导航栏」，两者之间可直接互拖
 */
@Composable
private fun PhonePreviewCanvas(
    homeTypes: List<String>,
    bottomTypes: List<String>,
    defaultIndex: Int,
    columns: Int,
    componentMap: Map<String, LayoutComponent>,
    controller: LayoutCanvasController,
    onSelectDefaultTab: (Int) -> Unit,
    onRemoveHomeItem: (Int) -> Unit,
    onRemoveBottomItem: (Int) -> Unit,
    onDrop: (DragPayload) -> Unit,
) {
    val activePayload = controller.dragPayload
    val hoveredZone = controller.hoveredZone()

    val homeAccepts = activePayload != null &&
        controller.canDropInto(activePayload, LayoutZone.HOME_ACTIONS, bottomTypes.size)
    val bottomAccepts = activePayload != null &&
        controller.canDropInto(activePayload, LayoutZone.BOTTOM_BAR, bottomTypes.size)

    val homeBorderColor by animateColorAsState(
        when {
            hoveredZone == LayoutZone.HOME_ACTIONS && homeAccepts -> MaterialTheme.colorScheme.primary
            homeAccepts -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        }
    )
    val bottomBorderColor by animateColorAsState(
        when {
            hoveredZone == LayoutZone.BOTTOM_BAR && bottomAccepts -> MaterialTheme.colorScheme.primary
            bottomAccepts -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        }
    )

    val iconContainerSize = when {
        columns <= 2 -> 64.dp
        columns == 3 -> 56.dp
        columns == 4 -> 50.dp
        else -> 42.dp
    }
    val iconSize = iconContainerSize / 2

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(28.dp)),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(ContentMarginHalf + 2.dp),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            // 弱化模拟：顶部搜索栏与轮播
            SkeletonHeader()

            // 首页快捷入口投放区
            val homeHoveredSlot = if (homeAccepts) {
                controller.hoveredSlotIndex(LayoutZone.HOME_ACTIONS, homeTypes.size)
            } else null

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coords ->
                        val pos = coords.positionInRoot()
                        controller.registerZoneBounds(
                            LayoutZone.HOME_ACTIONS,
                            Rect(pos.x, pos.y, pos.x + coords.size.width, pos.y + coords.size.height),
                        )
                    }
                    .border(
                        width = if (hoveredZone == LayoutZone.HOME_ACTIONS && homeAccepts) 2.dp else 1.dp,
                        color = homeBorderColor,
                        shape = RoundedCornerShape(18.dp),
                    ),
                shape = RoundedCornerShape(18.dp),
                color = if (hoveredZone == LayoutZone.HOME_ACTIONS && homeAccepts) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
            ) {
                Column(modifier = Modifier.padding(ContentMarginHalf)) {
                    Text(
                        text = stringResource(Res.string.settings_bar_home_actions),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
                    )
                    if (homeTypes.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(68.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(Res.string.settings_bar_canvas_empty_home),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        AdaptiveGrid(
                            minColumnWidth = 40.dp,
                            fixedColumnCount = columns,
                            horizontalSpacing = 4.dp,
                            verticalSpacing = ContentMarginHalf,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            homeTypes.forEachIndexed { index, type ->
                                val comp = componentMap[type] ?: return@forEachIndexed
                                val isDraggingThis = activePayload?.let {
                                    it.sourceZone == LayoutZone.HOME_ACTIONS && it.fromIndex == index
                                } == true
                                val isDropTarget = homeHoveredSlot == index && !isDraggingThis

                                DraggableCanvasSlot(
                                    zone = LayoutZone.HOME_ACTIONS,
                                    index = index,
                                    component = comp,
                                    controller = controller,
                                    isDraggingThis = isDraggingThis,
                                    isDropTarget = isDropTarget,
                                    canRemove = true,
                                    onClick = {},
                                    onRemove = { onRemoveHomeItem(index) },
                                    onDrop = onDrop,
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(iconContainerSize)
                                                .background(
                                                    MaterialTheme.colorScheme.secondaryContainer,
                                                    MaterialTheme.shapes.medium,
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                painter = painterResource(comp.icon),
                                                contentDescription = null,
                                                modifier = Modifier.size(iconSize),
                                                tint = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                        Text(
                                            text = stringResource(comp.label),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 弱化模拟：内容卡片区域
            SkeletonContentRow()

            // 底部导航栏投放区
            val bottomHoveredSlot = if (bottomAccepts) {
                controller.hoveredSlotIndex(LayoutZone.BOTTOM_BAR, bottomTypes.size)
            } else null

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coords ->
                        val pos = coords.positionInRoot()
                        controller.registerZoneBounds(
                            LayoutZone.BOTTOM_BAR,
                            Rect(pos.x, pos.y, pos.x + coords.size.width, pos.y + coords.size.height),
                        )
                    }
                    .border(
                        width = if (hoveredZone == LayoutZone.BOTTOM_BAR && bottomAccepts) 2.dp else 1.dp,
                        color = bottomBorderColor,
                        shape = RoundedCornerShape(22.dp),
                    ),
                shape = RoundedCornerShape(22.dp),
                color = if (hoveredZone == LayoutZone.BOTTOM_BAR && bottomAccepts) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
            ) {
                Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)) {
                    Text(
                        text = stringResource(Res.string.settings_bar_tab) + " (${bottomTypes.size}/$MAX_BOTTOM_BAR_TABS)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 8.dp, bottom = 2.dp),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        bottomTypes.forEachIndexed { index, type ->
                            val comp = componentMap[type] ?: return@forEachIndexed
                            val selected = index == defaultIndex
                            val isDraggingThis = activePayload?.let {
                                it.sourceZone == LayoutZone.BOTTOM_BAR && it.fromIndex == index
                            } == true
                            val isDropTarget = bottomHoveredSlot == index && !isDraggingThis

                            DraggableCanvasSlot(
                                modifier = Modifier.weight(1f),
                                zone = LayoutZone.BOTTOM_BAR,
                                index = index,
                                component = comp,
                                controller = controller,
                                isDraggingThis = isDraggingThis,
                                isDropTarget = isDropTarget,
                                canRemove = bottomTypes.size > 1,
                                onClick = { onSelectDefaultTab(index) },
                                onRemove = { onRemoveBottomItem(index) },
                                onDrop = onDrop,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 44.dp, height = 26.dp)
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(
                                                if (selected) {
                                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                                                } else {
                                                    Color.Transparent
                                                }
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            painter = painterResource(comp.icon),
                                            contentDescription = stringResource(comp.label),
                                            modifier = Modifier.size(19.dp),
                                            tint = if (selected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                        )
                                    }
                                    Text(
                                        text = stringResource(comp.label),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 画布内通用可拖拽槽位（首页与底栏共用同一套交互实现）
 */
@Composable
private fun DraggableCanvasSlot(
    zone: LayoutZone,
    index: Int,
    component: LayoutComponent,
    controller: LayoutCanvasController,
    isDraggingThis: Boolean,
    isDropTarget: Boolean,
    canRemove: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    onDrop: (DragPayload) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    var slotRootOffset by remember { mutableStateOf(Offset.Zero) }
    val latestDrop by rememberUpdatedState(onDrop)

    Box(
        modifier = modifier
            .graphicsLayer { alpha = if (isDraggingThis) 0.25f else 1f }
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                slotRootOffset = pos
                controller.registerSlotBounds(
                    zone,
                    index,
                    Rect(pos.x, pos.y, pos.x + coords.size.width, pos.y + coords.size.height),
                )
            }
            .clip(MaterialTheme.shapes.medium)
            .background(
                if (isDropTarget) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                } else {
                    Color.Transparent
                }
            )
            .clickable(onClick = onClick)
            .pointerInput(zone, component.type, index) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { localOffset ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        controller.startDrag(
                            DragPayload(
                                component = component,
                                sourceZone = zone,
                                fromIndex = index,
                                pointerInRoot = slotRootOffset + localOffset,
                            )
                        )
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        controller.moveDragBy(dragAmount)
                    },
                    onDragEnd = {
                        controller.endDrag()?.let(latestDrop)
                    },
                    onDragCancel = {
                        controller.cancelDrag()
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        content()

        if (canRemove) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 1.dp, end = 2.dp)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .border(1.dp, MaterialTheme.colorScheme.surface, CircleShape)
                    .clickable(onClick = onRemove),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_action_close),
                    contentDescription = null,
                    modifier = Modifier.size(10.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * 统一组件池：既是所有可用入口的拖拽源，也是画布组件的「松手移除」回收区
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UnifiedComponentPool(
    components: List<LayoutComponent>,
    homeTypes: List<String>,
    bottomTypes: List<String>,
    controller: LayoutCanvasController,
    onAddToHome: (String) -> Unit,
    onAddToBottom: (String) -> Unit,
    onDrop: (DragPayload) -> Unit,
) {
    val activePayload = controller.dragPayload
    val draggingFromCanvas = activePayload != null && activePayload.sourceZone != LayoutZone.POOL
    val hoveringPool = controller.hoveredZone() == LayoutZone.POOL && draggingFromCanvas

    val containerColor by animateColorAsState(
        when {
            hoveringPool -> MaterialTheme.colorScheme.errorContainer
            draggingFromCanvas -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
            else -> MaterialTheme.colorScheme.surfaceContainer
        }
    )
    val borderColor by animateColorAsState(
        when {
            hoveringPool -> MaterialTheme.colorScheme.error
            draggingFromCanvas -> MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
            else -> Color.Transparent
        }
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                controller.registerZoneBounds(
                    LayoutZone.POOL,
                    Rect(pos.x, pos.y, pos.x + coords.size.width, pos.y + coords.size.height),
                )
            }
            .border(1.5.dp, borderColor, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(ContentMargin),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            if (draggingFromCanvas) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_action_delete),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    Text(
                        text = stringResource(Res.string.settings_bar_canvas_drop_remove),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            } else {
                Text(
                    text = stringResource(Res.string.settings_bar_canvas_pool_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                    verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                ) {
                    components.forEach { comp ->
                        val inHome = comp.type in homeTypes
                        val inBottom = comp.type in bottomTypes
                        PoolComponentChip(
                            component = comp,
                            inHome = inHome,
                            inBottom = inBottom,
                            canAddHome = comp.allowInHomeActions && !inHome,
                            canAddBottom = comp.allowInBottomBar && !inBottom && bottomTypes.size < MAX_BOTTOM_BAR_TABS,
                            controller = controller,
                            onAddToHome = { onAddToHome(comp.type) },
                            onAddToBottom = { onAddToBottom(comp.type) },
                            onDrop = onDrop,
                        )
                    }
                }
            }
        }
    }
}

/**
 * 组件池内的单项卡片：长按拖入首页/底栏，轻点弹出快捷添加菜单
 */
@Composable
private fun PoolComponentChip(
    component: LayoutComponent,
    inHome: Boolean,
    inBottom: Boolean,
    canAddHome: Boolean,
    canAddBottom: Boolean,
    controller: LayoutCanvasController,
    onAddToHome: () -> Unit,
    onAddToBottom: () -> Unit,
    onDrop: (DragPayload) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    var itemRootOffset by remember { mutableStateOf(Offset.Zero) }
    var menuExpanded by remember { mutableStateOf(false) }
    val latestDrop by rememberUpdatedState(onDrop)

    val isDraggingThis = controller.dragPayload?.let {
        it.sourceZone == LayoutZone.POOL && it.component.type == component.type
    } == true

    val badgeText = when {
        inHome && inBottom -> stringResource(Res.string.settings_bar_canvas_badge_both)
        inHome -> stringResource(Res.string.settings_bar_canvas_badge_home)
        inBottom -> stringResource(Res.string.settings_bar_canvas_badge_bottom)
        else -> null
    }
    val hasMenu = canAddHome || canAddBottom

    Box {
        Surface(
            modifier = Modifier
                .graphicsLayer { alpha = if (isDraggingThis) 0.3f else 1f }
                .onGloballyPositioned { coords -> itemRootOffset = coords.positionInRoot() }
                .clip(MaterialTheme.shapes.small)
                .clickable(enabled = hasMenu) { menuExpanded = true }
                .pointerInput(component.type) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { localOffset ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            controller.startDrag(
                                DragPayload(
                                    component = component,
                                    sourceZone = LayoutZone.POOL,
                                    fromIndex = -1,
                                    pointerInRoot = itemRootOffset + localOffset,
                                )
                            )
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            controller.moveDragBy(dragAmount)
                        },
                        onDragEnd = {
                            controller.endDrag()?.let(latestDrop)
                        },
                        onDragCancel = {
                            controller.cancelDrag()
                        },
                    )
                },
            shape = MaterialTheme.shapes.small,
            color = if (badgeText != null) {
                MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f)
            } else {
                MaterialTheme.colorScheme.secondaryContainer
            },
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(component.icon),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = if (badgeText != null) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                )
                Text(
                    text = stringResource(component.label),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (badgeText != null) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    },
                    maxLines = 1,
                )
                if (badgeText != null) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
        ) {
            if (canAddHome) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.settings_bar_canvas_add_home)) },
                    onClick = {
                        menuExpanded = false
                        onAddToHome()
                    },
                )
            }
            if (canAddBottom) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.settings_bar_canvas_add_bottom)) },
                    onClick = {
                        menuExpanded = false
                        onAddToBottom()
                    },
                )
            }
        }
    }
}

/**
 * 顶层跨区域拖拽浮层（跟随手指，不被画布或滚动容器裁剪）
 */
@Composable
fun CanvasDragOverlay(controller: LayoutCanvasController) {
    val payload = controller.dragPayload ?: return
    val removing = controller.hoveredZone() == LayoutZone.POOL &&
        payload.sourceZone != LayoutZone.POOL
    val density = LocalDensity.current
    val halfWidthPx = with(density) { 48.dp.roundToPx() }
    val halfHeightPx = with(density) { 26.dp.roundToPx() }

    val localX = (payload.pointerInRoot.x - controller.containerRootOffset.x).roundToInt() - halfWidthPx
    val localY = (payload.pointerInRoot.y - controller.containerRootOffset.y).roundToInt() - halfHeightPx

    val bg = if (removing) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
    val fg = if (removing) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer

    Surface(
        modifier = Modifier
            .offset { IntOffset(localX, localY) }
            .graphicsLayer {
                scaleX = 1.08f
                scaleY = 1.08f
                shadowElevation = 14f
            },
        shape = MaterialTheme.shapes.medium,
        color = bg,
        tonalElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(payload.component.icon),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = fg,
            )
            Text(
                text = stringResource(payload.component.label),
                style = MaterialTheme.typography.labelLarge,
                color = fg,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SkeletonHeader() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(72.dp)
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            )
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        )
    }
}

@Composable
private fun SkeletonContentRow() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        repeat(3) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f)),
            )
        }
    }
}
