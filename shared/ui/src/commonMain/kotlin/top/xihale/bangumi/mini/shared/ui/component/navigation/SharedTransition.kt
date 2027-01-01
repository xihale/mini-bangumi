@file:OptIn(ExperimentalSharedTransitionApi::class)

package top.xihale.bangumi.mini.shared.ui.component.navigation

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SharedTransitionScope.OverlayClip
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMono
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject

/**
 * 容器展开 / 共享元素转场默认时长（毫秒）。
 */
const val CONTAINER_TRANSFORM_DURATION_MS: Int = 280

/**
 * 容器收拢 / 共享元素退出转场默认时长（毫秒）。
 */
const val CONTAINER_TRANSFORM_EXIT_DURATION_MS: Int = 220

/**
 * 舒缓平滑的减速曲线（`easeOutCubic/Quint` 过渡感），起步清晰可见、尾段柔顺落位。
 */
val ZenTransformEasing: CubicBezierEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * 共享元素边界变形规格：对齐 Material 3 Expressive `defaultSpatialSpec` 空间弹簧参数，
 * 起步利落且高阻尼无过冲抖动，在连续进入/返回打断时无缝保留速度感。
 */
val ZenBoundsTransform: BoundsTransform = BoundsTransform { _, _ ->
    spring(
        dampingRatio = 0.9f,
        stiffness = 380f,
        visibilityThreshold = Rect.VisibilityThreshold,
    )
}

/**
 * 顶层 [SharedTransitionScope] 组合局部提供者；在预览或未包裹容器时为 `null`。
 */
val LocalSharedTransitionScope: ProvidableCompositionLocal<SharedTransitionScope?> =
    staticCompositionLocalOf { null }

/**
 * 顶层 [ScreenNavHost] 对应的 [AnimatedContentScope]。
 *
 * 用于解决 `MainScreen` 内嵌 `PagerNavHost` 覆盖 `LocalNavAnimatedContentScope` 的问题，
 * 确保主页面各 Tab 内的列表卡片仍能与顶层详情页执行共享元素转场。
 */
val LocalRootAnimatedContentScope: ProvidableCompositionLocal<AnimatedContentScope?> =
    staticCompositionLocalOf { null }

/**
 * 当前是否启用容器展开 / 共享元素转场模式。
 */
val LocalContainerTransformEnabled: ProvidableCompositionLocal<Boolean> =
    staticCompositionLocalOf { false }

/**
 * 共享元素源边界注册表组合局部提供者，默认指向全局内存注册表 [SharedBoundsRegistry.Global]。
 */
val LocalSharedBoundsRegistry: ProvidableCompositionLocal<SharedBoundsRegistry> =
    staticCompositionLocalOf { SharedBoundsRegistry.Global }

/**
 * 强类型共享元素转场键，支持按业务命名空间与来源标签隔离，避免多列表同时存在相同条目时键冲突。
 *
 * @param namespace 业务命名空间（如 `subject_card`、`mono_avatar`）。
 * @param id 业务实体唯一标识。
 * @param originTag 可选来源标签，用于区分同一实体在不同列表中的实例。
 */
@Immutable
data class SharedTransitionKey(
    val namespace: String,
    val id: String,
    val originTag: String = "",
)

/**
 * 统一的共享元素转场键工厂。
 */
object SharedTransitionKeys {

    /**
     * 生成条目卡片容器转场键。
     *
     * @param subjectId 条目 ID。
     * @param originTag 可选来源前缀，用于多列表隔离。
     */
    fun subjectCard(subjectId: Long, originTag: String = ""): SharedTransitionKey =
        SharedTransitionKey(namespace = "subject_card", id = subjectId.toString(), originTag = originTag)

    /**
     * 生成条目封面图片共享元素键。
     *
     * @param subjectId 条目 ID。
     * @param originTag 可选来源前缀，用于多列表隔离。
     */
    fun subjectCover(subjectId: Long, originTag: String = ""): SharedTransitionKey =
        SharedTransitionKey(namespace = "subject_cover", id = subjectId.toString(), originTag = originTag)

    /**
     * 生成人物/角色卡片容器转场键。
     *
     * @param id 人物或角色 ID。
     * @param type 人物类型标识。
     * @param originTag 可选来源前缀。
     */
    fun monoCard(id: Long, type: String, originTag: String = ""): SharedTransitionKey =
        SharedTransitionKey(namespace = "mono_card", id = "${type}_$id", originTag = originTag)

    /**
     * 生成人物/角色头像共享元素键。
     *
     * @param id 人物或角色 ID。
     * @param type 人物类型标识。
     * @param originTag 可选来源前缀。
     */
    fun monoAvatar(id: Long, type: String, originTag: String = ""): SharedTransitionKey =
        SharedTransitionKey(namespace = "mono_avatar", id = "${type}_$id", originTag = originTag)

    /**
     * 生成目录卡片容器转场键。
     *
     * @param indexId 目录 ID。
     * @param originTag 可选来源前缀。
     */
    fun indexCard(indexId: String, originTag: String = ""): SharedTransitionKey =
        SharedTransitionKey(namespace = "index_card", id = indexId, originTag = originTag)

    /**
     * 生成时间胶囊卡片容器转场键。
     *
     * @param timelineId 时间线条目 ID。
     * @param originTag 可选来源前缀。
     */
    fun timelineCard(timelineId: Long, originTag: String = ""): SharedTransitionKey =
        SharedTransitionKey(namespace = "timeline_card", id = timelineId.toString(), originTag = originTag)

    /**
     * 生成图片预览覆盖层使用的标准化 URL 键。
     *
     * @param url 图片地址。
     */
    fun imageUrl(url: String): String = url.trim()
}

/**
 * 覆盖层转场使用的源缩略图几何与缓存元数据（仅存内存，不参与路由序列化）。
 *
 * @param boundsInRoot 缩略图在根窗口坐标系中的矩形区域。
 * @param cornerRadiusPx 源缩略图圆角像素值。
 * @param memoryCacheKey 源缩略图对应的 Coil3 内存缓存键，用于首帧零闪烁衔接。
 */
@Immutable
data class SharedSourceBounds(
    val boundsInRoot: Rect,
    val cornerRadiusPx: Float = 0f,
    val memoryCacheKey: String? = null,
) {
    /**
     * 判断源矩形是否具备有效宽高，避免异常数据导致从 `(0, 0)` 跳变。
     */
    val isValid: Boolean
        get() = boundsInRoot.width > 1f && boundsInRoot.height > 1f
}

/**
 * 内存态共享源边界注册表，为 [TransparentOverlaySceneStrategy] 覆盖层页面（如 `PreviewMain`）
 * 提供缩略图位置、圆角与内存缓存键查找能力。
 */
@Stable
class SharedBoundsRegistry {

    private data class Entry(
        val ownerToken: Any,
        val sourceBounds: SharedSourceBounds,
    )

    private val entries = mutableMapOf<String, Entry>()

    /**
     * 注册或更新指定键对应的源边界信息。
     *
     * @param key 标准化源边界键（通常由 [SharedTransitionKeys.imageUrl] 生成）。
     * @param ownerToken 调用节点唯一令牌，用于释放时防止误删新注册的同名节点。
     * @param bounds 源边界几何与缓存信息。
     */
    fun register(key: String, ownerToken: Any, bounds: SharedSourceBounds) {
        if (key.isBlank() || !bounds.isValid) {
            unregister(key, ownerToken)
            return
        }
        entries[key] = Entry(ownerToken = ownerToken, sourceBounds = bounds)
    }

    /**
     * 按节点令牌移除源边界注册项，仅当当前条目仍属于该节点时才删除。
     *
     * @param key 标准化源边界键。
     * @param ownerToken 调用节点唯一令牌。
     */
    fun unregister(key: String, ownerToken: Any) {
        if (key.isBlank()) return
        val current = entries[key]
        if (current?.ownerToken === ownerToken) {
            entries.remove(key)
        }
    }

    /**
     * 查询指定键对应的有效源边界；不存在或无效时返回 `null`。
     *
     * @param key 标准化源边界键。
     */
    fun find(key: String?): SharedSourceBounds? {
        if (key.isNullOrBlank()) return null
        return entries[key]?.sourceBounds?.takeIf { it.isValid }
    }

    companion object {
        /**
         * 应用级共享内存注册表实例。
         */
        val Global: SharedBoundsRegistry = SharedBoundsRegistry()
    }
}

/**
 * 详情页首帧占位快照（仅存内存，不参与路由序列化），
 * 用于消除无缓存首次进入详情页时的灰黑骨架屏闪烁。
 *
 * @param id 条目 ID。
 * @param title 展示标题。
 * @param coverUrl 列表已加载的封面图地址，可优先命中内存缓存。
 * @param subtitle 可选副标题或原名。
 * @param score 可选评分（0 表示无评分）。
 * @param rank 可选排名（0 表示无排名）。
 */
@Immutable
data class SubjectPreviewSeed(
    val id: Long,
    val title: String = "",
    val coverUrl: String = "",
    val subtitle: String = "",
    val score: Float = 0f,
    val rank: Int = 0,
)

/**
 * 将条目展示模型转换为详情页首帧占位快照。
 *
 * @param coverUrl 列表项实际加载的封面地址，默认使用 [top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeImages.displayMediumImage]，
 * 以确保详情页 `placeholderMemoryCacheKey` 命中列表项已缓存的同尺寸图片。
 */
fun ComposeSubject.toPreviewSeed(
    coverUrl: String = images.displayMediumImage,
): SubjectPreviewSeed = SubjectPreviewSeed(
    id = id,
    title = displayName,
    coverUrl = coverUrl,
    score = rating.score.toFloat(),
    rank = rating.rank,
)

/**
 * 将人物/角色展示模型转换为详情页首帧占位快照。
 *
 * @param type 人物类型标识。
 * @param avatarUrl 列表项实际加载的头像地址，默认使用 [top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeImages.displayMediumImage]。
 */
fun ComposeMono.toPreviewSeed(
    type: String,
    avatarUrl: String = images.displayMediumImage,
): MonoPreviewSeed = MonoPreviewSeed(
    id = id,
    type = type,
    name = displayName,
    avatarUrl = avatarUrl,
)

/**
 * 人物/角色详情页首帧占位快照（仅存内存，不参与路由序列化）。
 *
 * @param id 人物或角色 ID。
 * @param type 人物类型标识。
 * @param name 展示名称。
 * @param avatarUrl 列表已加载的头像地址。
 */
@Immutable
data class MonoPreviewSeed(
    val id: Long,
    val type: String,
    val name: String = "",
    val avatarUrl: String = "",
)

/**
 * 共享元素来源标签与首帧预览快照协调器（仅存内存，不参与路由序列化）。
 *
 * 用于解决首页（Banner / 今日放送 / 明日放送 / 热门分区）、时间胶囊、详情页关联列表等
 * 同屏出现多个相同实体时的冲突与被屏蔽问题：每个来源节点绑定唯一 `originTag`，
 * 点击时记录该实体当前激活的 `originTag` 与可选首帧预览快照，目标详情页在自身 `NavEntry` 内
 * `remember` 该标签与快照，确保永远从**实际被点击的那一张封面**原位放大并精确回弹到原位。
 */
object SharedTransitionOrigins {

    private val subjectOrigins = mutableMapOf<Long, String>()
    private val subjectSeeds = mutableMapOf<Long, SubjectPreviewSeed>()
    private val monoOrigins = mutableMapOf<String, String>()
    private val monoSeeds = mutableMapOf<String, MonoPreviewSeed>()
    private val indexOrigins = mutableMapOf<String, String>()
    private val timelineOrigins = mutableMapOf<Long, String>()

    /**
     * 记录指定条目即将跳转时使用的来源标签与可选首帧预览快照。
     *
     * @param subjectId 条目 ID。
     * @param originTag 来源标签；默认空字符串用于单实例列表页。
     * @param seed 可选首帧占位快照，用于消除首次进入详情页的骨架屏闪烁。
     */
    fun selectSubject(
        subjectId: Long,
        originTag: String = "",
        seed: SubjectPreviewSeed? = null,
    ) {
        if (subjectId <= 0L) return
        if (originTag.isEmpty()) subjectOrigins.remove(subjectId) else subjectOrigins[subjectId] = originTag
        if (seed != null) {
            subjectSeeds[subjectId] = seed
        }
    }

    /**
     * 从条目展示模型记录即将跳转时使用的来源标签与首帧预览快照。
     *
     * @param subject 条目展示模型。
     * @param originTag 来源标签；默认空字符串用于单实例列表页。
     * @param coverUrl 列表项实际加载的封面地址，需与列表 `model` 保持一致以命中内存缓存。
     */
    fun selectSubject(
        subject: ComposeSubject,
        originTag: String = "",
        coverUrl: String = subject.images.displayMediumImage,
    ) {
        if (subject.id <= 0L) return
        selectSubject(
            subjectId = subject.id,
            originTag = originTag,
            seed = subject.toPreviewSeed(coverUrl = coverUrl),
        )
    }

    /**
     * 查询指定条目最近一次点击记录的来源标签。
     *
     * @param subjectId 条目 ID。
     */
    fun subjectOrigin(subjectId: Long): String = subjectOrigins[subjectId].orEmpty()

    /**
     * 查询指定条目最近一次点击记录的首帧预览快照。
     *
     * @param subjectId 条目 ID。
     */
    fun subjectSeed(subjectId: Long): SubjectPreviewSeed? = subjectSeeds[subjectId]

    /**
     * 记录指定人物或角色即将跳转时使用的来源标签与可选首帧预览快照。
     *
     * @param id 人物或角色 ID。
     * @param type 人物类型标识。
     * @param originTag 来源标签。
     * @param seed 可选首帧占位快照。
     */
    fun selectMono(
        id: Long,
        type: String,
        originTag: String = "",
        seed: MonoPreviewSeed? = null,
    ) {
        if (id <= 0L) return
        val key = "${type}_$id"
        if (originTag.isEmpty()) monoOrigins.remove(key) else monoOrigins[key] = originTag
        if (seed != null) {
            monoSeeds[key] = seed
        }
    }

    /**
     * 从人物/角色展示模型记录即将跳转时使用的来源标签与首帧预览快照。
     *
     * @param mono 人物或角色展示模型。
     * @param type 人物类型标识。
     * @param originTag 来源标签。
     * @param avatarUrl 列表项实际加载的头像地址，需与列表 `model` 保持一致以命中内存缓存。
     */
    fun selectMono(
        mono: ComposeMono,
        type: String,
        originTag: String = "",
        avatarUrl: String = mono.images.displayMediumImage,
    ) {
        if (mono.id <= 0L) return
        selectMono(
            id = mono.id,
            type = type,
            originTag = originTag,
            seed = mono.toPreviewSeed(type = type, avatarUrl = avatarUrl),
        )
    }

    /**
     * 查询指定人物或角色最近一次点击记录的来源标签。
     *
     * @param id 人物或角色 ID。
     * @param type 人物类型标识。
     */
    fun monoOrigin(id: Long, type: String): String = monoOrigins["${type}_$id"].orEmpty()

    /**
     * 查询指定人物或角色最近一次点击记录的首帧预览快照。
     *
     * @param id 人物或角色 ID。
     * @param type 人物类型标识。
     */
    fun monoSeed(id: Long, type: String): MonoPreviewSeed? = monoSeeds["${type}_$id"]

    /**
     * 记录指定目录即将跳转时使用的来源标签。
     *
     * @param indexId 目录 ID。
     * @param originTag 来源标签。
     */
    fun selectIndex(indexId: String, originTag: String = "") {
        if (indexId.isBlank()) return
        if (originTag.isEmpty()) indexOrigins.remove(indexId) else indexOrigins[indexId] = originTag
    }

    /**
     * 查询指定目录最近一次点击记录的来源标签。
     *
     * @param indexId 目录 ID。
     */
    fun indexOrigin(indexId: String): String = indexOrigins[indexId].orEmpty()

    /**
     * 记录指定时间胶囊即将跳转时使用的来源标签。
     *
     * @param timelineId 时间线条目 ID。
     * @param originTag 来源标签。
     */
    fun selectTimeline(timelineId: Long, originTag: String = "") {
        if (timelineId <= 0L) return
        if (originTag.isEmpty()) timelineOrigins.remove(timelineId) else timelineOrigins[timelineId] = originTag
    }

    /**
     * 查询指定时间胶囊最近一次点击记录的来源标签。
     *
     * @param timelineId 时间线条目 ID。
     */
    fun timelineOrigin(timelineId: Long): String = timelineOrigins[timelineId].orEmpty()
}

/**
 * 在详情页组合作用域内固化条目来源标签，避免后续其他页面跳转覆盖当前返回动画目标。
 *
 * @param subjectId 条目 ID。
 */
@Composable
fun rememberSubjectOriginTag(subjectId: Long): String = remember(subjectId) {
    SharedTransitionOrigins.subjectOrigin(subjectId)
}

/**
 * 在详情页组合作用域内固化条目首帧预览快照，消除首次打开详情页时的灰黑骨架屏闪烁。
 *
 * @param subjectId 条目 ID。
 */
@Composable
fun rememberSubjectPreviewSeed(subjectId: Long): SubjectPreviewSeed? = remember(subjectId) {
    SharedTransitionOrigins.subjectSeed(subjectId)
}

/**
 * 在详情页组合作用域内固化人物/角色来源标签。
 *
 * @param id 人物或角色 ID。
 * @param type 人物类型标识。
 */
@Composable
fun rememberMonoOriginTag(id: Long, type: String): String = remember(id, type) {
    SharedTransitionOrigins.monoOrigin(id, type)
}

/**
 * 在详情页组合作用域内固化人物/角色首帧预览快照。
 *
 * @param id 人物或角色 ID。
 * @param type 人物类型标识。
 */
@Composable
fun rememberMonoPreviewSeed(id: Long, type: String): MonoPreviewSeed? = remember(id, type) {
    SharedTransitionOrigins.monoSeed(id, type)
}

/**
 * 在详情页组合作用域内固化目录来源标签。
 *
 * @param indexId 目录 ID。
 */
@Composable
fun rememberIndexOriginTag(indexId: String): String = remember(indexId) {
    SharedTransitionOrigins.indexOrigin(indexId)
}

/**
 * 在详情页组合作用域内固化时间胶囊来源标签。
 *
 * @param timelineId 时间线条目 ID。
 */
@Composable
fun rememberTimelineOriginTag(timelineId: Long): String = remember(timelineId) {
    SharedTransitionOrigins.timelineOrigin(timelineId)
}

/**
 * 容器展开共享边界修饰符（适用于列表卡片 -> 详情页容器展开）。
 *
 * 当顶层 [LocalSharedTransitionScope] 或 [LocalRootAnimatedContentScope] 不存在，
 * 或当前设置关闭了容器展开模式（或 [enabled] 为 `false`）时，自动无副作用退化为原修饰符。
 *
 * @param key 共享元素键，建议使用 [SharedTransitionKeys] 生成。
 * @param shape 转场叠层期间的裁剪形状。
 * @param enabled 是否启用当前节点的容器展开。
 * @param boundsTransform 边界变形动画规格，默认使用 [ZenBoundsTransform]。
 * @param zIndexInOverlay 转场叠层中的绘制层级。
 */
@Composable
fun Modifier.sharedContainerBounds(
    key: Any,
    shape: Shape = RectangleShape,
    enabled: Boolean = true,
    boundsTransform: BoundsTransform = ZenBoundsTransform,
    zIndexInOverlay: Float = 0f,
): Modifier {
    if (!enabled || !LocalContainerTransformEnabled.current) return this
    val sharedScope = LocalSharedTransitionScope.current ?: return this
    val animatedScope = LocalRootAnimatedContentScope.current ?: return this

    return with(sharedScope) {
        this@sharedContainerBounds.sharedBounds(
            sharedContentState = rememberSharedContentState(key = key),
            animatedVisibilityScope = animatedScope,
            boundsTransform = boundsTransform,
            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(
                contentScale = ContentScale.Crop,
                alignment = Alignment.Center,
            ),
            clipInOverlayDuringTransition = OverlayClip(shape),
            zIndexInOverlay = zIndexInOverlay,
        )
    }
}

/**
 * 封面 / 头像共享元素修饰符（适用于缩略图封面 -> 详情页封面无缝飞行缩放）。
 *
 * 当顶层 [LocalSharedTransitionScope] 或 [LocalRootAnimatedContentScope] 不存在，
 * 或当前设置关闭了容器展开模式（或 [enabled] 为 `false`）时，自动无副作用退化为原修饰符。
 *
 * @param key 共享元素键，建议使用 [SharedTransitionKeys] 生成。
 * @param shape 转场叠层期间的裁剪形状，避免飞行缩放中丢失圆角。
 * @param enabled 是否启用当前节点的共享元素。
 * @param boundsTransform 边界变形动画规格，默认使用 [ZenBoundsTransform]。
 * @param zIndexInOverlay 转场叠层中的绘制层级，默认高于普通内容。
 */
@Composable
fun Modifier.sharedCoverElement(
    key: Any,
    shape: Shape = RectangleShape,
    enabled: Boolean = true,
    boundsTransform: BoundsTransform = ZenBoundsTransform,
    zIndexInOverlay: Float = 1f,
): Modifier {
    if (!enabled || !LocalContainerTransformEnabled.current) return this
    val sharedScope = LocalSharedTransitionScope.current ?: return this
    val animatedScope = LocalRootAnimatedContentScope.current ?: return this

    return with(sharedScope) {
        this@sharedCoverElement.sharedElement(
            sharedContentState = rememberSharedContentState(key = key),
            animatedVisibilityScope = animatedScope,
            boundsTransform = boundsTransform,
            clipInOverlayDuringTransition = OverlayClip(shape),
            zIndexInOverlay = zIndexInOverlay,
        )
    }
}

/**
 * 追踪组件在根窗口中的实时布局边界并登记至 [LocalSharedBoundsRegistry]，
 * 供 `PreviewMain` 等透明覆盖层路由执行原位展开与回弹动画。
 *
 * 组件离开组合树时会自动按实例令牌清理注册信息，避免内存泄漏与旧条目误删。
 *
 * @param key 标准化源边界键（为 `null` 或空白时跳过追踪）。
 * @param cornerRadius 组件视觉圆角。
 * @param memoryCacheKey 关联图片的 Coil3 内存缓存键。
 * @param enabled 是否启用追踪。
 */
@Composable
fun Modifier.trackSharedSourceBounds(
    key: String?,
    cornerRadius: Dp = 0.dp,
    memoryCacheKey: String? = null,
    enabled: Boolean = true,
): Modifier {
    if (!enabled || key.isNullOrBlank()) return this
    val registry = LocalSharedBoundsRegistry.current
    val normalizedKey = remember(key) { SharedTransitionKeys.imageUrl(key) }
    val cornerRadiusPx = with(LocalDensity.current) { cornerRadius.toPx() }
    val ownerToken = remember { Any() }

    DisposableEffect(registry, normalizedKey, ownerToken) {
        onDispose {
            registry.unregister(normalizedKey, ownerToken)
        }
    }

    return this.onGloballyPositioned { coordinates ->
        if (!coordinates.isAttached) {
            registry.unregister(normalizedKey, ownerToken)
            return@onGloballyPositioned
        }
        val rect = coordinates.boundsInRoot()
        registry.register(
            key = normalizedKey,
            ownerToken = ownerToken,
            bounds = SharedSourceBounds(
                boundsInRoot = rect,
                cornerRadiusPx = cornerRadiusPx,
                memoryCacheKey = memoryCacheKey,
            ),
        )
    }
}
