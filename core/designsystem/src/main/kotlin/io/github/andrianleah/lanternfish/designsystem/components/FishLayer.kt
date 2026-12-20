package io.github.andrianleah.lanternfish.designsystem.components

import android.graphics.Canvas
import android.graphics.RenderNode
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

/**
 * Confluenza drawn in a layer of its own at no more than [StartScreenTokens.FISH_MAX_WIDTH] ×
 * [StartScreenTokens.FISH_MAX_HEIGHT], then scaled to the screen. Its paths change on every frame, and the GPU's
 * renderer draws such paths on the CPU, at a cost that grows with their area: at 4K that was four times the work of
 * 1080p, and frames came late. The beams are soft-edged, and the scaled layer looks the same.
 *
 * One [RenderNode] is kept and recorded again on each frame: nothing is allocated per frame. A canvas that cannot draw
 * a layer, as a bitmap's, gets the picture itself.
 */
internal class FishLayer {
    private var node: RenderNode? = null

    /** Draws [renderer]'s frame at [motion] and [opening] on a [width] × [height] canvas. */
    fun draw(canvas: Canvas, width: Float, height: Float, renderer: ConfluenzaRenderer, motion: Float, opening: Float) {
        if (!canvas.isHardwareAccelerated || width <= 0f || height <= 0f) {
            renderer.draw(canvas, width, height, motion, opening)
            return
        }
        val size = size(width.roundToInt(), height.roundToInt(), StartScreenTokens.FISH_MAX_WIDTH, StartScreenTokens.FISH_MAX_HEIGHT)
        val layer = node ?: RenderNode(NAME).also {
            it.setUseCompositingLayer(true, null)
            node = it
        }
        layer.setPosition(0, 0, size.width, size.height)
        val recording = layer.beginRecording(size.width, size.height)
        try {
            renderer.draw(recording, size.width.toFloat(), size.height.toFloat(), motion, opening)
        } finally {
            layer.endRecording()
        }
        canvas.save()
        canvas.scale(width / size.width, height / size.height)
        canvas.drawRenderNode(layer)
        canvas.restore()
    }

    /** Lets the layer's buffer go, once the start screen is gone. */
    fun release() {
        node?.discardDisplayList()
        node = null
    }

    companion object {
        /** The size to draw a [width] × [height] screen's picture at: as large as fits [maxWidth] × [maxHeight], never larger than the screen. */
        fun size(width: Int, height: Int, maxWidth: Int, maxHeight: Int): IntSize {
            val factor = minOf(1f, maxWidth.toFloat() / width, maxHeight.toFloat() / height)
            return IntSize((width * factor).roundToInt(), (height * factor).roundToInt())
        }

        private const val NAME = "Confluenza"
    }
}
