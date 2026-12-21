package top.xihale.bangumi.mini.shared.ui.component.button

import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import top.xihale.bangumi.mini.shared.core.types.CollectionEpisodeType
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.ui.theme.semanticColors

/**
 * 根据条目收藏状态返回与 Zen 玫瑰粉/中性色调统一的实心/色调按钮配色。
 *
 * @param type 条目收藏状态类型。
 */
@Composable
fun collectionButtonColors(@CollectionType type: Int): ButtonColors {
    return when (type) {
        CollectionType.WISH -> ButtonDefaults.textButtonColors(
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )

        CollectionType.DOING -> ButtonDefaults.textButtonColors(
            contentColor = MaterialTheme.colorScheme.onPrimary,
            containerColor = MaterialTheme.colorScheme.primary
        )

        CollectionType.DONE -> ButtonDefaults.textButtonColors(
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        )

        CollectionType.ASIDE,
        CollectionType.DROP -> ButtonDefaults.textButtonColors(
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )

        else -> ButtonDefaults.textButtonColors(
            contentColor = MaterialTheme.colorScheme.onPrimary,
            containerColor = MaterialTheme.colorScheme.primary
        )
    }
}

/**
 * 根据剧集收藏状态与放送状态返回与 Zen 玫瑰粉/中性色调统一的按钮配色。
 *
 * @param type 剧集收藏状态类型。
 * @param isAiring 是否正在放送。
 * @param isAired 是否已放送。
 */
@Composable
fun episodeCollectionButtonColors(
    @CollectionEpisodeType type: Int,
    isAiring: Boolean,
    isAired: Boolean,
): EpisodeButtonColors {
    val semantic = MaterialTheme.semanticColors
    return when {
        // 看过
        type == CollectionEpisodeType.DONE -> EpisodeButtonColors(
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            borderColor = Color.Transparent
        )
        // 想看
        type == CollectionEpisodeType.WISH -> EpisodeButtonColors(
            contentColor = semantic.statusWish,
            containerColor = semantic.statusWishContainer,
            borderColor = Color.Transparent
        )
        // 抛弃
        type == CollectionEpisodeType.DROPPED -> EpisodeButtonColors(
            contentColor = semantic.statusDropped,
            containerColor = semantic.statusDroppedContainer,
            borderColor = Color.Transparent
        )

        isAiring -> EpisodeButtonColors(
            contentColor = semantic.airing,
            containerColor = semantic.airingContainer,
            borderColor = Color.Transparent
        )

        isAired -> EpisodeButtonColors(
            contentColor = MaterialTheme.colorScheme.onSurface,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            borderColor = Color.Transparent
        )

        else -> EpisodeButtonColors(
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            borderColor = Color.Transparent
        )
    }
}

@Immutable
data class EpisodeButtonColors(
    val containerColor: Color,
    val contentColor: Color,
    val borderColor: Color,
)
