package dev.deftu.bettercloaks.editor.view

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor

/**
 * One side of a [TexelFace]: where texel boundaries cut it between texel coordinates `e0` (at
 * its start) and `e1` (at its end). Breakpoint k sits at texel coordinate [coord] k and mixes the
 * two ends by [w0] and [w1]. Those weights depend only on the two ends' coordinates, and mixing
 * as `a * w0 + b * w1` gives the same floats whichever end comes first, so two faces that share
 * an edge put bit-identical points on it.
 */
class TexelAxis {
    var cells = 0
        private set
    var coord = FloatArray(INITIAL)
        private set
    var w0 = FloatArray(INITIAL)
        private set
    var w1 = FloatArray(INITIAL)
        private set
    var texel = IntArray(INITIAL)
        private set

    fun set(e0: Float, e1: Float) {
        val length = e1 - e0
        if (abs(length) < DEGENERATE) {
            ensure(1)
            cells = 1
            coord[0] = e0
            coord[1] = e1
            w0[0] = 1f
            w1[0] = 0f
            w0[1] = 0f
            w1[1] = 1f
            texel[0] = floor((e0 + e1) * 0.5f).toInt()
            return
        }

        val first = floor(minOf(e0, e1) + SLACK).toInt() + 1
        val last = ceil(maxOf(e0, e1) - SLACK).toInt() - 1
        val lines = maxOf(0, last - first + 1)
        ensure(lines + 1)
        cells = lines + 1
        coord[0] = e0
        for (k in 1..lines) coord[k] = (if (length > 0f) first + k - 1 else last - k + 1).toFloat()
        coord[cells] = e1
        for (k in 0..cells) {
            w0[k] = (e1 - coord[k]) / length
            w1[k] = (coord[k] - e0) / length
        }

        for (k in 0 until cells) texel[k] = floor((coord[k] + coord[k + 1]) * 0.5f).toInt()
    }

    private fun ensure(cells: Int) {
        if (coord.size > cells) return
        val size = maxOf(cells + 1, coord.size * 2)
        coord = FloatArray(size)
        w0 = FloatArray(size)
        w1 = FloatArray(size)
        texel = IntArray(size)
    }

    private companion object {
        const val INITIAL = 32
        const val DEGENERATE = 1e-4f

        // A texel line this close to an end would only leave a sliver.
        const val SLACK = 1e-3f
    }
}
