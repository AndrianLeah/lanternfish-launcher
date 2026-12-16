package io.github.andrianleah.lanternfish.feature.apps

import androidx.compose.ui.unit.dp

/** All apps: the title, then the apps in eight columns between the screen's margins. */
internal object AppGridTokens {
    val TileWidth = 204.dp

    /** Eight columns of 204 with gaps of 16 would end 16 inside the right margin: the design keeps 14. */
    val Gap = 14.dp

    val Top = 84.dp
    val SubtitleTop = 190.dp
    val SubtitleIndent = 4.dp
    val GridTop = 256.dp
    val GridBottom = 40.dp

    /** An app's menu opens beside its tile, unless it would pass this line; then it opens on the other side. */
    val MenuOffsetX = 24.dp
    val MenuOffsetY = 40.dp
    val MenuRightLimit = 1800.dp
}
