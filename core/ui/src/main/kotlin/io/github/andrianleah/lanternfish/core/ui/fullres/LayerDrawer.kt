package io.github.andrianleah.lanternfish.core.ui.fullres

import android.graphics.Color
import android.graphics.PorterDuff
import android.view.SurfaceHolder
import android.view.View

/** Draws [content] into the layer behind [holder], [scale] times its size. Throws when the layer cannot be drawn. */
internal fun interface LayerDrawer {
    fun draw(holder: SurfaceHolder, scale: Float, content: View)
}

/**
 * The layer's hardware canvas, cleared to transparent so the moving background shows where the interface paints
 * nothing, then the interface drawn into it scaled up: text and shapes are drawn at the display's resolution rather
 * than enlarged afterwards.
 */
internal object SurfaceLayerDrawer : LayerDrawer {
    override fun draw(holder: SurfaceHolder, scale: Float, content: View) {
        val surface = holder.surface
        val canvas = surface.lockHardwareCanvas()
        try {
            canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
            canvas.scale(scale, scale)
            content.draw(canvas)
        } finally {
            surface.unlockCanvasAndPost(canvas)
        }
    }
}
