package com.xiaoyv.bangumi.shared.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

// =====================================
// Light Theme (Pure Crisp Paper + Bangumi Sakura)
// =====================================
val primaryLight = Color(0xFFD9626C)
val onPrimaryLight = Color(0xFFFFFFFF)
val primaryContainerLight = Color(0xFFFDECEF)
val onPrimaryContainerLight = Color(0xFF7A2B36)

val secondaryLight = Color(0xFF475569)
val onSecondaryLight = Color(0xFFFFFFFF)
val secondaryContainerLight = Color(0xFFECEFF4)
val onSecondaryContainerLight = Color(0xFF0F172A)

val tertiaryLight = Color(0xFF2574E8)
val onTertiaryLight = Color(0xFFFFFFFF)
val tertiaryContainerLight = Color(0xFFE6F0FD)
val onTertiaryContainerLight = Color(0xFF154CA1)

val errorLight = Color(0xFFD63E46)
val onErrorLight = Color(0xFFFFFFFF)
val errorContainerLight = Color(0xFFFDECEE)
val onErrorContainerLight = Color(0xFF7A1C22)

val backgroundLight = Color(0xFFFFFFFF)
val onBackgroundLight = Color(0xFF0F172A)
val surfaceLight = Color(0xFFFFFFFF)
val onSurfaceLight = Color(0xFF0F172A)

val surfaceVariantLight = Color(0xFFF0F2F6)
val onSurfaceVariantLight = Color(0xFF475569)

val outlineLight = Color(0x140F172A)
val outlineVariantLight = Color(0x0D0F172A)
val scrimLight = Color(0xFF000000)

val inverseSurfaceLight = Color(0xFF13161C)
val inverseOnSurfaceLight = Color(0xFFF2F4F8)
val inversePrimaryLight = Color(0xFFF28BA8)

val surfaceDimLight = Color(0xFFF0F2F6)
val surfaceBrightLight = Color(0xFFFFFFFF)
val surfaceContainerLowestLight = Color(0xFFFFFFFF)
val surfaceContainerLowLight = Color(0xFFF8F9FC)
val surfaceContainerLight = Color(0xFFF0F2F6)
val surfaceContainerHighLight = Color(0xFFECEFF4)
val surfaceContainerHighestLight = Color(0xFFDDE4EE)

// =====================================
// Dark Theme (Linear Obsidian 4-Tier + Bangumi Sakura)
// =====================================
val primaryDark = Color(0xFFF28BA8)
val onPrimaryDark = Color(0xFF3A1220)
val primaryContainerDark = Color(0xFF3A1E28)
val onPrimaryContainerDark = Color(0xFFFFD9E4)

val secondaryDark = Color(0xFF949BA6)
val onSecondaryDark = Color(0xFF0B0D11)
val secondaryContainerDark = Color(0xFF1C2029)
val onSecondaryContainerDark = Color(0xFFF2F4F8)

val tertiaryDark = Color(0xFF58A6FF)
val onTertiaryDark = Color(0xFF071B36)
val tertiaryContainerDark = Color(0xFF1A2F4B)
val onTertiaryContainerDark = Color(0xFFCDE4FF)

val errorDark = Color(0xFFF85149)
val onErrorDark = Color(0xFF3B0B0E)
val errorContainerDark = Color(0xFF36181C)
val onErrorContainerDark = Color(0xFFFFC9C6)

val backgroundDark = Color(0xFF0B0D11)
val onBackgroundDark = Color(0xFFF2F4F8)
val surfaceDark = Color(0xFF0B0D11)
val onSurfaceDark = Color(0xFFF2F4F8)

val surfaceVariantDark = Color(0xFF1C2029)
val onSurfaceVariantDark = Color(0xFF949BA6)

val outlineDark = Color(0x14FFFFFF)
val outlineVariantDark = Color(0x0DFFFFFF)
val scrimDark = Color(0xFF000000)

val inverseSurfaceDark = Color(0xFFF2F4F8)
val inverseOnSurfaceDark = Color(0xFF0F172A)
val inversePrimaryDark = Color(0xFFD9626C)

val surfaceDimDark = Color(0xFF0F1217)
val surfaceBrightDark = Color(0xFF2B3340)
val surfaceContainerLowestDark = Color(0xFF13161C)
val surfaceContainerLowDark = Color(0xFF0F1217)
val surfaceContainerDark = Color(0xFF13161C)
val surfaceContainerHighDark = Color(0xFF1C2029)
val surfaceContainerHighestDark = Color(0xFF2B3340)

// =====================================
// AMOLED Pure Black Surfaces (可选开关)
// =====================================
val backgroundAmoled = Color(0xFF000000)
val surfaceContainerLowestAmoled = Color(0xFF0A0A0A)
val surfaceContainerLowAmoled = Color(0xFF080808)
val surfaceContainerAmoled = Color(0xFF0A0A0A)
val surfaceContainerHighAmoled = Color(0xFF121212)
val surfaceContainerHighestAmoled = Color(0xFF242424)
val outlineAmoled = Color(0x1FFFFFFF)
val outlineVariantAmoled = Color(0x17FFFFFF)

/**
 * 对比度等级
 *
 * 用于根主题动态调节墨色对比与极细边框透明度。
 */
enum class ThemeContrast {
    STANDARD,
    MEDIUM,
    HIGH,
}

/**
 * 扩展语义表面色与业务色集合
 *
 * 补充 Material 3 `ColorScheme` 未覆盖的凹槽、分段轨道、骨架屏与语义胶囊色。
 */
@Immutable
data class BgmExtendedColors(
    val cardSurface: Color,
    val mediaWell: Color,
    val subtlePill: Color,
    val segmentedTrack: Color,
    val segmentedActive: Color,
    val cardBorder: Color,
    val hairline: Color,
    val textTertiary: Color,
    val shimmerBase: Color,
    val shimmerHighlight: Color,
    val infoInk: Color,
    val infoContainer: Color,
    val emeraldInk: Color,
    val emeraldContainer: Color,
    val coralInk: Color,
    val coralContainer: Color,
    val amberInk: Color,
    val amberContainer: Color,
    val purpleInk: Color,
    val purpleContainer: Color,
    val sakuraInk: Color,
    val sakuraContainer: Color,
)

val LightExtendedColors = BgmExtendedColors(
    cardSurface = Color(0xFFFFFFFF),
    mediaWell = Color(0xFFF0F2F6),
    subtlePill = Color(0xFFECEFF4),
    segmentedTrack = Color(0xFFE8ECF2),
    segmentedActive = Color(0xFFFFFFFF),
    cardBorder = Color(0x140F172A),
    hairline = Color(0x0D0F172A),
    textTertiary = Color(0xFF8896A8),
    shimmerBase = Color(0xFFE6ECF3),
    shimmerHighlight = Color(0xFFF6F8FB),
    infoInk = Color(0xFF2574E8),
    infoContainer = Color(0xFFE6F0FD),
    emeraldInk = Color(0xFF1A8754),
    emeraldContainer = Color(0xFFE6F6EE),
    coralInk = Color(0xFFD63E46),
    coralContainer = Color(0xFFFDECEE),
    amberInk = Color(0xFFC97A00),
    amberContainer = Color(0xFFFEF5E4),
    purpleInk = Color(0xFF7552BF),
    purpleContainer = Color(0xFFF2ECFC),
    sakuraInk = Color(0xFFC95B72),
    sakuraContainer = Color(0xFFFCEEF2),
)

val DarkExtendedColors = BgmExtendedColors(
    cardSurface = Color(0xFF13161C),
    mediaWell = Color(0xFF0F1217),
    subtlePill = Color(0xFF1C2029),
    segmentedTrack = Color(0xFF0F1217),
    segmentedActive = Color(0xFF242935),
    cardBorder = Color(0x14FFFFFF),
    hairline = Color(0x0DFFFFFF),
    textTertiary = Color(0xFF636B78),
    shimmerBase = Color(0xFF1E242D),
    shimmerHighlight = Color(0xFF2B3442),
    infoInk = Color(0xFF58A6FF),
    infoContainer = Color(0xFF1A2F4B),
    emeraldInk = Color(0xFF3FB950),
    emeraldContainer = Color(0xFF122B1E),
    coralInk = Color(0xFFF85149),
    coralContainer = Color(0xFF36181C),
    amberInk = Color(0xFFD29922),
    amberContainer = Color(0xFF302410),
    purpleInk = Color(0xFFA371F7),
    purpleContainer = Color(0xFF241B38),
    sakuraInk = Color(0xFFEA8BA0),
    sakuraContainer = Color(0xFF331B22),
)

val AmoledExtendedColors = DarkExtendedColors.copy(
    cardSurface = Color(0xFF0A0A0A),
    mediaWell = Color(0xFF080808),
    subtlePill = Color(0xFF121212),
    segmentedTrack = Color(0xFF0C0C0C),
    segmentedActive = Color(0xFF1E1E1E),
    cardBorder = Color(0x1FFFFFFF),
    hairline = Color(0x17FFFFFF),
    shimmerBase = Color(0xFF121212),
    shimmerHighlight = Color(0xFF1A1A1A),
)

val LocalBgmColors = staticCompositionLocalOf { LightExtendedColors }

/**
 * 按对比度等级调整三级墨色与边框透明度
 *
 * @param darkTheme 是否深色主题
 * @param contrast 对比度等级
 * @param base 基础扩展颜色
 */
internal fun BgmExtendedColors.withContrast(
    darkTheme: Boolean,
    contrast: ThemeContrast,
    base: BgmExtendedColors = this,
): BgmExtendedColors {
    if (contrast == ThemeContrast.STANDARD) return base
    val targetInk = if (darkTheme) Color.White else Color.Black
    val tertiaryLerp = if (contrast == ThemeContrast.HIGH) 0.55f else 0.25f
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
    return base.copy(
        textTertiary = lerp(base.textTertiary, targetInk, tertiaryLerp),
        cardBorder = targetInk.copy(alpha = borderAlpha),
        hairline = targetInk.copy(alpha = hairlineAlpha),
    )
}

// =====================================
// Bangumi 业务语义色（低饱和度调和，保持向后兼容命名）
// =====================================
val colorCollectionWishContainer = Color(0xFFD96B82)
val colorCollectionWishText = Color.White
val colorCollectionDoingContainer = Color(0xFF1A8754)
val colorCollectionDoneContainer = Color(0xFF2574E8)
val colorCollectionDoneContainerAlpha = Color(0x9F2574E8)
val colorCollectionDoneText = Color.White
val colorCollectionDoingText = Color.White
val colorCollectionOnHoldContainer = Color(0xFFC97A00)
val colorCollectionOnHoldText = Color.White
val colorCollectionDroppedContainer = Color(0xFFD63E46)
val colorCollectionDroppedText = Color.White
val colorStateAiringContainer = Color(0xFF1A8754)
val colorStateAiringText = Color.White
val colorStateAiredContainer = Color(0xFFE6F0FD)
val colorStateAiredText = Color(0xFF154CA1)
val colorStateAiredBorder = Color(0xFF2574E8)
val colorChartC1 = Color(0xFF5B9BD5)
val colorChartC2 = Color(0xFF5B86D5)
val colorChartC3 = Color(0xFF6B71D5)
val colorChartC4 = Color(0xFF8367D5)
val colorChartC5 = Color(0xFF9F67D5)
val colorChartC6 = Color(0xFFC267C9)
val colorChartC7 = Color(0xFFD96B82)
val colorRankBar1 = Color(0xFF1A8754)
val colorRankBar1Alpha = Color(0x331A8754)
val colorRankBar2 = Color(0xFF8896A8)
val colorRankBar2Alpha = Color(0x338896A8)
val colorChartStatisticsCollect = Color(0xFFD96B82)
val colorChartStatisticsFinish = Color(0xFF1A8754)
val colorChartStatisticsFinishRate = Color(0xFF2574E8)
val colorChartStatisticsAverage = Color(0xFFC97A00)
val colorChartStatisticsStander = Color(0xFF7552BF)
val colorChartStatisticsComments = Color(0xFF58A6FF)
val colorQuestionRight = Color(0xFF1A8754)
val colorQuestionError = Color(0xFFD63E46)
val colorFileVideo = Color(0xFF6161F3)
val colorFileAudio = Color(0xFF009688)
val colorFileImage = Color(0xFFD9626C)
val colorFileCode = Color(0xFF2574E8)
val colorFileOffice = Color(0xFFC95B72)
val colorFileZip = Color(0xFFC97A00)
val colorFileInstall = Color(0xFF7552BF)
val colorFileTxt = Color(0xFF7552BF)
