package top.xihale.bangumi.mini.shared.ui.component.button

import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import top.xihale.bangumi.mini.shared.core.types.CollectionEpisodeType
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.ui.theme.colorCollectionDoingContainer
import top.xihale.bangumi.mini.shared.ui.theme.colorCollectionDoingText
import top.xihale.bangumi.mini.shared.ui.theme.colorCollectionDoneContainer
import top.xihale.bangumi.mini.shared.ui.theme.colorCollectionDoneText
import top.xihale.bangumi.mini.shared.ui.theme.colorCollectionDroppedContainer
import top.xihale.bangumi.mini.shared.ui.theme.colorCollectionDroppedText
import top.xihale.bangumi.mini.shared.ui.theme.colorCollectionOnHoldContainer
import top.xihale.bangumi.mini.shared.ui.theme.colorCollectionOnHoldText
import top.xihale.bangumi.mini.shared.ui.theme.colorCollectionWishContainer
import top.xihale.bangumi.mini.shared.ui.theme.colorCollectionWishText
import top.xihale.bangumi.mini.shared.ui.theme.colorStateAiredBorder
import top.xihale.bangumi.mini.shared.ui.theme.colorStateAiredContainer
import top.xihale.bangumi.mini.shared.ui.theme.colorStateAiredText
import top.xihale.bangumi.mini.shared.ui.theme.colorStateAiringContainer
import top.xihale.bangumi.mini.shared.ui.theme.colorStateAiringText

@Composable
fun collectionButtonColors(@CollectionType type: Int): ButtonColors = when (type) {
    CollectionType.WISH -> ButtonDefaults.textButtonColors(
        contentColor = colorCollectionWishText,
        containerColor = colorCollectionWishContainer
    )

    CollectionType.DOING -> ButtonDefaults.textButtonColors(
        contentColor = colorCollectionDoingText,
        containerColor = colorCollectionDoingContainer
    )

    CollectionType.DONE -> ButtonDefaults.textButtonColors(
        contentColor = colorCollectionDoneText,
        containerColor = colorCollectionDoneContainer
    )

    CollectionType.ASIDE -> ButtonDefaults.textButtonColors(
        contentColor = colorCollectionOnHoldText,
        containerColor = colorCollectionOnHoldContainer
    )

    CollectionType.DROP -> ButtonDefaults.textButtonColors(
        contentColor = colorCollectionDroppedText,
        containerColor = colorCollectionDroppedContainer
    )

    else -> ButtonDefaults.textButtonColors(
        contentColor = MaterialTheme.colorScheme.onPrimary,
        containerColor = MaterialTheme.colorScheme.primary
    )
}

@Composable
fun episodeCollectionButtonColors(
    @CollectionEpisodeType type: Int,
    isAiring: Boolean,
    isAired: Boolean,
): EpisodeButtonColors = when {
    // 看过
    type == CollectionEpisodeType.DONE -> EpisodeButtonColors(
        contentColor = colorCollectionDoneText,
        containerColor = colorCollectionDoneContainer,
        borderColor = Color.Transparent
    )
    // 想看
    type == CollectionEpisodeType.WISH -> EpisodeButtonColors(
        contentColor = colorCollectionWishText,
        containerColor = colorCollectionWishContainer,
        borderColor = Color.Transparent
    )
    // 抛弃
    type == CollectionEpisodeType.DROPPED -> EpisodeButtonColors(
        contentColor = colorCollectionDroppedText,
        containerColor = colorCollectionDroppedContainer,
        borderColor = Color.Transparent
    )

    isAiring -> EpisodeButtonColors(
        contentColor = colorStateAiringText,
        containerColor = colorStateAiringContainer,
        borderColor = Color.Transparent
    )

    isAired -> EpisodeButtonColors(
        contentColor = colorStateAiredText,
        containerColor = colorStateAiredContainer,
        borderColor = colorStateAiredBorder
    )

    else -> EpisodeButtonColors(
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        borderColor = Color.Transparent
    )
}

@Immutable
data class EpisodeButtonColors(
    val containerColor: Color,
    val contentColor: Color,
    val borderColor: Color,
)
