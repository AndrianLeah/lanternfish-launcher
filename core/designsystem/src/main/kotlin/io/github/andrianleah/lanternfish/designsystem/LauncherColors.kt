package io.github.andrianleah.lanternfish.designsystem

import androidx.compose.ui.graphics.Color
import io.github.andrianleah.lanternfish.core.color.Argb
import io.github.andrianleah.lanternfish.core.color.ColorTokens

fun Argb.toColor(): Color = Color(value)

object LauncherColors {
    val Background = ColorTokens.Background.toColor()
    val SurfaceContainerHigh = ColorTokens.SurfaceContainerHigh.toColor()
    val SurfaceShape = ColorTokens.SurfaceShape.toColor()
    val ContentPrimary = ColorTokens.ContentPrimary.toColor()
    val ContentSecondary = ColorTokens.ContentSecondary.toColor()
    val ContentIcon = ColorTokens.ContentIcon.toColor()
    val ContentToolbar = ColorTokens.ContentToolbar.toColor()
    val FocusSurface = ColorTokens.FocusSurface.toColor()
    val FocusOnSurface = ColorTokens.FocusOnSurface.toColor()
    val Tile = ColorTokens.Tile.toColor()
    val TileShape = ColorTokens.TileShape.toColor()
    val FocusShape = ColorTokens.FocusShape.toColor()
}

private fun pick(focused: Boolean, rest: Color, focus: Color) = if (focused) focus else rest

fun stateToolbarItem(focused: Boolean) = pick(focused, LauncherColors.SurfaceContainerHigh, LauncherColors.FocusSurface)
fun stateOnToolbarItem(focused: Boolean) = pick(focused, LauncherColors.ContentToolbar, LauncherColors.FocusOnSurface)
fun stateOnMenu(focused: Boolean) = pick(focused, LauncherColors.ContentPrimary, LauncherColors.FocusOnSurface)
