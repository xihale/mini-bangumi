package top.xihale.bangumi.mini.features.settings.bar.editor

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_home
import top.xihale.bangumi.mini.core_resource.resources.ic_action_close
import top.xihale.bangumi.mini.core_resource.resources.ic_action_delete
import top.xihale.bangumi.mini.core_resource.resources.settings_bar_canvas_add_bottom
import top.xihale.bangumi.mini.core_resource.resources.settings_bar_canvas_add_home
import top.xihale.bangumi.mini.core_resource.resources.settings_bar_canvas_drop_remove
import top.xihale.bangumi.mini.core_resource.resources.settings_bar_canvas_empty_home
import top.xihale.bangumi.mini.core_resource.resources.settings_bar_canvas_pool_title
import top.xihale.bangumi.mini.core_resource.resources.settings_bar_canvas_reject_dup_bottom
import top.xihale.bangumi.mini.core_resource.resources.settings_bar_canvas_reject_dup_home
import top.xihale.bangumi.mini.core_resource.resources.settings_bar_canvas_reject_full
import top.xihale.bangumi.mini.core_resource.resources.settings_bar_canvas_reject_unsupported
import top.xihale.bangumi.mini.core_resource.resources.settings_bar_canvas_tip
import top.xihale.bangumi.mini.core_resource.resources.settings_bar_home_actions
import top.xihale.bangumi.mini.core_resource.resources.settings_bar_remove_item_cd
import top.xihale.bangumi.mini.core_resource.resources.settings_bar_tab
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeSetting
import top.xihale.bangumi.mini.shared.ui.component.layout.adaptive.AdaptiveGrid
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.currentInDarkTheme
import top.xihale.bangumi.mini.shared.ui.theme.semanticColors
import kotlinx.collections.immutable.toPersistentList
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/**
 * 首页与底栏的双色语义配色（亮/暗主题自适应，保证高区分度）
 */
@Immutable
private data class LayoutZonePalette(
    val homeAccent: Color,
    val homeContainer: Color,
    val homeOnContainer: Color,
    val bottomAccent: Color,
    val bottomContainer: Color,
    val bottomOnContainer: Color,
)

@Composable
private fun rememberLayoutZonePalette(): LayoutZonePalette {
    val inDarkTheme = currentInDarkTheme()
    val colorScheme = MaterialTheme.colorScheme
    val semanticColors = MaterialTheme.semanticColors
    return remember(colorScheme, semanticColors, inDarkTheme) {
        LayoutZonePalette(
            homeAccent = colorScheme.primary,
            homeContainer = if (inDarkTheme) {
                colorScheme.primaryContainer
            } else {
                colorScheme.primaryContainer.copy(alpha = 0.72f)
            },
            homeOnContainer = colorScheme.onPrimaryContainer,
            bottomAccent = semanticColors.statusDone,
            bottomContainer = semanticColors.statusDoneContainer,
            bottomOnContainer = semanticColors.statusDone,
        )
    }
}

/**
 * 统一的「迷你手机画布 + 组件池」自由拖拽布局编辑器
 *
 * 底栏与首页快捷入口共用同一套 [LayoutComponent] 组件目录，
 * 以双色语义（首页粉红 / 底栏天青 / 双色渐变表示两处共有）区分位置，
 * 支持 首页 ↔ 底栏 ↔ 组件池 三向任意拖拽与跨区防重复拒收。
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
    val palette = rememberLayoutZonePalette()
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
    val columns = TabTokens.resolveHomeActionColumns(homeTypes.size)

    // 同步最新列表到控制器，供顶层拖拽浮层计算拒收状态
    LaunchedEffect(homeTypes, bottomTypes) {
        controller.syncActiveLists(homeTypes, bottomTypes)
    }

    val latestConfig by rememberUpdatedState(config)
    val latestHomeTypes by rememberUpdatedState(homeTypes)
    val latestBottomTypes by rememberUpdatedState(bottomTypes)
    val latestOnUpdate by rememberUpdatedState(onUpdate)

    LaunchedEffect(homeTypes.size) {
        controller.clearStaleSlots(LayoutZone.HOME_ACTIONS, homeTypes.size)
    }
    LaunchedEffect(bottomTypes.size) {
        controller.clearStaleSlots(LayoutZone.BOTTOM_BAR, bottomTypes.size)
    }

    val finishDrop: (DragPayload) -> Unit = { payload ->
        // 必须基于结束瞬间的坐标判定（endDrag 已清空 dragPayload）
        val dropPoint = controller.pointerInRoot
        val targetZone = controller.hoveredZoneAt(dropPoint)
        if (targetZone != null) {
            val decision = controller.evaluateDrop(
                payload = payload,
                targetZone = targetZone,
                homeTypes = latestHomeTypes,
                bottomTypes = latestBottomTypes,
            )
            if (decision == DropDecision.ALLOW) {
                val count = when (targetZone) {
                    LayoutZone.HOME_ACTIONS -> latestHomeTypes.size
                    LayoutZone.BOTTOM_BAR -> latestBottomTypes.size
                    LayoutZone.POOL -> 0
                }
                val slotIndex = controller.hoveredSlotIndexAt(targetZone, count, dropPoint)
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
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = ContentMargin),
        verticalArrangement = Arrangement.spacedBy(ContentMargin),
    ) {
        PhonePreviewCanvas(
            palette = palette,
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
            palette = palette,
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
 * 迷你手机画布：首页区采用首页色（粉红），底栏区采用底栏色（天青）
 */
@Composable
private fun PhonePreviewCanvas(
    palette: LayoutZonePalette,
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
    val hoveredZone = controller.hoveredZone

    val homeDecision = activePayload?.let {
        controller.evaluateDrop(it, LayoutZone.HOME_ACTIONS, homeTypes, bottomTypes)
    }
    val bottomDecision = activePayload?.let {
        controller.evaluateDrop(it, LayoutZone.BOTTOM_BAR, homeTypes, bottomTypes)
    }

    val homeHovered = hoveredZone == LayoutZone.HOME_ACTIONS && activePayload != null
    val bottomHovered = hoveredZone == LayoutZone.BOTTOM_BAR && activePayload != null

    val homeBorderColor by animateColorAsState(
        when {
            homeHovered && homeDecision == DropDecision.ALLOW -> palette.homeAccent
            homeHovered && homeDecision != DropDecision.ALLOW -> MaterialTheme.colorScheme.error
            homeDecision == DropDecision.ALLOW -> palette.homeAccent.copy(alpha = 0.45f)
            else -> Color.Transparent
        }
    )
    val bottomBorderColor by animateColorAsState(
        when {
            bottomHovered && bottomDecision == DropDecision.ALLOW -> palette.bottomAccent
            bottomHovered && bottomDecision != DropDecision.ALLOW -> MaterialTheme.colorScheme.error
            bottomDecision == DropDecision.ALLOW -> palette.bottomAccent.copy(alpha = 0.45f)
            else -> Color.Transparent
        }
    )
    val homeBgColor by animateColorAsState(
        when {
            homeHovered && homeDecision == DropDecision.ALLOW -> palette.homeContainer.copy(alpha = 0.55f)
            homeHovered && homeDecision != DropDecision.ALLOW -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
            else -> MaterialTheme.colorScheme.surfaceContainer
        }
    )
    val bottomBgColor by animateColorAsState(
        when {
            bottomHovered && bottomDecision == DropDecision.ALLOW -> palette.bottomContainer.copy(alpha = 0.55f)
            bottomHovered && bottomDecision != DropDecision.ALLOW -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        }
    )

    val iconContainerSize = when {
        columns <= 3 -> 56.dp
        columns == 4 -> 50.dp
        else -> 42.dp
    }
    val iconSize = iconContainerSize / 2

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                shape = MaterialTheme.shapes.extraLarge,
            ),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SkeletonHeader()

            // 首页快捷入口投放区（首页色）
            val homeHoveredSlot = if (homeHovered && homeDecision == DropDecision.ALLOW) {
                controller.hoveredHomeSlotIndex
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
                        width = if (activePayload != null && (homeDecision == DropDecision.ALLOW || homeHovered)) 1.5.dp else 0.dp,
                        color = homeBorderColor,
                        shape = MaterialTheme.shapes.large,
                    ),
                shape = MaterialTheme.shapes.large,
                color = homeBgColor,
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
                    ZoneHeaderLabel(
                        text = stringResource(Res.string.settings_bar_home_actions),
                        dotColor = palette.homeAccent,
                    )
                    if (homeTypes.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp),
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
                                    dropHighlightColor = if (isDropTarget) palette.homeContainer else Color.Transparent,
                                    onClick = null,
                                    onDrop = onDrop,
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 6.dp, bottom = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Box {
                                            Box(
                                                modifier = Modifier
                                                    .size(iconContainerSize)
                                                    .background(
                                                        palette.homeContainer,
                                                        MaterialTheme.shapes.medium,
                                                    ),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    painter = painterResource(comp.icon),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(iconSize),
                                                    tint = palette.homeAccent,
                                                )
                                            }
                                            InlineRemoveBadge(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .offset(x = 5.dp, y = (-5).dp),
                                                borderColor = homeBgColor,
                                                onClick = { onRemoveHomeItem(index) },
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

            SkeletonContentRow()

            // 底部导航栏投放区（底栏色）
            val bottomHoveredSlot = if (bottomHovered && bottomDecision == DropDecision.ALLOW) {
                controller.hoveredBottomSlotIndex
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
                        width = if (activePayload != null && (bottomDecision == DropDecision.ALLOW || bottomHovered)) 1.5.dp else 0.dp,
                        color = bottomBorderColor,
                        shape = MaterialTheme.shapes.large,
                    ),
                shape = MaterialTheme.shapes.large,
                color = bottomBgColor,
            ) {
                Column(modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)) {
                    ZoneHeaderLabel(
                        text = stringResource(Res.string.settings_bar_tab) + " (${bottomTypes.size}/$MAX_BOTTOM_BAR_TABS)",
                        dotColor = palette.bottomAccent,
                        modifier = Modifier.padding(start = 4.dp),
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
                                dropHighlightColor = if (isDropTarget) palette.bottomContainer else Color.Transparent,
                                onClick = { onSelectDefaultTab(index) },
                                onDrop = onDrop,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp, bottom = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Box {
                                        Box(
                                            modifier = Modifier
                                                .size(width = 48.dp, height = 28.dp)
                                                .clip(MaterialTheme.shapes.extraSmall)
                                                .background(
                                                    if (selected) palette.bottomContainer
                                                    else Color.Transparent
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                painter = painterResource(comp.icon),
                                                contentDescription = stringResource(comp.label),
                                                modifier = Modifier.size(20.dp),
                                                tint = if (selected) palette.bottomAccent
                                                else palette.bottomAccent.copy(alpha = 0.72f),
                                            )
                                        }
                                        if (bottomTypes.size > 1) {
                                            InlineRemoveBadge(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .offset(x = 5.dp, y = (-5).dp),
                                                borderColor = bottomBgColor,
                                                onClick = { onRemoveBottomItem(index) },
                                            )
                                        }
                                    }
                                    Text(
                                        text = stringResource(comp.label),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) palette.bottomAccent
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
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

@Composable
private fun ZoneHeaderLabel(
    text: String,
    dotColor: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.padding(start = 4.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * 紧贴图标右上角的紧凑删除角标
 */
@Composable
private fun InlineRemoveBadge(
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.size(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .requiredSize(48.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .border(1.5.dp, borderColor, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_action_close),
                    contentDescription = stringResource(Res.string.settings_bar_remove_item_cd),
                    modifier = Modifier.size(9.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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
    dropHighlightColor: Color,
    onClick: (() -> Unit)?,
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
            .background(dropHighlightColor, MaterialTheme.shapes.medium)
            .let { base -> if (onClick != null) base.clickable(onClick = onClick) else base }
            .pointerInput(zone, component.type, index) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { localOffset ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        controller.startDrag(
                            payload = DragPayload(
                                component = component,
                                sourceZone = zone,
                                fromIndex = index,
                            ),
                            initialPointerInRoot = slotRootOffset + localOffset,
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
    }
}

/**
 * 统一组件池：用颜色区分所在区域（无文字角标），并将同时存在于两处的项排在最下面
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UnifiedComponentPool(
    palette: LayoutZonePalette,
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
    val hoveringPool = controller.hoveredZone == LayoutZone.POOL && draggingFromCanvas

    // 排序：未添加(0) → 仅首页(1) → 仅底栏(2) → 两处都有(3)
    val sortedComponents = remember(components, homeTypes, bottomTypes) {
        components.sortedBy { comp ->
            val inHome = comp.type in homeTypes
            val inBottom = comp.type in bottomTypes
            when {
                !inHome && !inBottom -> 0
                inHome && !inBottom -> 1
                !inHome && inBottom -> 2
                else -> 3
            }
        }
    }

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
            .border(1.5.dp, borderColor, MaterialTheme.shapes.large),
        shape = MaterialTheme.shapes.large,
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(Res.string.settings_bar_canvas_pool_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LegendDot(color = palette.homeAccent, label = stringResource(Res.string.global_home))
                        LegendDot(color = palette.bottomAccent, label = stringResource(Res.string.settings_bar_tab))
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                    verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                ) {
                    sortedComponents.forEach { comp ->
                        val inHome = comp.type in homeTypes
                        val inBottom = comp.type in bottomTypes
                        PoolComponentChip(
                            palette = palette,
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

@Composable
private fun LegendDot(
    color: Color,
    label: String,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * 组件池内的单项卡片：纯颜色区分状态（无文字位置角标）
 * - 未分配：中性高亮
 * - 仅首页：首页粉红
 * - 仅底栏：底栏天青
 * - 两处都有：粉红 → 天青 双色渐变
 */
@Composable
private fun PoolComponentChip(
    palette: LayoutZonePalette,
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

    val hasMenu = canAddHome || canAddBottom
    val chipShape = MaterialTheme.shapes.small

    val backgroundModifier = when {
        inHome && inBottom -> Modifier.background(
            brush = Brush.horizontalGradient(listOf(palette.homeContainer, palette.bottomContainer)),
            shape = chipShape,
        )

        inHome -> Modifier.background(palette.homeContainer, chipShape)
        inBottom -> Modifier.background(palette.bottomContainer, chipShape)
        else -> Modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest, chipShape)
    }
    val borderModifier = when {
        inHome && inBottom -> Modifier.border(
            width = 1.dp,
            brush = Brush.horizontalGradient(
                listOf(palette.homeAccent.copy(alpha = 0.45f), palette.bottomAccent.copy(alpha = 0.45f))
            ),
            shape = chipShape,
        )

        inHome -> Modifier.border(1.dp, palette.homeAccent.copy(alpha = 0.4f), chipShape)
        inBottom -> Modifier.border(1.dp, palette.bottomAccent.copy(alpha = 0.4f), chipShape)
        else -> Modifier
    }
    val contentTint = when {
        inHome && inBottom -> MaterialTheme.colorScheme.onSurface
        inHome -> palette.homeOnContainer
        inBottom -> palette.bottomOnContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    val iconTint = when {
        inHome && inBottom -> MaterialTheme.colorScheme.onSurface
        inHome -> palette.homeAccent
        inBottom -> palette.bottomAccent
        else -> MaterialTheme.colorScheme.onSurface
    }

    Box {
        Row(
            modifier = Modifier
                .graphicsLayer { alpha = if (isDraggingThis) 0.3f else 1f }
                .onGloballyPositioned { coords -> itemRootOffset = coords.positionInRoot() }
                .clip(chipShape)
                .then(backgroundModifier)
                .then(borderModifier)
                .clickable(enabled = hasMenu) { menuExpanded = true }
                .pointerInput(component.type) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { localOffset ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            controller.startDrag(
                                payload = DragPayload(
                                    component = component,
                                    sourceZone = LayoutZone.POOL,
                                    fromIndex = -1,
                                ),
                                initialPointerInRoot = itemRootOffset + localOffset,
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
                }
                .padding(horizontal = 11.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(component.icon),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = iconTint,
            )
            Text(
                text = stringResource(component.label),
                style = MaterialTheme.typography.labelMedium,
                color = contentTint,
                maxLines = 1,
            )
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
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
 * 顶层跨区域拖拽浮层：随目标区呈现首页色、底栏色、删除红或拒收原因提示
 */
@Composable
fun CanvasDragOverlay(controller: LayoutCanvasController) {
    val payload = controller.dragPayload ?: return
    val palette = rememberLayoutZonePalette()
    val hoveredZone = controller.hoveredZone
    val decision = hoveredZone?.let {
        controller.evaluateDrop(payload, it, controller.currentHomeTypes, controller.currentBottomTypes)
    }

    val density = LocalDensity.current
    val halfWidthPx = with(density) { 52.dp.roundToPx() }
    val halfHeightPx = with(density) { 26.dp.roundToPx() }

    val removing = hoveredZone == LayoutZone.POOL && payload.sourceZone != LayoutZone.POOL
    val rejected = hoveredZone != null && hoveredZone != LayoutZone.POOL && decision != DropDecision.ALLOW

    val bg = when {
        removing || rejected -> MaterialTheme.colorScheme.errorContainer
        hoveredZone == LayoutZone.HOME_ACTIONS -> palette.homeContainer
        hoveredZone == LayoutZone.BOTTOM_BAR -> palette.bottomContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val fg = when {
        removing || rejected -> MaterialTheme.colorScheme.onErrorContainer
        hoveredZone == LayoutZone.HOME_ACTIONS -> palette.homeAccent
        hoveredZone == LayoutZone.BOTTOM_BAR -> palette.bottomAccent
        else -> MaterialTheme.colorScheme.onSurface
    }
    val rejectLabel = when {
        !rejected -> null
        decision == DropDecision.REJECT_DUPLICATE && hoveredZone == LayoutZone.HOME_ACTIONS ->
            stringResource(Res.string.settings_bar_canvas_reject_dup_home)

        decision == DropDecision.REJECT_DUPLICATE && hoveredZone == LayoutZone.BOTTOM_BAR ->
            stringResource(Res.string.settings_bar_canvas_reject_dup_bottom)

        decision == DropDecision.REJECT_FULL ->
            stringResource(Res.string.settings_bar_canvas_reject_full)

        else -> stringResource(Res.string.settings_bar_canvas_reject_unsupported)
    }

    Surface(
        modifier = Modifier
            .offset {
                val pointer = controller.pointerInRoot
                val containerOffset = controller.containerRootOffset
                IntOffset(
                    x = (pointer.x - containerOffset.x).roundToInt() - halfWidthPx,
                    y = (pointer.y - containerOffset.y).roundToInt() - halfHeightPx,
                )
            }
            .graphicsLayer {
                scaleX = 1.08f
                scaleY = 1.08f
                shadowElevation = 14f
            }
            .border(1.dp, fg.copy(alpha = 0.55f), MaterialTheme.shapes.medium),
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
                painter = painterResource(
                    if (removing) Res.drawable.ic_action_delete
                    else if (rejected) Res.drawable.ic_action_close
                    else payload.component.icon
                ),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = fg,
            )
            Text(
                text = rejectLabel ?: stringResource(payload.component.label),
                style = MaterialTheme.typography.labelLarge,
                color = fg,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SkeletonHeader() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .height(26.dp)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f)),
    )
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
                    .height(22.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.4f)),
            )
        }
    }
}
