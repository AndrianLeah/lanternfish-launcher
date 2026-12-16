package io.github.andrianleah.lanternfish.core.ui.fullres

import android.graphics.Color
import android.graphics.PorterDuff
import android.view.SurfaceHolder
import android.view.View

/** Draws [content] into the layer behind [holder], at its own size. Throws when the layer cannot be drawn. */
internal fun interface LayerDrawer {
    fun draw(holder: SurfaceHolder, content: View)
}

/**
 * The layer's hardware canvas, cleared to transparent so the moving background shows where the interface paints
 * nothing, then the interface drawn into it pixel for pixel: it is laid out at the layer's size, so its text, shapes
 * and icons are made at the display's resolution. (Drawn at the window's size and scaled up, Compose's text and vector
 * icons stay as soft as the window's.)
 */
internal object SurfaceLayerDrawer : LayerDrawer {
    override fun draw(holder: SurfaceHolder, content: View) {
        val surface = holder.surface
        val canvas = surface.lockHardwareCanvas()
        try {
            canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
            content.draw(canvas)
        } finally {
            surface.unlockCanvasAndPost(canvas)
        }
    }
}
