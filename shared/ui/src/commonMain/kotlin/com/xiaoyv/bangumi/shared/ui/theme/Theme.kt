package com.xiaoyv.bangumi.shared.ui.theme

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.xiaoyv.bangumi.shared.core.types.settings.SettingIndication
import com.xiaoyv.bangumi.shared.core.types.settings.SettingTheme
import com.xiaoyv.bangumi.shared.data.manager.shared.currentSettings
import com.xiaoyv.bangumi.shared.libnative.component.SideEffectForStatusBar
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
    surfaceTint = Color.Transparent,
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
    surfaceTint = Color.Transparent,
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

private val amoledDarkScheme = darkScheme.copy(
    background = backgroundAmoled,
    surface = backgroundAmoled,
    surfaceTint = Color.Transparent,
    surfaceContainerLowest = surfaceContainerLowestAmoled,
    surfaceContainerLow = surfaceContainerLowAmoled,
    surfaceContainer = surfaceContainerAmoled,
    surfaceContainerHigh = surfaceContainerHighAmoled,
    surfaceContainerHighest = surfaceContainerHighestAmoled,
    outline = outlineAmoled,
    outlineVariant = outlineVariantAmoled,
)

private fun ColorScheme.withContrast(
    darkTheme: Boolean,
    contrast: ThemeContrast,
): ColorScheme {
    if (contrast == ThemeContrast.STANDARD) return this
    val targetInk = if (darkTheme) Color.White else Color.Black
    val primaryInkLerp = if (contrast == ThemeContrast.HIGH) 1.0f else 0.35f
    val secondaryInkLerp = if (contrast == ThemeContrast.HIGH) 0.65f else 0.30f
    val borderAlpha = when {
        contrast == ThemeContrast.HIGH && darkTheme -> 0.42f
        contrast == ThemeContrast.HIGH -> 0.38f
        darkTheme -> 0.24f
        else -> 0.20f
    }
    val hairlineAlpha = when {
        contrast == ThemeContrast.HIGH && darkTheme -> 0.32f
        contrast == ThemeContrast.HIGH -> 0.28f
        darkTheme -> 0.18f
        else -> 0.14f
    }
    return copy(
        onBackground = lerp(onBackground, targetInk, primaryInkLerp),
        onSurface = lerp(onSurface, targetInk, primaryInkLerp),
        onSurfaceVariant = lerp(onSurfaceVariant, targetInk, secondaryInkLerp),
        outline = targetInk.copy(alpha = borderAlpha),
        outlineVariant = targetInk.copy(alpha = hairlineAlpha),
    )
}

/**
 * 便捷读取当前主题扩展颜色集合
 */
val bgmColors: BgmExtendedColors
    @Composable @ReadOnlyComposable
    get() = LocalBgmColors.current

/**
 * 判断当前是否处于深色主题
 */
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
 * 应用根主题容器
 *
 * 采用 Pure Crisp Paper（浅色）、Linear Obsidian 4-Tier（默认深色）与可选 AMOLED 纯黑，
 * 主色为 Refined Bangumi Sakura，全局强制 `surfaceTint = Color.Transparent`。
 *
 * @param modifier 外层修饰符
 * @param minWidthDp 最小逻辑宽度兜底
 * @param darkTheme 是否深色模式
 * @param pureBlackDarkMode 深色模式下是否启用 AMOLED 纯黑画布
 * @param contrast 对比度等级
 * @param reducedMotion 是否减弱动效
 * @param containerColor 背景容器色，传 `null` 不自动填充背景
 * @param content 子内容
 */
@Composable
fun BgmAppTheme(
    modifier: Modifier = Modifier,
    minWidthDp: Dp = 375.dp,
    darkTheme: Boolean = currentInDarkTheme(),
    pureBlackDarkMode: Boolean = false,
    contrast: ThemeContrast = ThemeContrast.STANDARD,
    reducedMotion: Boolean = false,
    containerColor: Color? = MaterialTheme.colorScheme.background,
    content: @Composable BoxScope.() -> Unit,
) = MinWidthDensityProvider(minWidthDp) {
    SideEffectForStatusBar(darkTheme)

    val colorScheme = remember(darkTheme, pureBlackDarkMode, contrast) {
        val base = when {
            darkTheme && pureBlackDarkMode -> amoledDarkScheme
            darkTheme -> darkScheme
            else -> lightScheme
        }
        base.withContrast(darkTheme = darkTheme, contrast = contrast)
    }

    val extendedColors = remember(darkTheme, pureBlackDarkMode, contrast) {
        val base = when {
            darkTheme && pureBlackDarkMode -> AmoledExtendedColors
            darkTheme -> DarkExtendedColors
            else -> LightExtendedColors
        }
        base.withContrast(darkTheme = darkTheme, contrast = contrast)
    }

    MaterialTheme(
        colorScheme = colorScheme,
        shapes = AppShapes,
        typography = rememberAppTypography(),
        content = {
            val rippleIndication = LocalIndication.current
            val contentMargins = rememberContentMargins()
            val settings = currentSettings()

            CompositionLocalProvider(
                LocalBgmColors provides extendedColors,
                LocalReducedMotion provides reducedMotion,
                LocalContentMargins provides contentMargins,
                LocalMinimumInteractiveComponentSize provides 20.dp,
                LocalContentColor provides colorScheme.onSurface,
                LocalIndication provides when (settings.ui.indication) {
                    SettingIndication.RIPPLE -> rippleIndication
                    SettingIndication.FADE -> DefaultIndication
                    else -> NoIndication
                }
            ) {
                Box(
                    modifier = if (containerColor == null) modifier else modifier.background(
                        containerColor
                    ),
                    content = content
                )
            }
        }
    )
}

/**
 * 某些设备最小宽度逻辑单位会被修改，这里强制恢复
 *
 * @param minWidthDp 最小逻辑宽度阈值
 * @param content 子内容
 */
@Composable
fun MinWidthDensityProvider(
    minWidthDp: Dp,
    content: @Composable () -> Unit,
) {
    val currentDensity = LocalDensity.current

    BoxWithConstraints {
        val scale = if (maxWidth < minWidthDp) maxWidth.value / minWidthDp.value else 1f

        val targetDensity = remember(currentDensity, scale) {
            Density(
                density = currentDensity.density * scale,
                fontScale = currentDensity.fontScale,
            )
        }

        CompositionLocalProvider(LocalDensity provides targetDensity, content = content)
    }
}

/**
 * 预览容器包装
 *
 * @param modifier 外层修饰符
 * @param darkTheme 是否深色预览
 * @param module 可选 Koin 预览模块
 * @param content 预览内容
 */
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
