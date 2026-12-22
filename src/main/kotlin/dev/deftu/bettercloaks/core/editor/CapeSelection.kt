package dev.deftu.bettercloaks.core.editor

import kotlin.math.abs

/**
 * A box of pixels on one face that can be moved. Moved pixels float over the cape until
 * [deselect], so passing over other pixels doesn't erase them. Every drag is one undo step.
 */
class CapeSelection(private val document: CapeDocument) {
    /** The selected pixels that are on the face, or null when nothing is selected. */
    var visible: PixelRect? = null
        private set

    private var rect: PixelRect? = null
    private var face = PixelRect(0, 0, 0, 0)
    private var startX = 0
    private var startY = 0
    private var selecting = false
    private var moving = false

    // What floats, and the face without it. Only good while nothing else has changed the document.
    private var lifted = IntArray(0)
    private var under = IntArray(0)
    private var revision = -1

    fun press(x: Int, y: Int) {
        release()
        val current = rect
        startX = x
        startY = y
        if (current != null && visible?.contains(x, y) == true) {
            startX -= current.x
            startY -= current.y
            moving = true
            return
        }

        deselect()
        face = document.layout.rect(document.layout.faceAt(x, y) ?: return)
        selecting = true
    }

    fun drag(x: Int, y: Int) {
        if (selecting) {
            val cx = x.coerceIn(face.x, face.x + face.width - 1)
            val cy = y.coerceIn(face.y, face.y + face.height - 1)
            val left = minOf(startX, cx)
            val top = minOf(startY, cy)
            val width = abs(cx - startX) + 1
            val height = abs(cy - startY) + 1
            val box = rect
            if (box == null || box.x != left || box.y != top || box.width != width || box.height != height) show(PixelRect(left, top, width, height))
        } else if (moving) {
            moveTo(x - startX, y - startY)
        }
    }

    fun release() {
        if (moving) document.finishEdit()
        selecting = false
        moving = false
    }

    /** Moves the selected pixels as one undo step. */
    fun nudge(dx: Int, dy: Int) {
        val current = rect ?: return
        release()
        moveTo(current.x + dx, current.y + dy)
        document.finishEdit()
    }

    /** Makes the selected pixels see-through as one undo step, and keeps the box. */
    fun erase() {
        val current = rect ?: return
        release()
        lift(current)
        lifted.fill(0)
        document.beginEdit()
        repaint(current, current)
        document.finishEdit()
        revision = -1
    }

    fun deselect() {
        release()
        rect = null
        visible = null
        revision = -1
    }

    private fun moveTo(x: Int, y: Int) {
        val current = rect ?: return
        // One row and column always stay on the face, so there is something left to grab.
        val target = PixelRect(
            x.coerceIn(face.x - current.width + 1, face.x + face.width - 1),
            y.coerceIn(face.y - current.height + 1, face.y + face.height - 1),
            current.width,
            current.height,
        )
        if (target == current) return
        lift(current)
        if (document.editToken == 0) document.beginEdit()
        repaint(current, target)
        show(target)
    }

    private fun lift(from: PixelRect) {
        if (revision == document.revision) return
        val area = visible ?: return
        val pixels = document.frame()
        lifted = IntArray(from.width * from.height)
        under = IntArray(face.width * face.height)
        for (y in 0 until face.height) System.arraycopy(pixels, (face.y + y) * document.width + face.x, under, y * face.width, face.width)
        for (y in area.y until area.y + area.height) {
            for (x in area.x until area.x + area.width) {
                lifted[(y - from.y) * from.width + x - from.x] = pixels[y * document.width + x]
                under[(y - face.y) * face.width + x - face.x] = 0
            }
        }
    }

    private fun repaint(from: PixelRect, to: PixelRect) {
        val left = maxOf(face.x, minOf(from.x, to.x))
        val top = maxOf(face.y, minOf(from.y, to.y))
        val right = minOf(face.x + face.width, maxOf(from.x, to.x) + to.width)
        val bottom = minOf(face.y + face.height, maxOf(from.y, to.y) + to.height)
        for (y in top until bottom) {
            for (x in left until right) {
                val floating = if (to.contains(x, y)) lifted[(y - to.y) * to.width + x - to.x] else 0
                document.paint(x, y, if (floating != 0) floating else under[(y - face.y) * face.width + x - face.x])
            }
        }

        document.changed()
        revision = document.revision
    }

    private fun show(box: PixelRect) {
        rect = box
        val left = maxOf(box.x, face.x)
        val top = maxOf(box.y, face.y)
        visible = PixelRect(left, top, minOf(box.x + box.width, face.x + face.width) - left, minOf(box.y + box.height, face.y + face.height) - top)
    }
}
