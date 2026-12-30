package top.xihale.bangumi.mini

import android.content.Intent
import android.graphics.Color
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Bundle
import android.view.Display
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import top.xihale.bangumi.mini.shared.libnative.component.applyStatusBarPolicy
import top.xihale.bangumi.mini.shared.libnative.component.isStatusBarHidden
import top.xihale.bangumi.mini.shared.libnative.component.loadCachedHideStatusBar

class MainActivity : ComponentActivity() {
    private val deepLinkHolder = PendingDeepLinkHolder()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            deepLinkHolder.enqueue(extractDeepLinkUrl(intent))
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { splashScreenView ->
                splashScreenView.remove()
            }
        }
        enableEdgeToEdge(navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        loadCachedHideStatusBar(this)
        applyStatusBarPolicy(window, isStatusBarHidden)
        requestHighestRefreshRate()
        setContent {
            App(
                pendingDeepLink = deepLinkHolder.pending,
                onDeepLinkConsumed = deepLinkHolder::consume,
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deepLinkHolder.enqueue(extractDeepLinkUrl(intent))
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applyStatusBarPolicy(window, isStatusBarHidden)
        }
    }

    /**
     * 请求当前屏幕分辨率下可用的最高刷新率。
     *
     * 系统仍可能因省电、温控或设备刷新率策略降低实际刷新率。
     */
    private fun requestHighestRefreshRate() {
        val displayManager = getSystemService(DisplayManager::class.java)
        val display = displayManager.getDisplay(Display.DEFAULT_DISPLAY) ?: return

        val currentMode = display.mode
        val preferredMode = display.supportedModes
            .asSequence()
            .filter {
                it.physicalWidth == currentMode.physicalWidth &&
                        it.physicalHeight == currentMode.physicalHeight
            }
            .maxByOrNull { it.refreshRate }

        if (preferredMode == null) {
            return
        }

        if (preferredMode.modeId == currentMode.modeId) return

        window.attributes = window.attributes.apply {
            preferredDisplayModeId = preferredMode.modeId
            preferredRefreshRate = preferredMode.refreshRate
        }
    }
}
