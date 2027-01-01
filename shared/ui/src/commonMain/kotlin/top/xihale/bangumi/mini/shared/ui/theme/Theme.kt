package top.xihale.bangumi.mini.shared.ui.theme

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.shared.core.types.settings.SettingIndication
import top.xihale.bangumi.mini.shared.core.types.settings.SettingTheme
import top.xihale.bangumi.mini.shared.data.manager.shared.currentSettings
import top.xihale.bangumi.mini.shared.libnative.component.SideEffectForStatusBar
import top.xihale.bangumi.mini.shared.ui.platform.component.dialog.LocalHideStatusBar
import top.xihale.bangumi.mini.shared.ui.platform.theme.LocalReducedMotion as PlatformLocalReducedMotion
import org.koin.compose.KoinApplicationPreview
import org.koin.dsl.ModuleDeclaration
import org.koin.dsl.module


private val lightScheme = lightColorScheme(
    primary = primaryLight,
    onPrimary = onPrimaryLight,
    primaryContainer = primaryContainerLight,
    onPrimaryContainer = onPrimaryContainerLight,
    secondary = secondaryLight,
    onSecondary = onSecondaryLight,
    secondaryContainer = secondaryContainerLight,
    onSecondaryContainer = onSecondaryContainerLight,
    tertiary = tertiaryLight,
    onTertiary = onTertiaryLight,
    tertiaryContainer = tertiaryContainerLight,
    onTertiaryContainer = onTertiaryContainerLight,
    error = errorLight,
    onError = onErrorLight,
    errorContainer = errorContainerLight,
    onErrorContainer = onErrorContainerLight,
    background = backgroundLight,
    onBackground = onBackgroundLight,
    surface = surfaceLight,
    onSurface = onSurfaceLight,
    surfaceVariant = surfaceVariantLight,
    onSurfaceVariant = onSurfaceVariantLight,
    outline = outlineLight,
    outlineVariant = outlineVariantLight,
    scrim = scrimLight,
    inverseSurface = inverseSurfaceLight,
    inverseOnSurface = inverseOnSurfaceLight,
    inversePrimary = inversePrimaryLight,
    surfaceDim = surfaceDimLight,
    surfaceBright = surfaceBrightLight,
    surfaceContainerLowest = surfaceContainerLowestLight,
    surfaceContainerLow = surfaceContainerLowLight,
    surfaceContainer = surfaceContainerLight,
    surfaceContainerHigh = surfaceContainerHighLight,
    surfaceContainerHighest = surfaceContainerHighestLight,
)

private val darkScheme = darkColorScheme(
    primary = primaryDark,
    onPrimary = onPrimaryDark,
    primaryContainer = primaryContainerDark,
    onPrimaryContainer = onPrimaryContainerDark,
    secondary = secondaryDark,
    onSecondary = onSecondaryDark,
    secondaryContainer = secondaryContainerDark,
    onSecondaryContainer = onSecondaryContainerDark,
    tertiary = tertiaryDark,
    onTertiary = onTertiaryDark,
    tertiaryContainer = tertiaryContainerDark,
    onTertiaryContainer = onTertiaryContainerDark,
    error = errorDark,
    onError = onErrorDark,
    errorContainer = errorContainerDark,
    onErrorContainer = onErrorContainerDark,
    background = backgroundDark,
    onBackground = onBackgroundDark,
    surface = surfaceDark,
    onSurface = onSurfaceDark,
    surfaceVariant = surfaceVariantDark,
    onSurfaceVariant = onSurfaceVariantDark,
    outline = outlineDark,
    outlineVariant = outlineVariantDark,
    scrim = scrimDark,
    inverseSurface = inverseSurfaceDark,
    inverseOnSurface = inverseOnSurfaceDark,
    inversePrimary = inversePrimaryDark,
    surfaceDim = surfaceDimDark,
    surfaceBright = surfaceBrightDark,
    surfaceContainerLowest = surfaceContainerLowestDark,
    surfaceContainerLow = surfaceContainerLowDark,
    surfaceContainer = surfaceContainerDark,
    surfaceContainerHigh = surfaceContainerHighDark,
    surfaceContainerHighest = surfaceContainerHighestDark,
)

@Composable
fun currentInDarkTheme(): Boolean {
    return when (currentSettings().ui.theme) {
        SettingTheme.SYSTEM -> isSystemInDarkTheme()
        SettingTheme.DARK -> true
        SettingTheme.LIGHT -> false
        else -> isSystemInDarkTheme()
    }
}


/**
 * 当前作用域是否启用系统减弱动态效果。
 */
val LocalReducedMotion = PlatformLocalReducedMotion

/**
 * 根据是否启用减弱动态效果选择对应的 Material 3 动态方案。
 *
 * @param reducedMotion 是否处于减弱动态效果模式；为 `true` 时回退至无弹性过冲的标准动态方案。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal fun resolveBgmMotionScheme(reducedMotion: Boolean): MotionScheme {
    return if (reducedMotion) {
        MotionScheme.standard()
    } else {
        MotionScheme.expressive()
    }
}

/**
 * 当前作用域的 Bangumi 业务语义扩展色板。
 */
val LocalBgmSemanticColors = staticCompositionLocalOf { LightBgmSemanticColors }

/**
 * 通过 [MaterialTheme] 便捷读取明暗自适应的 Bangumi 业务语义色板。
 */
val MaterialTheme.semanticColors: BgmSemanticColors
    @Composable
    @ReadOnlyComposable
    get() = LocalBgmSemanticColors.current

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BgmAppTheme(
    modifier: Modifier = Modifier,
    minWidthDp: Dp = 375.dp,
    darkTheme: Boolean = currentInDarkTheme(),
    containerColor: Color? = null,
    content: @Composable BoxScope.() -> Unit,
) = MinWidthDensityProvider(minWidthDp) {
    val settings = currentSettings()
    val hideStatusBar = settings.ui.hideStatusBar
    val reducedMotion = rememberPlatformReducedMotion()
    SideEffectForStatusBar(darkTheme, hideStatusBar)

    val targetColorScheme = if (darkTheme) darkScheme else lightScheme
    val targetSemanticColors = if (darkTheme) DarkBgmSemanticColors else LightBgmSemanticColors
    val resolvedContainerColor = containerColor ?: targetColorScheme.background

    CompositionLocalProvider(LocalReducedMotion provides reducedMotion) {
        MaterialExpressiveTheme(
            colorScheme = targetColorScheme,
            motionScheme = resolveBgmMotionScheme(LocalReducedMotion.current),
            shapes = BgmShapes,
            typography = rememberAppTypography(),
            content = {
                val rippleIndication = LocalIndication.current
                val fadeIndication = remember(darkTheme, reducedMotion) {
                    DefaultIndication(
                        darkTheme = darkTheme,
                        reducedMotion = reducedMotion,
                    )
                }
                val contentMargins = rememberContentMargins()

                CompositionLocalProvider(
                    LocalContentMargins provides contentMargins,
                    LocalBgmSemanticColors provides targetSemanticColors,
                    LocalHideStatusBar provides hideStatusBar,
                    LocalContentColor provides targetColorScheme.onSurface,
                    LocalIndication provides when (settings.ui.indication) {
                        SettingIndication.RIPPLE -> rippleIndication
                        SettingIndication.FADE -> fadeIndication
                        else -> NoIndication
                    }
                ) {
                    Box(
                        modifier = modifier.background(resolvedContainerColor),
                        content = content
                    )
                }
            }
        )
    }
}

/**
 * 某些设备最小宽度逻辑单位会被修改，这里强制恢复
 *
 * @param minWidthDp 页面期望的最小逻辑宽度
 * @param content 需要应用目标密度的子内容
 */
@Composable
fun MinWidthDensityProvider(
    minWidthDp: Dp,
    content: @Composable () -> Unit,
) {
    val currentDensity = LocalDensity.current
    val containerWidthPx = LocalWindowInfo.current.containerSize.width
    val maxWidthDp = with(currentDensity) { containerWidthPx.toDp() }
    val scale = if (containerWidthPx > 0 && maxWidthDp < minWidthDp) {
        maxWidthDp.value / minWidthDp.value
    } else {
        1f
    }

    val targetDensity = remember(currentDensity, scale) {
        if (scale == 1f) {
            currentDensity
        } else {
            Density(
                density = currentDensity.density * scale,
                fontScale = currentDensity.fontScale,
            )
        }
    }

    CompositionLocalProvider(LocalDensity provides targetDensity, content = content)
}

@Composable
fun PreviewColumn(
    modifier: Modifier = Modifier,
    darkTheme: Boolean = isSystemInDarkTheme(),
    module: ModuleDeclaration = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    KoinApplicationPreview(application = { module(moduleDeclaration = module) }) {
        BgmAppTheme(
            minWidthDp = 375.dp,
            darkTheme = darkTheme,
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier, content = content)
        }
    }
}
