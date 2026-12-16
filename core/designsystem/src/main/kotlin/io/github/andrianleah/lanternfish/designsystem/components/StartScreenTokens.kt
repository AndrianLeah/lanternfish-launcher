package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** The start screen: the lanternfish where the window's theme draws it, and its light. */
internal object StartScreenTokens {
    /** The logo's side: 102.4 dp on a TV's 960 dp wide screen, as in `start_window`, is this on the 1920 px design. */
    val LogoSize = 204.8.dp

    /** The amber of the light at the end of the lure in `ic_start`. */
    val Lure = Color(0xFFFFD27A)

    /** The ring the light grows into at its widest. */
    val RingWidth = 74.dp

    /** How far the fish swims up and down, and drifts back as its light leaves. */
    val Sway = 10.dp
    val DriftBack = 16.dp
}
