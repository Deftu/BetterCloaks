package dev.deftu.bettercloaks.core.mesh

import dev.deftu.bettercloaks.core.mesh.CapeMesher.Companion.TEXELS_ACROSS
import dev.deftu.bettercloaks.core.mesh.CapeMesher.Companion.TEXELS_DOWN

internal class TexelGrid {
    val points = FloatArray(COLS * ROWS * 3)

    fun resample(src: FloatArray, cols: Int, rows: Int) {
        for (b in 0 until ROWS) {
            val t = b.toFloat() / TEXELS_DOWN * (rows - 1)
            val j0 = minOf(t.toInt(), rows - 2)
            val ft = t - j0
            for (a in 0 until COLS) {
                val s = a.toFloat() / TEXELS_ACROSS * (cols - 1)
                val i0 = minOf(s.toInt(), cols - 2)
                val fs = s - i0
                val p00 = (j0 * cols + i0) * 3
                val p10 = p00 + 3
                val p01 = p00 + cols * 3
                val p11 = p01 + 3
                val o = index(a, b) * 3
                for (k in 0 until 3) {
                    val top = src[p00 + k] + (src[p10 + k] - src[p00 + k]) * fs
                    val bottom = src[p01 + k] + (src[p11 + k] - src[p01 + k]) * fs
                    points[o + k] = top + (bottom - top) * ft
                }
            }
        }
    }

    fun index(a: Int, b: Int) = b * COLS + a

    // Bilinear sample at (s, t) in texel units.
    fun sample(s: Float, t: Float, out: FloatArray) {
        val a0 = minOf(s.toInt(), COLS - 2)
        val b0 = minOf(t.toInt(), ROWS - 2)
        val fs = s - a0
        val ft = t - b0
        val p00 = index(a0, b0) * 3
        val p10 = p00 + 3
        val p01 = p00 + COLS * 3
        val p11 = p01 + 3
        for (k in 0 until 3) {
            val top = points[p00 + k] + (points[p10 + k] - points[p00 + k]) * fs
            val bottom = points[p01 + k] + (points[p11 + k] - points[p01 + k]) * fs
            out[k] = top + (bottom - top) * ft
        }
    }

    companion object {
        const val COLS = TEXELS_ACROSS + 1
        const val ROWS = TEXELS_DOWN + 1
    }
}
