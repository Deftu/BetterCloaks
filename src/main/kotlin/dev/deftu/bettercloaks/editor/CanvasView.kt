package dev.deftu.bettercloaks.editor

import dev.deftu.bettercloaks.core.editor.PixelRect
import kotlin.math.floor
import kotlin.math.pow

/**
 * Where the texture sits on the canvas: [zoom] screen pixels per texel, top-left corner at [x], [y].
 * Fitting frames the focused part of the texture, not the whole of it.
 */
class CanvasView {
    var zoom = 1f
        private set
    var x = 0f
        private set
    var y = 0f
        private set

    private var width = 0f
    private var height = 0f
    private var focusX = 0
    private var focusY = 0
    private var focusWidth = 0
    private var focusHeight = 0
    private var moved = false

    /** Keeps the view valid for this canvas and focus area; fits the area until the user zooms or pans. */
    fun layout(width: Float, height: Float, focus: PixelRect) {
        if (focus.x != focusX || focus.y != focusY || focus.width != focusWidth || focus.height != focusHeight) moved = false
        val resized = width != this.width || height != this.height
        if (moved && resized) {
            x += (width - this.width) * 0.5f
            y += (height - this.height) * 0.5f
        }

        this.width = width
        this.height = height
        focusX = focus.x
        focusY = focus.y
        focusWidth = focus.width
        focusHeight = focus.height
        if (!moved) fit()
    }

    fun fit() {
        if (focusWidth == 0 || width <= 0f) return
        zoom = fitZoom()
        x = (width - focusWidth * zoom) * 0.5f - focusX * zoom
        y = (height - focusHeight * zoom) * 0.5f - focusY * zoom
        moved = false
    }

    /** Zooms by whole steps around a canvas point, keeping the texel under it in place. */
    fun zoomAt(px: Float, py: Float, steps: Float) {
        val fit = fitZoom()
        val target = (zoom * ZOOM_STEP.pow(steps)).coerceIn(fit * MIN_ZOOM_OF_FIT, maxOf(fit, MAX_ZOOM))
        x = px - (px - x) * target / zoom
        y = py - (py - y) * target / zoom
        zoom = target
        moved = true
    }

    fun pan(dx: Float, dy: Float) {
        x += dx
        y += dy
        moved = true
    }

    fun texelX(px: Float): Int = floor((px - x) / zoom).toInt()

    fun texelY(py: Float): Int = floor((py - y) / zoom).toInt()

    private fun fitZoom() = minOf(width / focusWidth, height / focusHeight) * FIT_MARGIN

    private companion object {
        const val FIT_MARGIN = 0.9f
        const val ZOOM_STEP = 1.25f
        const val MIN_ZOOM_OF_FIT = 0.5f
        const val MAX_ZOOM = 96f
    }
}
