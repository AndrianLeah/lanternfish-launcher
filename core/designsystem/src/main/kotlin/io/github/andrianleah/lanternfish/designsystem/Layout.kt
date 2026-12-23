package io.github.andrianleah.lanternfish.designsystem

import androidx.compose.ui.unit.dp
import io.github.andrianleah.lanternfish.core.screen.ScreenGrid

/**
 * Where things sit on the screen: Android TV's safe area of 48 × 27 dp, doubled for the 1920 grid, and the gap of
 * Material 3 Expressive's connected groups (the joined rows of a setting, the toolbar's pair). Gaps between components
 * a screen lays out sit on a 16 grid, padding and gaps inside a component on an 8 grid.
 */
object LayoutTokens {
    val MarginHorizontal = 96.dp
    val MarginVertical = 54.dp
    val ConnectedGap = 4.dp

    /** The screen's width on the launcher's grid: what a full-screen photo is drawn across. */
    val ScreenWidth = ScreenGrid.WIDTH.dp
}
