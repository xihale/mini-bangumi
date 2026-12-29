package top.xihale.bangumi.mini.features.settings.main.business

import androidx.lifecycle.viewModelScope
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.settings_clean_cache_success
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.postToast
import top.xihale.bangumi.mini.shared.core.mvi.withActionLoading
import top.xihale.bangumi.mini.shared.core.types.settings.SettingUpdateChannel
import top.xihale.bangumi.mini.shared.core.utils.runResult
import top.xihale.bangumi.mini.shared.data.cache.MultiLevelCache
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.repository.ChoreRepository
import top.xihale.bangumi.mini.shared.data.repository.DatabaseRepository
import top.xihale.bangumi.mini.shared.libnative.System
import top.xihale.bangumi.mini.shared.libnative.cache.CacheStoragePaths
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString
import kotlin.concurrent.Volatile
import kotlin.math.roundToInt
import kotlin.time.Clock

/**
 * [SettingsMainViewModel]
 *
 * @param userManager 用户会话管理器
 * @param databaseRepository 本地数据库仓储
 * @param choreRepository 杂项数据仓储
 * @param multiLevelCache 多级缓存管理器
 * @author why
 * @since 2025/1/12
 */
class SettingsMainViewModel(
    private val userManager: UserManager,
    private val databaseRepository: DatabaseRepository,
    private val choreRepository: ChoreRepository,
    private val multiLevelCache: MultiLevelCache,
) : BaseViewModel<SettingsMainState, SettingsMainSideEffect, SettingsMainEvent.Action>() {

    @Volatile
    private var lastImageMemoryBytes: Long = 0L

    override fun createInitialState() = SettingsMainState()

    init {
        fetchBangumiStatus()
        refreshCacheDetail()
    }

    override fun onEvent(event: SettingsMainEvent.Action) {
        when (event) {
            is SettingsMainEvent.Action.OnRefresh -> refresh(event.loading)
            SettingsMainEvent.Action.OnLogout -> onLogout()
            SettingsMainEvent.Action.OnCleanCache -> onCleanCache()
            is SettingsMainEvent.Action.OnRefreshCacheDetail -> refreshCacheDetail(event.imageMemoryBytes)
            SettingsMainEvent.Action.OnCleanDataCache -> onCleanDataCache()
            SettingsMainEvent.Action.OnCleanHttpCache -> onCleanHttpCache()
            SettingsMainEvent.Action.OnCleanDatabaseCache -> onCleanDatabaseCache()
            is SettingsMainEvent.Action.OnCleanNamespace -> onCleanNamespace(event.namespace)
            SettingsMainEvent.Action.OnFetchBangumiStatus -> fetchBangumiStatus()
            is SettingsMainEvent.Action.OnUpdateNotify -> onUpdateNotify(event.enabled)
            is SettingsMainEvent.Action.OnUpdateChannel -> onUpdateChannel(event.channel)
        }
    }

    private fun fetchBangumiStatus() = intent {
        reduce { state.copy(data = state.data.copy(statusLoading = true, statusFailed = false)) }
        choreRepository.fetchBangumiStatus()
            .onSuccess { status ->
                reduce {
                    state.copy(
                        data = state.data.copy(
                            statusLoading = false,
                            bangumiStatus = status,
                            statusFailed = false
                        )
                    )
                }
            }
            .onFailure {
                reduce {
                    state.copy(
                        data = state.data.copy(
                            statusLoading = false,
                            statusFailed = true
                        )
                    )
                }
            }
    }

    private fun refreshCacheDetail(imageMemoryBytes: Long = lastImageMemoryBytes) {
        lastImageMemoryBytes = imageMemoryBytes.coerceAtLeast(0L)
        viewModelScope.launch {
            intent {
                reduce {
                    state.copy(
                        data = state.data.copy(
                            cacheBreakdown = state.data.cacheBreakdown.copy(isLoading = true)
                        )
                    )
                }
            }
            val breakdown = withContext(Dispatchers.IO) {
                loadCacheBreakdown(lastImageMemoryBytes)
            }
            intent {
                reduce {
                    state.copy(
                        data = state.data.copy(
                            cacheSize = breakdown.totalSize,
                            cacheBreakdown = breakdown,
                        )
                    )
                }
            }
        }
    }

    private suspend fun loadCacheBreakdown(imageMemoryBytes: Long): ComposeCacheBreakdown {
        val details = runCatching { multiLevelCache.details() }.getOrNull()
        val stats = details?.stats
        val l1Bytes = stats?.l1Bytes ?: 0L
        val l1Entries = stats?.l1Entries ?: 0
        val l2Bytes = stats?.l2Bytes ?: 0L
        val l2Entries = stats?.l2Entries ?: 0
        val httpBytes = runCatching {
            CacheStoragePaths.calculateDirectorySize(CacheStoragePaths.httpCacheDir())
        }.getOrDefault(0L)
        val imageDiskBytes = runCatching {
            CacheStoragePaths.calculateDirectorySize(CacheStoragePaths.imageCacheDir())
        }.getOrDefault(0L)
        val totalRequests = if (stats != null) {
            stats.l1Hits + stats.l2Hits + stats.l2Misses
        } else {
            0L
        }
        val hitRatePercent = if (stats != null && totalRequests > 0L) {
            (((stats.l1Hits + stats.l2Hits) * PERCENT_BASE) / totalRequests).toInt()
        } else {
            null
        }
        val namespaceItems = details?.namespaces.orEmpty().map { summary ->
            ComposeCacheNamespaceItem(
                namespace = summary.namespace,
                entries = summary.entries,
                sizeBytes = summary.sizeBytes,
                formattedSize = formatByteSize(summary.sizeBytes),
            )
        }.toImmutableList()

        val totalBytes = l1Bytes + l2Bytes + httpBytes + imageDiskBytes + imageMemoryBytes
        return ComposeCacheBreakdown(
            totalSize = formatByteSize(totalBytes),
            totalEntries = l1Entries + l2Entries,
            dataDiskSize = formatByteSize(l2Bytes),
            dataDiskEntries = l2Entries,
            dataMemorySize = formatByteSize(l1Bytes),
            dataMemoryEntries = l1Entries,
            hitRatePercent = hitRatePercent,
            imageDiskSize = formatByteSize(imageDiskBytes),
            imageMemorySize = formatByteSize(imageMemoryBytes),
            httpDiskSize = formatByteSize(httpBytes),
            namespaces = namespaceItems,
            isLoading = false,
        )
    }

    private fun onLogout() = intent {
        withActionLoading { userManager.logout() }
    }

    /**
     * 更新自动检查更新提醒开关，实时生效且无需冷重启。
     *
     * @param enabled 是否开启更新自动提醒。
     */
    private fun onUpdateNotify(enabled: Boolean) = intent {
        userManager.updateSettings {
            it.copy(network = it.network.copy(updateNotify = enabled))
        }
    }

    /**
     * 更新应用发布检测通道，实时生效且无需冷重启。
     *
     * @param channel 新的更新检测通道。
     */
    private fun onUpdateChannel(@SettingUpdateChannel channel: Int) = intent {
        userManager.updateSettings {
            it.copy(network = it.network.copy(updateChannel = channel))
        }
    }

    private fun onCleanCache() = intent {
        withActionLoading {
            runResult {
                withContext(Dispatchers.IO) {
                    multiLevelCache.clearAll()
                    System.clearHttpCache()
                    databaseRepository.clearSubjectPreviewMappings()
                    databaseRepository.deleteExpiredSerializable(Clock.System.now().toEpochMilliseconds())
                }
            }
        }.onSuccess {
            lastImageMemoryBytes = 0L
            refreshCacheDetail(0L)
            postToast { getString(Res.string.settings_clean_cache_success) }
        }
    }

    private fun onCleanDataCache() = intent {
        withActionLoading {
            runResult {
                withContext(Dispatchers.IO) {
                    multiLevelCache.clearAll()
                }
            }
        }.onSuccess {
            refreshCacheDetail()
            postToast { getString(Res.string.settings_clean_cache_success) }
        }
    }

    private fun onCleanHttpCache() = intent {
        withActionLoading {
            runResult {
                withContext(Dispatchers.IO) {
                    System.clearHttpCache().getOrThrow()
                }
            }
        }.onSuccess {
            refreshCacheDetail()
            postToast { getString(Res.string.settings_clean_cache_success) }
        }
    }

    private fun onCleanDatabaseCache() = intent {
        withActionLoading {
            runResult {
                withContext(Dispatchers.IO) {
                    databaseRepository.clearSubjectPreviewMappings()
                    databaseRepository.deleteExpiredSerializable(Clock.System.now().toEpochMilliseconds())
                }
            }
        }.onSuccess {
            refreshCacheDetail()
            postToast { getString(Res.string.settings_clean_cache_success) }
        }
    }

    private fun onCleanNamespace(namespace: String) = intent {
        withActionLoading {
            runResult {
                withContext(Dispatchers.IO) {
                    multiLevelCache.invalidateNamespace(namespace)
                }
            }
        }.onSuccess {
            refreshCacheDetail()
            postToast { getString(Res.string.settings_clean_cache_success) }
        }
    }

    private companion object {
        const val BYTES_PER_KB = 1024.0
        const val BYTES_PER_MB = BYTES_PER_KB * 1024.0
        const val BYTES_PER_GB = BYTES_PER_MB * 1024.0
        const val ONE_DECIMAL_SCALE = 10.0
        const val PERCENT_BASE = 100L

        fun formatByteSize(bytes: Long): String {
            if (bytes <= 0L) return "0 B"
            val value = bytes.toDouble()
            return when {
                value < BYTES_PER_KB -> "$bytes B"
                value < BYTES_PER_MB -> "${formatOneDecimal(value / BYTES_PER_KB)} KB"
                value < BYTES_PER_GB -> "${formatOneDecimal(value / BYTES_PER_MB)} MB"
                else -> "${formatOneDecimal(value / BYTES_PER_GB)} GB"
            }
        }

        fun formatOneDecimal(value: Double): String {
            val rounded = (value * ONE_DECIMAL_SCALE).roundToInt() / ONE_DECIMAL_SCALE
            return if (rounded % 1.0 == 0.0) {
                rounded.toInt().toString()
            } else {
                rounded.toString()
            }
        }
    }
}