package dev.deftu.bettercloaks.core.editor

import kotlin.math.abs

/**
 * Pointer input for a [CapeDocument], in texture pixels. Feed it [press], [drag] and [release]
 * from the mouse; each press-to-release of the pencil or eraser is one undo step, and drags are
 * joined by straight lines so fast moves leave no gaps. Pencil and eraser strokes don't allocate.
 *
 * [mirror] also paints the pixel flipped left to right within the same face, and
 * [mirrorFrontBack] the same spot of the cloth on the other side (front and back only). Both
 * apply to pencil and eraser, not to fill, and skip the elytra, whose two wings already share
 * one texture.
 */
class CapePainter(private val document: CapeDocument) {
    var tool = CapeTool.PENCIL
    var colour = OPAQUE_BLACK

    /** Square brush side in pixels, for pencil and eraser. */
    var size = 1
        set(value) {
            field = value.coerceIn(1, MAX_SIZE)
        }

    var mirror = false
    var mirrorFrontBack = false

    private var token = 0
    private var lastX = 0
    private var lastY = 0
    private var dirty = false
    private var stack = IntArray(0)

    /** True between a pencil or eraser [press] and its [release]. */
    val stroking get() = token != 0 && token == document.editToken

    fun press(x: Int, y: Int) {
        when (tool) {
            CapeTool.PENCIL, CapeTool.ERASER -> {
                token = document.beginEdit()
                lastX = clampX(x)
                lastY = clampY(y)
                dirty = false
                stamp(lastX, lastY)
                flush()
            }
            CapeTool.FILL -> fill(x, y)
            CapeTool.PICKER -> pickInto(x, y)
            CapeTool.SELECT -> Unit
        }
    }

    /** With [connect] false the brush stamps at (x, y) alone, for a stroke that jumps between surfaces; it stays one undo step. */
    fun drag(x: Int, y: Int, connect: Boolean = true) {
        if (tool == CapeTool.PICKER) {
            pickInto(x, y)
            return
        }

        if (!stroking) return
        val cx = clampX(x)
        val cy = clampY(y)
        if (connect) line(lastX, lastY, cx, cy) else stamp(cx, cy)
        lastX = cx
        lastY = cy
        flush()
    }

    fun release() {
        if (stroking) document.finishEdit()
        token = 0
    }

    /**
     * Flood-fills the 4-connected area of the start pixel's colour with [colour], staying inside
     * the face under the start pixel. One undo step. False if the pixel is on no face or the
     * area already has that colour.
     */
    fun fill(x: Int, y: Int): Boolean {
        release()
        val layout = document.layout
        val face = layout.faceAt(x, y) ?: return false
        val rect = layout.rect(face)
        val pixels = document.frame()
        val width = document.width
        val target = pixels[y * width + x]
        if (target == colour) return false

        val area = rect.width * rect.height
        if (stack.size < area) stack = IntArray(area)
        document.beginEdit()
        document.paint(x, y, colour)
        var top = 0
        stack[top++] = y * width + x
        while (top > 0) {
            val i = stack[--top]
            val px = i % width
            val py = i / width
            if (px > rect.x && pixels[i - 1] == target && document.paint(px - 1, py, colour)) stack[top++] = i - 1
            if (px < rect.x + rect.width - 1 && pixels[i + 1] == target && document.paint(px + 1, py, colour)) stack[top++] = i + 1
            if (py > rect.y && pixels[i - width] == target && document.paint(px, py - 1, colour)) stack[top++] = i - width
            if (py < rect.y + rect.height - 1 && pixels[i + width] == target && document.paint(px, py + 1, colour)) stack[top++] = i + width
        }

        document.changed()
        document.finishEdit()
        return true
    }

    private fun pickInto(x: Int, y: Int) {
        if (x < 0 || y < 0 || x >= document.width || y >= document.height) return
        colour = document.pixel(x, y)
    }

    private fun flush() {
        if (!dirty) return
        dirty = false
        document.changed()
    }

    // Pointer samples far outside the canvas would make long lines of clipped pixels.
    private fun clampX(x: Int) = x.coerceIn(-MAX_SIZE, document.width + MAX_SIZE)

    private fun clampY(y: Int) = y.coerceIn(-MAX_SIZE, document.height + MAX_SIZE)

    // Bresenham; the start pixel was stamped by the previous sample.
    private fun line(x0: Int, y0: Int, x1: Int, y1: Int) {
        val dx = abs(x1 - x0)
        val dy = -abs(y1 - y0)
        val sx = if (x0 < x1) 1 else -1
        val sy = if (y0 < y1) 1 else -1
        var err = dx + dy
        var x = x0
        var y = y0
        while (x != x1 || y != y1) {
            val e2 = 2 * err
            if (e2 >= dy) {
                err += dy
                x += sx
            }
            if (e2 <= dx) {
                err += dx
                y += sy
            }
            stamp(x, y)
        }
    }

    private fun stamp(cx: Int, cy: Int) {
        val left = cx - (size - 1) / 2
        val top = cy - (size - 1) / 2
        for (y in top until top + size) {
            for (x in left until left + size) plot(x, y)
        }
    }

    private fun plot(x: Int, y: Int) {
        val value = if (tool == CapeTool.ERASER) 0 else colour
        put(x, y, value)
        if (!mirror && !mirrorFrontBack) return
        val layout = document.layout
        val face = layout.faceAt(x, y) ?: return
        if (face == CapeFace.ELYTRA) return
        if (mirror) put(layout.mirrorX(face, x), y, value)
        if (!mirrorFrontBack) return
        val other = layout.opposite(face) ?: return
        val ox = layout.oppositeX(face, x)
        put(ox, y, value)
        if (mirror) put(layout.mirrorX(other, ox), y, value)
    }

    private fun put(x: Int, y: Int, value: Int) {
        if (document.paint(x, y, value)) dirty = true
    }

    private companion object {
        const val MAX_SIZE = 64
        const val OPAQUE_BLACK = 0xFF000000.toInt()
    }
}
