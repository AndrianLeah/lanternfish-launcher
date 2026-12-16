package io.github.andrianleah.lanternfish.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** Material 3 Expressive's corner scale, doubled for the launcher's 1920-wide grid. A pill is half its height: full. */
object CornerTokens {
    val None = 0.dp
    val ExtraSmall = 8.dp
    val Small = 16.dp
    val Medium = 24.dp
    val Large = 32.dp
    val LargeIncreased = 40.dp
    val ExtraLarge = 56.dp
    val ExtraLargeIncreased = 64.dp
    val ExtraExtraLarge = 96.dp
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val LauncherShapes: Shapes = Shapes(
    extraSmall = RoundedCornerShape(CornerTokens.ExtraSmall),
    small = RoundedCornerShape(CornerTokens.Small),
    medium = RoundedCornerShape(CornerTokens.Medium),
    large = RoundedCornerShape(CornerTokens.Large),
    extraLarge = RoundedCornerShape(CornerTokens.ExtraLarge),
    largeIncreased = RoundedCornerShape(CornerTokens.LargeIncreased),
    extraLargeIncreased = RoundedCornerShape(CornerTokens.ExtraLargeIncreased),
    extraExtraLarge = RoundedCornerShape(CornerTokens.ExtraExtraLarge),
)
