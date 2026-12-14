package io.github.andrianleah.lanternfish.designsystem

import androidx.compose.ui.graphics.Color
import io.github.andrianleah.lanternfish.core.color.AppPalette
import io.github.andrianleah.lanternfish.core.color.Argb
import io.github.andrianleah.lanternfish.core.color.ColorTokens

fun Argb.toColor(): Color = Color(value)

object LauncherColors {
    val Background = ColorTokens.Background.toColor()
    val SurfaceContainer = ColorTokens.SurfaceContainer.toColor()
    val SurfaceContainerHigh = ColorTokens.SurfaceContainerHigh.toColor()
    val SurfaceShape = ColorTokens.SurfaceShape.toColor()
    val ContentPrimary = ColorTokens.ContentPrimary.toColor()
    val ContentSecondary = ColorTokens.ContentSecondary.toColor()
    val ContentIcon = ColorTokens.ContentIcon.toColor()
    val ContentToolbar = ColorTokens.ContentToolbar.toColor()
    val FocusSurface = ColorTokens.FocusSurface.toColor()
    val FocusOnSurface = ColorTokens.FocusOnSurface.toColor()
    val FocusMuted = ColorTokens.FocusMuted.toColor()
    val Glow = ColorTokens.Glow.toColor()
}

data class AppColors(
    val brand: Color,
    val container: Color,
    val shape: Color,
    val onShape: Color,
    val text: Color,
)

fun AppPalette.toColors() = AppColors(
    brand = brand.toColor(),
    container = container.toColor(),
    shape = shape.toColor(),
    onShape = onShape.toColor(),
    text = text.toColor(),
)

/** Colours for an app whose palette has not loaded yet. */
val NeutralAppColors = AppColors(
    LauncherColors.ContentPrimary,
    LauncherColors.SurfaceContainer,
    LauncherColors.SurfaceShape,
    LauncherColors.ContentIcon,
    LauncherColors.ContentPrimary,
)

private fun pick(focused: Boolean, rest: Color, focus: Color) = if (focused) focus else rest

fun stateTile(focused: Boolean) = pick(focused, LauncherColors.SurfaceContainer, LauncherColors.FocusSurface)
fun stateOnTile(focused: Boolean) = pick(focused, LauncherColors.ContentSecondary, LauncherColors.FocusOnSurface)
fun stateLine(focused: Boolean) = pick(focused, LauncherColors.ContentIcon, LauncherColors.FocusOnSurface)
fun stateToolbarItem(focused: Boolean) = pick(focused, LauncherColors.SurfaceContainerHigh, LauncherColors.FocusSurface)
fun stateOnToolbarItem(focused: Boolean) = pick(focused, LauncherColors.ContentToolbar, LauncherColors.FocusOnSurface)
fun stateOnMenu(focused: Boolean) = pick(focused, LauncherColors.ContentPrimary, LauncherColors.FocusOnSurface)

object SwitchColors {
    fun onTrack(focused: Boolean) = pick(focused, LauncherColors.ContentPrimary, LauncherColors.FocusOnSurface)
    fun onThumb(focused: Boolean) = pick(focused, LauncherColors.FocusOnSurface, LauncherColors.FocusSurface)
    fun offTrack(focused: Boolean) = pick(focused, LauncherColors.SurfaceShape, LauncherColors.FocusMuted)
    fun offThumb(focused: Boolean) = pick(focused, LauncherColors.ContentSecondary, LauncherColors.ContentSecondary)
}
