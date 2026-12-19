@file:Suppress("SpellCheckingInspection")

package com.xiaoyv.bangumi

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import coil3.ImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.setSingletonImageLoaderFactory
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.request.CachePolicy
import coil3.request.crossfade
import com.xiaoyv.bangumi.shared.data.api.client.ApiClient
import com.xiaoyv.bangumi.shared.data.cache.CacheInvalidationCoordinator
import com.xiaoyv.bangumi.shared.data.manager.app.LocalPersonalState
import com.xiaoyv.bangumi.shared.data.manager.app.PersonalStateStore
import com.xiaoyv.bangumi.shared.data.manager.shared.LocalSharedModelStoreOwner
import com.xiaoyv.bangumi.shared.data.manager.shared.LocalSharedState
import com.xiaoyv.bangumi.shared.data.manager.shared.LocalSharedViewModel
import com.xiaoyv.bangumi.shared.data.manager.shared.SharedEvent
import com.xiaoyv.bangumi.shared.data.manager.shared.SharedViewModel
import com.xiaoyv.bangumi.shared.libnative.cache.CacheStoragePaths
import com.xiaoyv.bangumi.shared.libnative.gif.addPlatformGifSupport
import com.xiaoyv.bangumi.shared.ui.component.action.LocalActionHandler
import com.xiaoyv.bangumi.shared.ui.component.action.rememberAppActionHandler
import com.xiaoyv.bangumi.shared.ui.component.dialog.alert.rememberAlertDialogState
import com.xiaoyv.bangumi.shared.ui.component.image.ImageInterceptor
import com.xiaoyv.bangumi.shared.ui.component.navigation.Navigator
import com.xiaoyv.bangumi.shared.ui.component.popup.LocalPopupLoadingState
import com.xiaoyv.bangumi.shared.ui.component.popup.LocalPopupTipState
import com.xiaoyv.bangumi.shared.ui.component.popup.PopupLoadingScreen
import com.xiaoyv.bangumi.shared.ui.component.popup.PopupTipContent
import com.xiaoyv.bangumi.shared.ui.component.popup.PopupUpdateDialog
import com.xiaoyv.bangumi.shared.ui.component.popup.rememberPopupLoadingState
import com.xiaoyv.bangumi.shared.ui.component.popup.rememberPopupTipState
import com.xiaoyv.bangumi.shared.ui.component.scroll.LocalScrollUpState
import com.xiaoyv.bangumi.shared.ui.component.scroll.rememberScrollUpState
import com.xiaoyv.bangumi.shared.ui.theme.BgmAppTheme
import com.xiaoyv.bangumi.shared.ui.view.subject.LocalSubjectQuickCollect
import com.xiaoyv.bangumi.shared.ui.view.subject.SubjectQuickCollectHost
import com.xiaoyv.bangumi.shared.ui.view.subject.rememberSubjectQuickCollectController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import okio.Path.Companion.toPath
import org.koin.compose.KoinApplication
import org.koin.compose.getKoin
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.context.startKoin
import org.koin.dsl.koinConfiguration
import org.koin.mp.KoinPlatform
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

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

@OptIn(ExperimentalCoilApi::class)
@Composable
fun App() = KoinApplication(configuration = appKoinConfiguration) {
    val koin = getKoin()
    val personalStateStore: PersonalStateStore = koinInject()
    val cacheInvalidationCoordinator: CacheInvalidationCoordinator = koinInject()

    LaunchedEffect(cacheInvalidationCoordinator) {
        cacheInvalidationCoordinator.start()
        withContext(Dispatchers.IO) {
            cacheInvalidationCoordinator.performStartupMaintenance()
        }
    }

    setSingletonImageLoaderFactory { context ->
        val apiClient: ApiClient = koin.get()
        ImageLoader.Builder(context)
            .crossfade(true)
            .components {
                add(KtorNetworkFetcherFactory(apiClient.imageHttpClient))
                add(ImageInterceptor)
                addPlatformGifSupport()
            }
            .memoryCachePolicy(CachePolicy.ENABLED)
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, 0.3)
                    .strongReferencesEnabled(true)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(CacheStoragePaths.imageCacheDir().toPath())
                    .maxSizeBytes(512L * 1024 * 1024)
                    .build()
            }
            .build()
    }

    val navigator = koinInject<Navigator>()
    val popupTipState = rememberPopupTipState()
    val popupLoadingState = rememberPopupLoadingState()
    val actionHandler = rememberAppActionHandler {
        navigator.navigate(it)
    }

    // 全局状态
    val sharedViewModelStoreOwner = LocalViewModelStoreOwner.current
    val sharedViewModel = koinViewModel<SharedViewModel>(viewModelStoreOwner = requireNotNull(sharedViewModelStoreOwner))
    val sharedState by sharedViewModel.collectAsState()
    val personState by personalStateStore.state.collectAsStateWithLifecycle()
    val appUpdatePopupState = rememberAlertDialogState()

    sharedViewModel.collectSideEffect { event ->
        when (event) {
            SharedEvent.OnShowAppUpdate -> appUpdatePopupState.show()
            is SharedEvent.OnRefresh -> Unit
        }
    }

    val scrollUpState = rememberScrollUpState()

    CompositionLocalProvider(
        LocalPopupTipState provides popupTipState,
        LocalPopupLoadingState provides popupLoadingState,
        LocalSharedViewModel provides sharedViewModel,
        LocalSharedModelStoreOwner provides sharedViewModelStoreOwner,
        LocalSharedState provides sharedState,
        LocalActionHandler provides actionHandler,
        LocalPersonalState provides personState,
        LocalScrollUpState provides scrollUpState,
    ) {
        val quickCollectController = rememberSubjectQuickCollectController()
        CompositionLocalProvider(
            LocalSubjectQuickCollect provides quickCollectController::open,
        ) {
            BgmAppTheme(modifier = Modifier.fillMaxSize()) {
                BgmScreenNavGraph(navigator = navigator)

                // Quick collect dialog
                SubjectQuickCollectHost(controller = quickCollectController)

                // Update
                PopupUpdateDialog(
                    release = sharedState.appRelease,
                    state = appUpdatePopupState,
                    onDownload = { actionHandler.openInBrowser(it.htmlUrl) },
                )

                // Loading
                PopupLoadingScreen(popupLoadingState)

                // Toast
                SnackbarHost(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(bottom = 56.dp)
                        .align(Alignment.BottomCenter),
                    hostState = popupTipState.state,
                    snackbar = { PopupTipContent(it) }
                )
            }
        }
    }
}
