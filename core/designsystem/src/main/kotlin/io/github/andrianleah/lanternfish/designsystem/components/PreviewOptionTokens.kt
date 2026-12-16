package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.ui.unit.dp
import io.github.andrianleah.lanternfish.designsystem.CornerTokens

/** A style to choose, as a small drawing of it with its name under it. */
internal object PreviewOptionTokens {
    val RestCorner = CornerTokens.Medium
    val FocusCorner = CornerTokens.Large

    /** The drawing's corners follow the option's, this much inside them. */
    val Inset = 8.dp
    val PaddingBottom = 16.dp
    val Gap = 8.dp
}

/** A photo to choose, in a frame. */
internal object PhotoOptionTokens {
    val Height = 158.dp
    val Corner = CornerTokens.Medium
    val Inset = 8.dp
    val PhotoCorner = CornerTokens.Small
}

/** An app's icon, as the settings show it, on a disc. */
internal object IconPreviewTokens {
    val Size = 92.dp
    val IconSize = 46.dp
}
