package dev.deftu.bettercloaks.editor

import androidx.compose.runtime.mutableIntStateOf
import org.polyfrost.compose.render.PolyBitmap

/**
 * A UI bitmap of part of an ARGB frame, blown up so it is at least [minWidth] wide. The renderer
 * samples bitmaps linearly; whole-pixel upscaling keeps small capes sharp there.
 *
 * A filled bitmap must not change afterwards (textures are cached by identity), so each [fill]
 * writes into the next of a few byte buffers and wraps it in a new bitmap of the same lineage.
 */
class CapeBitmap(private val minWidth: Int) {
    private val lineage = Any()
    private val buffers = arrayOfNulls<ByteArray>(RING)
    private var next = 0

    var bitmap: PolyBitmap? = null
        private set

    /** Set when the source changed and [fill] hasn't run since. */
    var stale = true

    /** Moves on every [fill], for views that redraw only when it changes. */
    val version = mutableIntStateOf(0)

    @Suppress("LongParameterList") // one rectangle of one frame
    fun fill(argb: IntArray, stride: Int, x: Int, y: Int, width: Int, height: Int) {
        val factor = maxOf(1, minWidth / width)
        val w = width * factor
        val h = height * factor
        val rowBytes = w * 4
        var bytes = buffers[next]
        if (bytes == null || bytes.size != rowBytes * h) {
            bytes = ByteArray(rowBytes * h)
            buffers[next] = bytes
        }

        for (sy in 0 until height) {
            val start = sy * factor * rowBytes
            var o = start
            val src = (y + sy) * stride + x
            for (sx in 0 until width) {
                o = put(bytes, o, argb[src + sx], factor)
            }

            for (k in 1 until factor) System.arraycopy(bytes, start, bytes, start + k * rowBytes, rowBytes)
        }

        next = (next + 1) % RING
        val filled = PolyBitmap(w, h, bytes)
        BitmapLineage.tag(filled, lineage)
        bitmap = filled
        stale = false
        version.intValue++
    }

    private fun put(bytes: ByteArray, at: Int, c: Int, repeat: Int): Int {
        val r = (c shr 16).toByte()
        val g = (c shr 8).toByte()
        val b = c.toByte()
        val a = (c ushr 24).toByte()
        var o = at
        repeat(repeat) {
            bytes[o] = r
            bytes[o + 1] = g
            bytes[o + 2] = b
            bytes[o + 3] = a
            o += 4
        }

        return o
    }

    private companion object {
        // A buffer is written again three fills later, after the renderer has uploaded it.
        const val RING = 3
    }
}
