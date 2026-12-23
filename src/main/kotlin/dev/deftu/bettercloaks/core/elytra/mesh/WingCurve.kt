package dev.deftu.bettercloaks.core.elytra.mesh

import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

// The middle of the wing's thickness, one row per model pixel from root to tip. Bending keeps its length.
internal class WingCurve {
    val y = FloatArray(ROWS)
    val z = FloatArray(ROWS)
    val angle = FloatArray(ROWS)

    fun bend(flex: Float) {
        y[0] = TOP
        z[0] = MIDDLE_Z
        angle[0] = 0f
        for (row in 1 until ROWS) {
            val along = row.toFloat() / LAST_ROW
            angle[row] = flex * along * along
            val lean = (angle[row] + angle[row - 1]) * 0.5f
            y[row] = y[row - 1] + cos(lean)
            z[row] = z[row - 1] + sin(lean)
        }
    }

    /** One of this curve's arrays at a place in the texture, [v] texels down. */
    fun at(values: FloatArray, v: Float): Float {
        val row = (v - WingTexture.FIRST_V) * WingTexture.TEXEL_HEIGHT
        val above = min(row.toInt(), LAST_ROW - 1)
        return values[above] + (values[above + 1] - values[above]) * (row - above)
    }

    companion object {
        // Vanilla's 10 × 20 × 2 wing box, grown by 1 on every side.
        const val TOP = -1f
        const val ROWS = 23
        const val LAST_ROW = ROWS - 1
        const val INNER_X = 1f
        const val OUTER_X = 11f
        const val MIDDLE_Z = 1f
    }
}
