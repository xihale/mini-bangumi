package top.xihale.bangumi.mini.features.settings.main.business

import androidx.compose.runtime.Immutable
import top.xihale.bangumi.mini.shared.data.model.response.chore.ComposeBangumiStatus
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

/**
 * 单个缓存命名空间的统计展示模型。
 *
 * @param namespace 缓存命名空间标识
 * @param entries 当前命名空间下的缓存条目数
 * @param sizeBytes 当前命名空间占用的磁盘字节数
 * @param formattedSize 格式化后的体积文本
 */
@Immutable
data class ComposeCacheNamespaceItem(
    val namespace: String,
    val entries: Int,
    val sizeBytes: Long,
    val formattedSize: String,
)

/**
 * 设置页缓存明细展示模型。
 *
 * @param totalSize 全部缓存格式化总大小
 * @param totalEntries 多级缓存总条目数（内存与磁盘合计）
 * @param dataDiskSize 多级缓存磁盘体积文本
 * @param dataDiskEntries 多级缓存磁盘条目数
 * @param dataMemorySize 多级缓存内存体积文本
 * @param dataMemoryEntries 多级缓存内存条目数
 * @param hitRatePercent 缓存命中率百分比，无请求样本时为 `null`
 * @param imageDiskSize 图片磁盘缓存体积文本
 * @param imageMemorySize 图片内存缓存体积文本
 * @param httpDiskSize 网络 HTTP 磁盘缓存体积文本
 * @param namespaces 按命名空间聚合的磁盘缓存明细列表
 * @param isLoading 是否正在统计缓存明细
 */
@Immutable
data class ComposeCacheBreakdown(
    val totalSize: String = "",
    val totalEntries: Int = 0,
    val dataDiskSize: String = "0 B",
    val dataDiskEntries: Int = 0,
    val dataMemorySize: String = "0 B",
    val dataMemoryEntries: Int = 0,
    val hitRatePercent: Int? = null,
    val imageDiskSize: String = "0 B",
    val imageMemorySize: String = "0 B",
    val httpDiskSize: String = "0 B",
    val namespaces: ImmutableList<ComposeCacheNamespaceItem> = persistentListOf(),
    val isLoading: Boolean = false,
)

/**
 * [SettingsMainState]
 *
 * @param cacheSize 缓存总大小展示文本
 * @param cacheBreakdown 缓存分类与命名空间明细
 * @param bangumiStatus Bangumi 服务状态信息
 * @param statusLoading 服务状态是否加载中
 * @param statusFailed 服务状态是否加载失败
 * @author why
 * @since 2025/1/12
 */
@Immutable
data class SettingsMainState(
    val cacheSize: String = "",
    val cacheBreakdown: ComposeCacheBreakdown = ComposeCacheBreakdown(),
    val bangumiStatus: ComposeBangumiStatus? = null,
    val statusLoading: Boolean = false,
    val statusFailed: Boolean = false,
)
