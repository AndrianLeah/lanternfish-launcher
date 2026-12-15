package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer

/**
 * A text that comes and goes, as opaque as [alpha] says. It is drawn straight to the screen, each thing in it fainter: a
 * layer of its own would need a picture as large as it is, and another one at each frame while its place grows.
 */
fun Modifier.fading(alpha: GraphicsLayerScope.() -> Float, more: GraphicsLayerScope.() -> Unit = {}): Modifier = graphicsLayer {
    this.alpha = alpha().coerceIn(0f, 1f)
    compositingStrategy = CompositingStrategy.ModulateAlpha
    more()
}
