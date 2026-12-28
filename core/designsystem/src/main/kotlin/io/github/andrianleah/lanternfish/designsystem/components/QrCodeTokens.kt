package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.andrianleah.lanternfish.designsystem.CornerTokens

/** A report's code: on white, the longest one at 8 px a module, which a phone reads from the sofa. */
internal object QrCodeTokens {
    val Size = 776.dp
    val Corner = CornerTokens.ExtraLargeIncreased
    val Panel = Color.White

    /** What a camera needs free around a code, in modules. */
    const val QUIET = 4
}

/** One thing to do on the phone: its number on a shape, and what it is. */
internal object ReportStepTokens {
    val ShapeSize = 64.dp
    val Gap = 24.dp
}
