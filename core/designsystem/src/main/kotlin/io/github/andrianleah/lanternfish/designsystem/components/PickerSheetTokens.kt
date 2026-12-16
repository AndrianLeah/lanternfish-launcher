package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import io.github.andrianleah.lanternfish.designsystem.CornerTokens

/** The side sheet of choices, over a scrim. */
internal object PickerSheetTokens {
    val Width = 620.dp
    val Corner = CornerTokens.Large
    val PaddingTop = 96.dp
    val Padding = 40.dp
    val Gap = 8.dp

    /** The room between the description and the first row. */
    val RowsTop = 20.dp

    const val SCRIM_ALPHA = 0.6f
    val ShadowRadius = 80.dp
    val ShadowOffset = DpOffset((-24).dp, 0.dp)
    const val SHADOW_ALPHA = 0.8f
}

/** A row of a sheet, an option or a folder: square-ish at rest, a pill in focus. */
internal object ChoiceRowTokens {
    val Width = 540.dp
    val Height = 74.dp
    val RestCorner = CornerTokens.Medium
    val FocusCorner = Height / 2
    val PaddingHorizontal = 24.dp
    val Gap = 16.dp
    val IconSize = 28.dp
    val RadioRing = 2.5.dp
    val RadioDot = 6.dp
}

/** A sheet's button, and the bar of an update's download. */
internal object SheetButtonTokens {
    val Width = 540.dp
    val Height = 74.dp
    val RestCorner = CornerTokens.Medium
    val FocusCorner = Height / 2
    val PaddingHorizontal = 24.dp
    val ProgressHeight = 8.dp
}
