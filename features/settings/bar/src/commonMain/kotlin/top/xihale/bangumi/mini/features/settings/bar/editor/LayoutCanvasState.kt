package top.xihale.bangumi.mini.features.settings.bar.editor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import top.xihale.bangumi.mini.shared.core.types.FeatureType
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeSetting
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens
import kotlinx.collections.immutable.toPersistentList
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import kotlin.math.hypot

const val MAX_BOTTOM_BAR_TABS = 5

/**
 * 统一布局编辑器中的功能区域
 */
enum class LayoutZone {
    HOME_ACTIONS,
    BOTTOM_BAR,
    POOL,
}

/**
 * 同构的功能组件定义（底栏与首页快捷入口共享同一份组件模型）
 *
 * @param type 功能标识（[FeatureType]）
 * @param label 显示名称资源
 * @param icon 图标资源
 * @param allowInBottomBar 是否可放入底部导航栏
 * @param allowInHomeActions 是否可放入首页快捷入口
 */
@Immutable
data class LayoutComponent(
    val type: String,
    val label: StringResource,
    val icon: DrawableResource,
    val allowInBottomBar: Boolean,
    val allowInHomeActions: Boolean,
)

/**
 * 正在拖动的组件快照
 *
 * @param component 被拖动的组件
 * @param sourceZone 来源区域
 * @param fromIndex 若来源为画布区域，则为原始下标；组件池为 -1
 */
@Immutable
data class DragPayload(
    val component: LayoutComponent,
    val sourceZone: LayoutZone,
    val fromIndex: Int,
)

/**
 * 从 [TabTokens] 构建同构的功能组件目录，保证底栏、首页与编辑器单一数据源
 */
fun buildLayoutComponents(): List<LayoutComponent> {
    val bottomTabs = TabTokens.mainTabFeatureItems.values
        .filter { it.type != FeatureType.TYPE_UNSET }
        .associateBy { it.type }
    val homeActions = TabTokens.mainHomeActions
        .associateBy { it.type.toString() }

    val orderedTypes = (bottomTabs.keys + homeActions.keys).distinct()
    return orderedTypes.mapNotNull { type ->
        val bottom = bottomTabs[type]
        val home = homeActions[type]
        val label = home?.label ?: bottom?.label ?: return@mapNotNull null
        val icon = home?.icon ?: bottom?.icon ?: return@mapNotNull null
        LayoutComponent(
            type = type,
            label = label,
            icon = icon,
            allowInBottomBar = bottom != null,
            allowInHomeActions = home != null,
        )
    }
}

/**
 * 读取当前底栏启用的 Tab 类型列表（排除隐藏与失效项）
 */
fun ComposeSetting.HomeTabConfig.activeBottomTabTypes(
    validTypes: Set<String>,
): List<String> {
    val raw = listOf(tab1, tab2, tab3, tab4, tab5)
        .filter { it != FeatureType.TYPE_UNSET && it in validTypes }
    return raw.ifEmpty { listOf(FeatureType.TYPE_PROFILE) }
}

/**
 * 将新的底栏 Tab 列表写回配置，并尽量保持冷启动默认项跟随原 Tab
 *
 * @param newTypes 新的底栏类型列表
 * @param validTypes 允许放入底栏的类型集合
 */
fun ComposeSetting.HomeTabConfig.withBottomTabTypes(
    newTypes: List<String>,
    validTypes: Set<String>,
): ComposeSetting.HomeTabConfig {
    val oldActive = activeBottomTabTypes(validTypes)
    val oldDefaultType = oldActive.getOrNull(defaultSelected)
    val sanitized = newTypes.filter { it in validTypes }.distinct().take(MAX_BOTTOM_BAR_TABS)
        .ifEmpty { listOf(FeatureType.TYPE_PROFILE) }
    val newDefaultIndex = sanitized.indexOf(oldDefaultType).takeIf { it >= 0 }
        ?: defaultSelected.coerceIn(0, sanitized.lastIndex)

    return copy(
        defaultSelected = newDefaultIndex,
        tab1 = sanitized.getOrNull(0) ?: FeatureType.TYPE_UNSET,
        tab2 = sanitized.getOrNull(1) ?: FeatureType.TYPE_UNSET,
        tab3 = sanitized.getOrNull(2) ?: FeatureType.TYPE_UNSET,
        tab4 = sanitized.getOrNull(3) ?: FeatureType.TYPE_UNSET,
        tab5 = sanitized.getOrNull(4) ?: FeatureType.TYPE_UNSET,
    )
}

/**
 * 拖放判定结果
 */
enum class DropDecision {
    /** 允许投放 */
    ALLOW,

    /** 目标区域已存在相同组件，拒绝重复投放 */
    REJECT_DUPLICATE,

    /** 底栏已达到上限（5 项） */
    REJECT_FULL,

    /** 该组件不支持放入目标区域 */
    REJECT_UNSUPPORTED,
}

/**
 * 统一的跨区域拖拽控制器（支持 首页 ↔ 底栏 ↔ 组件池 三向任意拖拽）
 */
class LayoutCanvasController {
    var dragPayload by mutableStateOf<DragPayload?>(null)
        private set

    var pointerInRoot by mutableStateOf(Offset.Zero)
        private set

    var containerRootOffset by mutableStateOf(Offset.Zero)

    var currentHomeTypes by mutableStateOf<List<String>>(emptyList())
        private set

    var currentBottomTypes by mutableStateOf<List<String>>(emptyList())
        private set

    fun syncActiveLists(homeTypes: List<String>, bottomTypes: List<String>) {
        currentHomeTypes = homeTypes
        currentBottomTypes = bottomTypes
    }

    private val zoneBounds = mutableStateMapOf<LayoutZone, Rect>()
    private val slotBounds = mutableStateMapOf<Pair<LayoutZone, Int>, Rect>()

    /**
     * 当前是否处于拖拽中（用于锁定页面纵向滚动）
     */
    val isDragging: Boolean
        get() = dragPayload != null

    fun registerZoneBounds(zone: LayoutZone, rect: Rect) {
        zoneBounds[zone] = rect
    }

    fun registerSlotBounds(zone: LayoutZone, index: Int, rect: Rect) {
        slotBounds[zone to index] = rect
    }

    fun clearStaleSlots(zone: LayoutZone, validCount: Int) {
        val stale = slotBounds.keys.filter { it.first == zone && it.second >= validCount }
        stale.forEach { slotBounds.remove(it) }
    }

    /**
     * 评估指定组件是否允许投放到目标区域（含跨区重复拒收与容量检查）
     */
    fun evaluateDrop(
        payload: DragPayload,
        targetZone: LayoutZone,
        homeTypes: List<String>,
        bottomTypes: List<String>,
    ): DropDecision {
        val type = payload.component.type
        return when (targetZone) {
            LayoutZone.HOME_ACTIONS -> when {
                !payload.component.allowInHomeActions -> DropDecision.REJECT_UNSUPPORTED
                payload.sourceZone != LayoutZone.HOME_ACTIONS && type in homeTypes -> DropDecision.REJECT_DUPLICATE
                else -> DropDecision.ALLOW
            }

            LayoutZone.BOTTOM_BAR -> when {
                !payload.component.allowInBottomBar -> DropDecision.REJECT_UNSUPPORTED
                payload.sourceZone != LayoutZone.BOTTOM_BAR && type in bottomTypes -> DropDecision.REJECT_DUPLICATE
                payload.sourceZone != LayoutZone.BOTTOM_BAR && bottomTypes.size >= MAX_BOTTOM_BAR_TABS -> DropDecision.REJECT_FULL
                else -> DropDecision.ALLOW
            }

            LayoutZone.POOL -> if (payload.sourceZone != LayoutZone.POOL) {
                DropDecision.ALLOW
            } else {
                DropDecision.REJECT_UNSUPPORTED
            }
        }
    }

    /**
     * 当前拖拽指针命中的目标区域（仅跨区域边界变化时触发订阅方重组）
     */
    val hoveredZone: LayoutZone? by derivedStateOf {
        if (dragPayload == null) return@derivedStateOf null
        hoveredZoneAt(pointerInRoot)
    }

    /**
     * 当前拖拽指针在首页快捷入口区域内命中的最近槽位下标
     */
    val hoveredHomeSlotIndex: Int? by derivedStateOf {
        if (hoveredZone != LayoutZone.HOME_ACTIONS) return@derivedStateOf null
        hoveredSlotIndexAt(LayoutZone.HOME_ACTIONS, currentHomeTypes.size, pointerInRoot)
    }

    /**
     * 当前拖拽指针在底部导航栏区域内命中的最近槽位下标
     */
    val hoveredBottomSlotIndex: Int? by derivedStateOf {
        if (hoveredZone != LayoutZone.BOTTOM_BAR) return@derivedStateOf null
        hoveredSlotIndexAt(LayoutZone.BOTTOM_BAR, currentBottomTypes.size, pointerInRoot)
    }

    /**
     * 计算指定坐标命中的目标区域
     *
     * @param point Root 坐标系下的指针位置
     */
    fun hoveredZoneAt(point: Offset = pointerInRoot): LayoutZone? {
        // 优先匹配画布区域，避免组件池紧贴时误判
        for (zone in LayoutZone.entries) {
            val rect = zoneBounds[zone] ?: continue
            if (rect.inflate(16f).contains(point)) return zone
        }
        return null
    }

    /**
     * 计算指定坐标在目标画布区域内最近的槽位下标
     *
     * @param zone 目标画布区域
     * @param itemCount 目标区域当前项数
     * @param point Root 坐标系下的指针位置
     */
    fun hoveredSlotIndexAt(
        zone: LayoutZone,
        itemCount: Int,
        point: Offset = pointerInRoot,
    ): Int? {
        if (hoveredZoneAt(point) != zone) return null
        if (itemCount <= 0) return 0

        var bestIndex = 0
        var bestDist = Float.MAX_VALUE
        for (i in 0 until itemCount) {
            val rect = slotBounds[zone to i] ?: continue
            val dist = hypot(
                (point.x - rect.center.x).toDouble(),
                (point.y - rect.center.y).toDouble(),
            ).toFloat()
            if (dist < bestDist) {
                bestDist = dist
                bestIndex = i
            }
        }
        return bestIndex
    }

    fun startDrag(payload: DragPayload, initialPointerInRoot: Offset) {
        pointerInRoot = initialPointerInRoot
        dragPayload = payload
    }

    fun moveDragBy(delta: Offset) {
        if (dragPayload == null) return
        pointerInRoot += delta
    }

    fun endDrag(): DragPayload? {
        val snapshot = dragPayload
        dragPayload = null
        return snapshot
    }

    fun cancelDrag() {
        dragPayload = null
    }
}

@Composable
fun rememberLayoutCanvasController(): LayoutCanvasController {
    return remember { LayoutCanvasController() }
}

/**
 * 执行一次跨区域拖拽投放，返回更新后的 [ComposeSetting.HomeTabConfig]
 *
 * @param config 当前配置
 * @param payload 结束时的拖拽快照
 * @param targetZone 命中的目标区域
 * @param targetIndex 命中的目标槽位下标
 * @param bottomValidTypes 允许放入底栏的类型集合
 * @param homeValidTypes 允许放入首页的类型集合
 */
fun applyCanvasDrop(
    config: ComposeSetting.HomeTabConfig,
    payload: DragPayload,
    targetZone: LayoutZone,
    targetIndex: Int?,
    bottomValidTypes: Set<String>,
    homeValidTypes: Set<String>,
): ComposeSetting.HomeTabConfig {
    val homeList = config.homeActions.filter { it in homeValidTypes }.toMutableList()
    val bottomList = config.activeBottomTabTypes(bottomValidTypes).toMutableList()
    val type = payload.component.type

    return when (targetZone) {
        // 拖回组件池 = 从来源区域移除
        LayoutZone.POOL -> when (payload.sourceZone) {
            LayoutZone.HOME_ACTIONS -> {
                if (payload.fromIndex in homeList.indices) homeList.removeAt(payload.fromIndex)
                config.copy(homeActions = homeList.toPersistentList())
            }

            LayoutZone.BOTTOM_BAR -> {
                if (bottomList.size > 1 && payload.fromIndex in bottomList.indices) {
                    bottomList.removeAt(payload.fromIndex)
                }
                config.withBottomTabTypes(bottomList, bottomValidTypes)
            }

            LayoutZone.POOL -> config
        }

        // 拖入/重排首页快捷入口
        LayoutZone.HOME_ACTIONS -> {
            if (!payload.component.allowInHomeActions) return config
            val insertAt = (targetIndex ?: homeList.size).coerceIn(0, homeList.size)
            when (payload.sourceZone) {
                LayoutZone.HOME_ACTIONS -> {
                    if (payload.fromIndex !in homeList.indices || insertAt == payload.fromIndex) return config
                    val moved = homeList.removeAt(payload.fromIndex)
                    homeList.add(insertAt.coerceIn(0, homeList.size), moved)
                    config.copy(homeActions = homeList.toPersistentList())
                }

                LayoutZone.BOTTOM_BAR -> {
                    if (type in homeList) return config
                    if (bottomList.size > 1 && payload.fromIndex in bottomList.indices) {
                        bottomList.removeAt(payload.fromIndex)
                    }
                    homeList.add(insertAt.coerceIn(0, homeList.size), type)
                    config.withBottomTabTypes(bottomList, bottomValidTypes)
                        .copy(homeActions = homeList.toPersistentList())
                }

                LayoutZone.POOL -> {
                    if (type in homeList) return config
                    homeList.add(insertAt.coerceIn(0, homeList.size), type)
                    config.copy(homeActions = homeList.toPersistentList())
                }
            }
        }

        // 拖入/重排底部导航栏
        LayoutZone.BOTTOM_BAR -> {
            if (!payload.component.allowInBottomBar) return config
            val insertAt = (targetIndex ?: bottomList.size).coerceIn(0, bottomList.size)
            when (payload.sourceZone) {
                LayoutZone.BOTTOM_BAR -> {
                    if (payload.fromIndex !in bottomList.indices || insertAt == payload.fromIndex) return config
                    val moved = bottomList.removeAt(payload.fromIndex)
                    bottomList.add(insertAt.coerceIn(0, bottomList.size), moved)
                    config.withBottomTabTypes(bottomList, bottomValidTypes)
                }

                LayoutZone.HOME_ACTIONS -> {
                    if (type in bottomList || bottomList.size >= MAX_BOTTOM_BAR_TABS) return config
                    if (payload.fromIndex in homeList.indices) homeList.removeAt(payload.fromIndex)
                    bottomList.add(insertAt.coerceIn(0, bottomList.size), type)
                    config.withBottomTabTypes(bottomList, bottomValidTypes)
                        .copy(homeActions = homeList.toPersistentList())
                }

                LayoutZone.POOL -> {
                    if (bottomList.size >= MAX_BOTTOM_BAR_TABS || type in bottomList) return config
                    bottomList.add(insertAt.coerceIn(0, bottomList.size), type)
                    config.withBottomTabTypes(bottomList, bottomValidTypes)
                }
            }
        }
    }
}
