@file:Suppress("SpellCheckingInspection")

package top.xihale.bangumi.mini

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import coil3.ImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.setSingletonImageLoaderFactory
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.request.CachePolicy
import coil3.request.crossfade
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.login_session_expired
import top.xihale.bangumi.mini.core_resource.resources.settings_update_check_failed
import top.xihale.bangumi.mini.core_resource.resources.settings_update_up_to_date
import top.xihale.bangumi.mini.shared.core.types.cache.CacheDefaults
import top.xihale.bangumi.mini.shared.data.api.client.ApiClient
import top.xihale.bangumi.mini.shared.data.cache.CacheInvalidationCoordinator
import top.xihale.bangumi.mini.shared.data.cache.MemoryLruCache
import top.xihale.bangumi.mini.shared.data.manager.shared.LocalSharedModelStoreOwner
import top.xihale.bangumi.mini.shared.data.manager.shared.LocalSharedViewModel
import top.xihale.bangumi.mini.shared.data.manager.shared.SharedEvent
import top.xihale.bangumi.mini.shared.data.manager.shared.SharedStateProvider
import top.xihale.bangumi.mini.shared.data.manager.shared.SharedViewModel
import top.xihale.bangumi.mini.shared.data.manager.shared.currentAppReleaseState
import top.xihale.bangumi.mini.shared.data.model.response.chore.ComposeAppRelease
import top.xihale.bangumi.mini.shared.libnative.System
import top.xihale.bangumi.mini.shared.libnative.cache.CacheStoragePaths
import top.xihale.bangumi.mini.shared.libnative.gif.addPlatformGifSupport
import top.xihale.bangumi.mini.shared.ui.component.action.LocalActionHandler
import top.xihale.bangumi.mini.shared.ui.component.action.rememberAppActionHandler
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.AlertDialogState
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.rememberAlertDialogState
import top.xihale.bangumi.mini.shared.ui.component.image.DEFAULT_IMAGE_CROSSFADE_MS
import top.xihale.bangumi.mini.shared.ui.component.image.ImageInterceptor
import top.xihale.bangumi.mini.shared.ui.component.image.ImagePriorityGateInterceptor
import top.xihale.bangumi.mini.shared.ui.component.navigation.Navigator
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.popup.LocalPopupLoadingState
import top.xihale.bangumi.mini.shared.ui.component.popup.LocalPopupTipState
import top.xihale.bangumi.mini.shared.ui.component.popup.PopupLoadingScreen
import top.xihale.bangumi.mini.shared.ui.component.popup.PopupTipContent
import top.xihale.bangumi.mini.shared.ui.component.popup.PopupUpdateDialog
import top.xihale.bangumi.mini.shared.ui.component.popup.rememberPopupLoadingState
import top.xihale.bangumi.mini.shared.ui.component.popup.rememberPopupTipState
import top.xihale.bangumi.mini.shared.ui.component.scroll.LocalScrollUpState
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpState
import top.xihale.bangumi.mini.shared.ui.theme.BgmAppTheme
import top.xihale.bangumi.mini.shared.ui.view.subject.LocalSubjectQuickCollect
import top.xihale.bangumi.mini.shared.ui.view.subject.LocalSubjectQuickCollectWithType
import top.xihale.bangumi.mini.shared.ui.view.subject.SubjectQuickCollectHost
import top.xihale.bangumi.mini.shared.ui.view.subject.rememberSubjectQuickCollectController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.concurrent.Volatile
import kotlin.time.Duration.Companion.milliseconds
import okio.Path.Companion.toPath
import org.jetbrains.compose.resources.getString
import org.koin.compose.KoinApplication
import org.koin.compose.getKoin
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.context.startKoin
import org.koin.dsl.koinConfiguration
import org.koin.mp.KoinPlatform
import org.orbitmvi.orbit.compose.collectSideEffect

/**
 * 当前已创建的全局 Coil [ImageLoader] 引用，用于响应系统内存回收而不触发懒加载初始化。
 */
@Volatile
private var activeImageLoader: ImageLoader? = null

/**
 * 按内存压力等级裁剪 Coil 图片内存缓存与 L1 数据缓存。
 *
 * 仅在对象已初始化时生效，避免后台低内存回调反向创建网络与缓存对象。
 *
 * @param clearAll 是否清空全部内存缓存；为 `false` 时仅裁剪至上限的一半。
 */
fun trimAppMemory(clearAll: Boolean) {
    val imageMemoryCache = activeImageLoader?.memoryCache
    if (imageMemoryCache != null) {
        if (clearAll) {
            imageMemoryCache.clear()
        } else {
            imageMemoryCache.trimToSize(imageMemoryCache.maxSize / 2L)
        }
    }
    val l1Cache = KoinPlatform.getKoinOrNull()?.getOrNull<MemoryLruCache>()
    if (l1Cache != null) {
        if (clearAll) {
            l1Cache.clear()
        } else {
            l1Cache.pruneExpired()
            l1Cache.trimToBytes(CacheDefaults.DEFAULT_L1_MAX_BYTES / 2L)
        }
    }
    if (clearAll) {
        System.evictIdleConnections()
    }
}

/**
 * 应用级 Koin 配置，避免在 [App] 重组时重复创建配置对象。
 */
private val appKoinConfiguration = koinConfiguration(declaration = { initializeKoin() })

/**
 * 确保全局 Koin 容器已初始化。
 *
 * 在 Android 的 `Application.onCreate` 中提前调用，可避免首帧组合期创建容器，
 * 并在 Activity 重建时直接复用已有实例。
 */
fun ensureKoinStarted() {
    if (KoinPlatform.getKoinOrNull() == null) {
        startKoin {
            initializeKoin()
        }
    }
}

/**
 * 待处理的外部深度链接事件。
 *
 * 通过单调递增的 [id] 区分不同次唤起，即使连续打开相同 [url] 也能再次触发路由分发。
 *
 * @param id 单调递增的事件编号。
 * @param url 待路由的 Bangumi 完整链接。
 */
@Immutable
data class PendingDeepLink(
    val id: Long,
    val url: String,
)

@OptIn(ExperimentalCoilApi::class)
@Composable
fun App(
    pendingDeepLink: PendingDeepLink? = null,
    onDeepLinkConsumed: (Long) -> Unit = {},
) = KoinApplication(configuration = appKoinConfiguration) {
    val koin = getKoin()

    LaunchedEffect(koin) {
        // 延迟初始化并错峰执行缓存维护，避免冷启动首帧抢占 SQLite 与 IO
        delay(5000.milliseconds)
        val cacheInvalidationCoordinator: CacheInvalidationCoordinator = koin.get()
        cacheInvalidationCoordinator.start()
        withContext(Dispatchers.IO) {
            cacheInvalidationCoordinator.performStartupMaintenance()
        }
    }

    setSingletonImageLoaderFactory { context ->
        val apiClient: ApiClient = koin.get()
        var imageLoaderRef: ImageLoader? = null
        ImageLoader.Builder(context)
            // Coil 3 会在命中内存缓存时自动跳过淡入过渡，确保快速滚动复用已缓存图片时即时渲染。
            .crossfade(DEFAULT_IMAGE_CROSSFADE_MS)
            .fetcherCoroutineContext(Dispatchers.IO.limitedParallelism(6))
            .decoderCoroutineContext(Dispatchers.Default.limitedParallelism(2))
            .components {
                add(KtorNetworkFetcherFactory(httpClient = { apiClient.imageHttpClient }))
                add(ImageInterceptor { apiClient.config.douBanUA })
                add(
                    ImagePriorityGateInterceptor(
                        memoryCacheProvider = { imageLoaderRef?.memoryCache },
                        diskCacheProvider = { imageLoaderRef?.diskCache },
                    )
                )
                addPlatformGifSupport()
            }
            .memoryCachePolicy(CachePolicy.ENABLED)
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, 0.08)
                    .strongReferencesEnabled(true)
                    .weakReferencesEnabled(true)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(CacheStoragePaths.imageCacheDir().toPath())
                    .maxSizeBytes(128L * 1024 * 1024)
                    .build()
            }
            .build()
            .also {
                imageLoaderRef = it
                activeImageLoader = it
            }
    }

    val navigator = koinInject<Navigator>()
    val popupTipState = rememberPopupTipState()
    val popupLoadingState = rememberPopupLoadingState()
    val actionHandler = rememberAppActionHandler {
        navigator.navigate(it)
    }
    val currentOnDeepLinkConsumed by rememberUpdatedState(onDeepLinkConsumed)

    LaunchedEffect(pendingDeepLink?.id, actionHandler) {
        val deepLink = pendingDeepLink ?: return@LaunchedEffect
        actionHandler.openBgmLink(deepLink.url, jumpWeb = true)
        currentOnDeepLinkConsumed(deepLink.id)
    }

    // 全局状态
    val sharedViewModelStoreOwner = LocalViewModelStoreOwner.current
    val sharedViewModel = koinViewModel<SharedViewModel>(viewModelStoreOwner = requireNotNull(sharedViewModelStoreOwner))
    val appUpdatePopupState = rememberAlertDialogState()

    sharedViewModel.collectSideEffect { event ->
        when (event) {
            SharedEvent.OnShowAppUpdate -> appUpdatePopupState.show()
            SharedEvent.OnAppReleaseUpToDate -> popupTipState.showToast(getString(Res.string.settings_update_up_to_date))
            SharedEvent.OnAppReleaseCheckFailed -> popupTipState.showToast(getString(Res.string.settings_update_check_failed))
            SharedEvent.OnSessionExpired -> popupTipState.showToast(getString(Res.string.login_session_expired))
            is SharedEvent.OnRefresh -> Unit
        }
    }

    val scrollUpState = rememberScrollUpState()

    CompositionLocalProvider(
        LocalPopupTipState provides popupTipState,
        LocalPopupLoadingState provides popupLoadingState,
        LocalSharedViewModel provides sharedViewModel,
        LocalSharedModelStoreOwner provides sharedViewModelStoreOwner,
        LocalActionHandler provides actionHandler,
        LocalScrollUpState provides scrollUpState,
    ) {
        val quickCollectController = rememberSubjectQuickCollectController(
            onRequireSignIn = { navigator.navigate(Screen.SignIn) },
        )
        CompositionLocalProvider(
            LocalSubjectQuickCollect provides { subject -> quickCollectController.open(subject) },
            LocalSubjectQuickCollectWithType provides { subject, initialType ->
                quickCollectController.open(subject, initialTypeOverride = initialType)
            },
        ) {
            SharedStateProvider(stateFlow = sharedViewModel.container.stateFlow) {
                BgmAppTheme(modifier = Modifier.fillMaxSize()) {
                    BgmScreenNavGraph(navigator = navigator)

                    // Quick collect dialog
                    SubjectQuickCollectHost(controller = quickCollectController)

                    // Update（按需组合，避免首帧创建对话框状态机）
                    AppUpdateDialogHost(
                        state = appUpdatePopupState,
                        onDownload = { actionHandler.openInBrowser(it.htmlUrl) },
                    )

                    // Loading
                    PopupLoadingScreen(popupLoadingState)

                    // Toast
                    SnackbarHost(
                        modifier = Modifier
                            .navigationBarsPadding()
                            .padding(bottom = 92.dp)
                            .align(Alignment.BottomCenter),
                        hostState = popupTipState.state,
                        snackbar = { PopupTipContent(it) }
                    )
                }
            }
        }
    }
}

/**
 * 应用更新弹窗叶子宿主，仅订阅版本更新状态切片以避免更新检查引发根容器重组。
 *
 * @param state 更新弹窗状态控制器。
 * @param onDownload 点击下载更新时的回调。
 */
@Composable
private fun AppUpdateDialogHost(
    state: AlertDialogState,
    onDownload: (ComposeAppRelease) -> Unit,
) {
    val appRelease = currentAppReleaseState().appRelease
    if (state.showing && appRelease != ComposeAppRelease.Empty) {
        PopupUpdateDialog(
            release = appRelease,
            state = state,
            onDownload = onDownload,
        )
    }
}
