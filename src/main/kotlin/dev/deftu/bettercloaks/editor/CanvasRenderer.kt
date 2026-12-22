package dev.deftu.bettercloaks.editor

import dev.deftu.bettercloaks.core.editor.CapeFace
import dev.deftu.bettercloaks.core.editor.CapeTool
import dev.deftu.bettercloaks.core.editor.PixelRect
import org.polyfrost.compose.render.FilterQuality
import org.polyfrost.compose.render.PolyBitmap
import org.polyfrost.compose.render.PolyRenderer
import org.polyfrost.compose.render.RenderContext
import kotlin.math.ceil
import kotlin.math.floor

/**
 * Draws the unfolded cape: the part of the texture the model in [wear] uses, with checkerboard,
 * pixels, grid, face outlines and the brush under the pointer.
 */
class CanvasRenderer(private val state: EditorState) {
    private var width = 0f
    private var height = 0f

    var wear = PreviewWear.CAPE
    private var focusWidth = 0
    private var capeFocus = PixelRect(0, 0, 0, 0)
    private var elytraFocus = PixelRect(0, 0, 0, 0)

    var outlineColour = OUTLINE
    var hoverColour = HOVER

    val submit: (RenderContext) -> Unit = { draw(it.renderer) }

    fun layout(width: Float, height: Float) {
        this.width = width
        this.height = height
        val doc = state.document ?: return
        state.view.layout(width, height, focus(doc.width))
    }

    private fun focus(textureWidth: Int): PixelRect {
        if (textureWidth != focusWidth) {
            val scale = textureWidth / BASE_WIDTH
            capeFocus = PixelRect(0, 0, CAPE_WIDTH * scale, CAPE_HEIGHT * scale)
            elytraFocus = PixelRect(CAPE_WIDTH * scale, 0, ELYTRA_WIDTH * scale, ELYTRA_HEIGHT * scale)
            focusWidth = textureWidth
        }

        return if (wear == PreviewWear.ELYTRA) elytraFocus else capeFocus
    }

    private fun draw(r: PolyRenderer) {
        val doc = state.document ?: return
        val bitmap = state.textures.canvas.bitmap ?: return
        val view = state.view
        val zoom = view.zoom
        val w = doc.width * zoom
        val h = doc.height * zoom
        val focus = focus(doc.width)
        r.save()
        r.clipRect(0f, 0f, width, height)
        r.save()
        r.clipRect(view.x + focus.x * zoom, view.y + focus.y * zoom, focus.width * zoom, focus.height * zoom)
        r.image(CHECKER, view.x, view.y, w, h, FilterQuality.None)
        r.image(bitmap, view.x, view.y, w, h, FilterQuality.None)
        if (zoom >= GRID_MIN_ZOOM) grid(r, doc.width, doc.height, zoom)
        r.restore()
        for (face in FACES) {
            if ((face == CapeFace.ELYTRA) != (wear == PreviewWear.ELYTRA)) continue
            val rect = doc.layout.rect(face)
            r.rectStroke(view.x + rect.x * zoom, view.y + rect.y * zoom, rect.width * zoom, rect.height * zoom, outlineColour, OUTLINE_WIDTH, 0f)
        }

        state.selected?.let { outline(r, view.x + it.x * zoom, view.y + it.y * zoom, it.width * zoom, it.height * zoom) }
        hover(r, doc.width, doc.height, zoom)
        r.restore()
    }

    private fun grid(r: PolyRenderer, textureWidth: Int, textureHeight: Int, zoom: Float) {
        val view = state.view
        val top = maxOf(view.y, 0f)
        val bottom = minOf(view.y + textureHeight * zoom, height)
        val left = maxOf(view.x, 0f)
        val right = minOf(view.x + textureWidth * zoom, width)
        if (bottom <= top || right <= left) return

        val firstColumn = maxOf(1, ceil((left - view.x) / zoom).toInt())
        val lastColumn = minOf(textureWidth - 1, floor((right - view.x) / zoom).toInt())
        for (column in firstColumn..lastColumn) r.rect(view.x + column * zoom, top, 1f, bottom - top, GRID, 0f)
        val firstRow = maxOf(1, ceil((top - view.y) / zoom).toInt())
        val lastRow = minOf(textureHeight - 1, floor((bottom - view.y) / zoom).toInt())
        for (row in firstRow..lastRow) r.rect(left, view.y + row * zoom, right - left, 1f, GRID, 0f)
    }

    private fun hover(r: PolyRenderer, textureWidth: Int, textureHeight: Int, zoom: Float) {
        val hx = state.hoverX
        val hy = state.hoverY
        if (hx !in 0 until textureWidth || hy !in 0 until textureHeight) return
        val brush = state.tool == CapeTool.PENCIL || state.tool == CapeTool.ERASER
        val size = if (brush) state.brushSize.intValue else 1
        val left = hx - (size - 1) / 2
        val top = hy - (size - 1) / 2
        val view = state.view
        val x = view.x + left * zoom
        val y = view.y + top * zoom
        outline(r, x, y, size * zoom, size * zoom)
    }

    private fun outline(r: PolyRenderer, x: Float, y: Float, width: Float, height: Float) {
        r.rectStroke(x - 1f, y - 1f, width + 2f, height + 2f, SHADOW, HOVER_WIDTH, 0f)
        r.rectStroke(x, y, width, height, hoverColour, HOVER_WIDTH, 0f)
    }

    private companion object {
        // The cape faces and the elytra net in a 64 × 32 texture.
        const val BASE_WIDTH = 64
        const val CAPE_WIDTH = 22
        const val CAPE_HEIGHT = 17
        const val ELYTRA_WIDTH = 24
        const val ELYTRA_HEIGHT = 22

        const val GRID_MIN_ZOOM = 8f
        const val OUTLINE_WIDTH = 1.5f
        const val HOVER_WIDTH = 1f
        const val GRID = 0x30000000
        const val OUTLINE = 0xC0FFFFFF.toInt()
        const val HOVER = 0xFFFFFFFF.toInt()
        const val SHADOW = 0x90000000.toInt()
        const val CHECKER_LIGHT = 0xFF9A9A9A.toInt()
        const val CHECKER_DARK = 0xFF6A6A6A.toInt()
        val FACES = CapeFace.entries.toTypedArray()

        // One cell per texel of a 64 × 32 cape, so the pattern lines up with the faces at any resolution.
        val CHECKER: PolyBitmap = run {
            val w = 64
            val h = 32
            val bytes = ByteArray(w * h * 4)
            for (i in 0 until w * h) {
                val c = if ((i % w + i / w) % 2 == 0) CHECKER_LIGHT else CHECKER_DARK
                bytes[i * 4] = (c shr 16).toByte()
                bytes[i * 4 + 1] = (c shr 8).toByte()
                bytes[i * 4 + 2] = c.toByte()
                bytes[i * 4 + 3] = -1
            }
            PolyBitmap(w, h, bytes)
        }
    }
}
