package top.xihale.bangumi.mini.shared.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// ===================
// Light Theme (Warm Editorial Paper)
// ===================
val primaryLight = Color(0xFFD84B5F)
val onPrimaryLight = Color(0xFFFFFFFF)
val primaryContainerLight = Color(0xFFFFD9DE)
val onPrimaryContainerLight = Color(0xFF5E1122)

val secondaryLight = Color(0xFF6F565B)
val onSecondaryLight = Color(0xFFFFFFFF)
val secondaryContainerLight = Color(0xFFF4E4E7)
val onSecondaryContainerLight = Color(0xFF2B1A1E)

val tertiaryLight = Color(0xFF456B74)
val onTertiaryLight = Color(0xFFFFFFFF)
val tertiaryContainerLight = Color(0xFFD2ECF2)
val onTertiaryContainerLight = Color(0xFF0F323B)

val errorLight = Color(0xFFBA1A1A)
val onErrorLight = Color(0xFFFFFFFF)
val errorContainerLight = Color(0xFFFFDAD6)
val onErrorContainerLight = Color(0xFF410002)

val backgroundLight = Color(0xFFFCF9F9)
val onBackgroundLight = Color(0xFF1E191A)
val surfaceLight = Color(0xFFFCF9F9)
val onSurfaceLight = Color(0xFF1E191A)

val surfaceVariantLight = Color(0xFFEAE1E3)
val onSurfaceVariantLight = Color(0xFF63585A)

val outlineLight = Color(0xFF8F8285)
val outlineVariantLight = Color(0xFFE6DCDE)
val scrimLight = Color(0xFF000000)

val inverseSurfaceLight = Color(0xFF332D2E)
val inverseOnSurfaceLight = Color(0xFFF7F0F1)
val inversePrimaryLight = Color(0xFFFFB2BD)

val surfaceDimLight = Color(0xFFE3D9DB)
val surfaceBrightLight = Color(0xFFFCF9F9)
val surfaceContainerLowestLight = Color(0xFFFFFFFF)
val surfaceContainerLowLight = Color(0xFFF7F2F3)
val surfaceContainerLight = Color(0xFFF1EAEB)
val surfaceContainerHighLight = Color(0xFFEAE1E3)
val surfaceContainerHighestLight = Color(0xFFE3D9DB)

// ===================
// Dark Theme (Obsidian Editorial)
// ===================
val primaryDark = Color(0xFFF09199)
val onPrimaryDark = Color(0xFF1D0B0E)
val primaryContainerDark = Color(0xFFF09199).copy(alpha = 0.16f)
val onPrimaryContainerDark = Color(0xFFFFD9DE)

val secondaryDark = Color(0xFFDEC0C6)
val onSecondaryDark = Color(0xFF3F2A2F)
val secondaryContainerDark = Color(0xFF26262E)
val onSecondaryContainerDark = Color(0xFFF4F4F6)

val tertiaryDark = Color(0xFF9ECAD4)
val onTertiaryDark = Color(0xFF0D3038)
val tertiaryContainerDark = Color(0xFF214851)
val onTertiaryContainerDark = Color(0xFFD2ECF2)

val errorDark = Color(0xFFFFB4AB)
val onErrorDark = Color(0xFF690005)
val errorContainerDark = Color(0xFF93000A)
val onErrorContainerDark = Color(0xFFFFDAD6)

val backgroundDark = Color(0xFF0F0F12)
val onBackgroundDark = Color(0xFFF4F4F6)
val surfaceDark = Color(0xFF0F0F12)
val onSurfaceDark = Color(0xFFF4F4F6)

val surfaceVariantDark = Color(0xFF1E1E24)
val onSurfaceVariantDark = Color(0xFFA1A1AA)

val outlineDark = Color(0xFF71717A)
val outlineVariantDark = Color.White.copy(alpha = 0.08f)
val scrimDark = Color(0xFF000000)

val inverseSurfaceDark = Color(0xFFF4F4F6)
val inverseOnSurfaceDark = Color(0xFF141418)
val inversePrimaryDark = Color(0xFFD84B5F)

val surfaceDimDark = Color(0xFF0A0A0C)
val surfaceBrightDark = Color(0xFF26262E)
val surfaceContainerLowestDark = Color(0xFF0A0A0C)
val surfaceContainerLowDark = Color(0xFF141418)
val surfaceContainerDark = Color(0xFF16161B)
val surfaceContainerHighDark = Color(0xFF1E1E24)
val surfaceContainerHighestDark = Color(0xFF26262E)

/**
 * Bangumi 业务语义扩展色板，统一管理评分、收藏状态与放送状态的明暗主题配色。
 *
 * @param starGold 评分星星与分数值强调色
 * @param starGoldContainer 评分徽章背景容器色
 * @param statusWish 想看状态前景或主色
 * @param statusWishContainer 想看状态柔和背景色
 * @param statusDoing 在看状态前景或主色
 * @param statusDoingContainer 在看状态柔和背景色
 * @param statusDone 看过状态前景或主色
 * @param statusDoneContainer 看过状态柔和背景色
 * @param statusOnHold 搁置状态前景或主色
 * @param statusOnHoldContainer 搁置状态柔和背景色
 * @param statusDropped 抛弃状态前景或主色
 * @param statusDroppedContainer 抛弃状态柔和背景色
 * @param airing 放送中状态色
 * @param airingContainer 放送中容器色
 * @param aired 已放送状态色
 * @param airedContainer 已放送容器色
 * @param onSolidStatus 实心状态标签上的文本或图标色
 */
@Immutable
data class BgmSemanticColors(
    val starGold: Color,
    val starGoldContainer: Color,
    val statusWish: Color,
    val statusWishContainer: Color,
    val statusDoing: Color,
    val statusDoingContainer: Color,
    val statusDone: Color,
    val statusDoneContainer: Color,
    val statusOnHold: Color,
    val statusOnHoldContainer: Color,
    val statusDropped: Color,
    val statusDroppedContainer: Color,
    val airing: Color,
    val airingContainer: Color,
    val aired: Color,
    val airedContainer: Color,
    val onSolidStatus: Color,
)

val LightBgmSemanticColors = BgmSemanticColors(
    starGold = Color(0xFFD98200),
    starGoldContainer = Color(0xFFFFF3DC),
    statusWish = Color(0xFFD84B5F),
    statusWishContainer = Color(0xFFFFD9DE),
    statusDoing = Color(0xFF2A8C55),
    statusDoingContainer = Color(0xFFDDF3E6),
    statusDone = Color(0xFF2E6FD9),
    statusDoneContainer = Color(0xFFE0ECFF),
    statusOnHold = Color(0xFFC77700),
    statusOnHoldContainer = Color(0xFFFFF0D6),
    statusDropped = Color(0xFFC93B3B),
    statusDroppedContainer = Color(0xFFFFE1E1),
    airing = Color(0xFF2A8C55),
    airingContainer = Color(0xFFDDF3E6),
    aired = Color(0xFF2E6FD9),
    airedContainer = Color(0xFFE0ECFF),
    onSolidStatus = Color(0xFFFFFFFF),
)

val DarkBgmSemanticColors = BgmSemanticColors(
    starGold = Color(0xFFEAB308),
    starGoldContainer = Color(0xFF352809),
    statusWish = Color(0xFFF09199),
    statusWishContainer = Color(0xFFF09199).copy(alpha = 0.16f),
    statusDoing = Color(0xFF66CF8E),
    statusDoingContainer = Color(0xFF163825),
    statusDone = Color(0xFF7DB2FF),
    statusDoneContainer = Color(0xFF182E4F),
    statusOnHold = Color(0xFFFFB347),
    statusOnHoldContainer = Color(0xFF3D290D),
    statusDropped = Color(0xFFFF7B7B),
    statusDroppedContainer = Color(0xFF45191B),
    airing = Color(0xFF66CF8E),
    airingContainer = Color(0xFF163825),
    aired = Color(0xFF7DB2FF),
    airedContainer = Color(0xFF182E4F),
    onSolidStatus = Color(0xFF1D0B0E),
)
