package io.github.andrianleah.lanternfish.designsystem

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import kotlin.math.roundToInt

/**
 * Puts large digits, [size] as their font size, where the modifiers before it say by their own top edge: a line of text
 * has room above it that nobody sees, and at this size it would be a hundred pixels.
 */
fun Modifier.byDigits(size: Dp): Modifier = layout { measurable, constraints ->
    val text = measurable.measure(constraints)
    val above = text[FirstBaseline] - size.toPx() * LauncherType.DIGIT_HEIGHT
    layout(text.width, text.height) { text.place(0, -above.roundToInt()) }
}
