package dev.deftu.bettercloaks.core.mesh

import dev.deftu.bettercloaks.core.mesh.CapeMesher.Companion.TEXELS_ACROSS
import dev.deftu.bettercloaks.core.mesh.CapeMesher.Companion.TEXELS_DOWN
import kotlin.math.abs

internal class VoxelMesh(private val quad: QuadBuilder, private val texels: TexelGrid) {
    private val cells = FloatArray(TEXELS_ACROSS * TEXELS_DOWN * 3)
    private val sample = FloatArray(3)
    private var half = 0f

    fun emit(step: Float, half: Float, restZ: Float) {
        this.half = half
        for (j in 0 until TEXELS_DOWN) {
            val t = j + 0.5f
            for (i in 0 until TEXELS_ACROSS) {
                val s = i + 0.5f
                texels.sample(s, t, sample)
                val c = (j * TEXELS_ACROSS + i) * 3
                cells[c] = snapTo(sample[0], TEXELS_ACROSS * 0.5f - s, step)
                cells[c + 1] = snapTo(sample[1], t, step)
                cells[c + 2] = snapTo(sample[2], restZ, step)
            }
        }

        for (j in 0 until TEXELS_DOWN) {
            var i = 0
            while (i < TEXELS_ACROSS) {
                var end = i
                while (end + 1 < TEXELS_ACROSS && flush(cell(end, j), cell(end + 1, j), -1f, 0f)) end++
                run(j, i, end)
                i = end + 1
            }
        }
    }

    private fun cell(i: Int, j: Int) = (j * TEXELS_ACROSS + i) * 3

    private fun flush(a: Int, b: Int, dx: Float, dy: Float) =
        abs(cells[b] - cells[a] - dx) < FLUSH &&
            abs(cells[b + 1] - cells[a + 1] - dy) < FLUSH &&
            abs(cells[b + 2] - cells[a + 2]) < FLUSH

    private fun run(j: Int, i0: Int, i1: Int) {
        val first = cell(i0, j)
        val y = cells[first + 1]
        val z = cells[first + 2]
        val xl = cells[first] + 0.5f
        val xr = cells[cell(i1, j)] - 0.5f
        val yt = y - 0.5f
        val yb = y + 0.5f
        val zo = z + half
        val zi = z - half
        val ul = OUTER_U + i0
        val ur = OUTER_U + i1 + 1f
        val vt = 1f + j
        val vb = vt + 1f
        val texelV = vt + 0.5f

        quad.corner(0, xl, yt, zo, ul, vt)
        quad.corner(1, xr, yt, zo, ur, vt)
        quad.corner(2, xr, yb, zo, ur, vb)
        quad.corner(3, xl, yb, zo, ul, vb)
        quad.emit(0f, 0f, 1f)

        val il = INNER_U - i0
        val ir = INNER_U - (i1 + 1)
        quad.corner(0, xl, yt, zi, il, vt)
        quad.corner(1, xr, yt, zi, ir, vt)
        quad.corner(2, xr, yb, zi, ir, vb)
        quad.corner(3, xl, yb, zi, il, vb)
        quad.emit(0f, 0f, -1f)

        val leftU = ul + EDGE_INSET
        side(xl, yt, xl, yb, zo, zi, leftU, texelV, leftU, texelV, 1f, 0f)
        val rightU = ur - EDGE_INSET
        side(xr, yt, xr, yb, zo, zi, rightU, texelV, rightU, texelV, -1f, 0f)

        caps(j, i0, i1, top = true, yt, zo, zi, texelV)
        caps(j, i0, i1, top = false, yb, zo, zi, texelV)
    }

    @Suppress("LongParameterList") // the run's shared edge, passed instead of re-reading it per cell
    private fun caps(j: Int, i0: Int, i1: Int, top: Boolean, edgeY: Float, zo: Float, zi: Float, texelV: Float) {
        val nj = if (top) j - 1 else j + 1
        val dy = if (top) -1f else 1f
        var i = i0
        while (i <= i1) {
            if (nj in 0 until TEXELS_DOWN && flush(cell(i, j), cell(i, nj), 0f, dy)) {
                i++
                continue
            }

            var end = i
            while (end + 1 <= i1 && !(nj in 0 until TEXELS_DOWN && flush(cell(end + 1, j), cell(end + 1, nj), 0f, dy))) end++
            val xl = cells[cell(i, j)] + 0.5f
            val xr = cells[cell(end, j)] - 0.5f
            val ul = OUTER_U + i + EDGE_INSET
            val ur = OUTER_U + (end + 1) - EDGE_INSET
            side(xl, edgeY, xr, edgeY, zo, zi, ul, texelV, ur, texelV, 0f, if (top) -1f else 1f)
            i = end + 1
        }
    }

    @Suppress("LongParameterList") // plain coordinates on a per-frame path; a holder object would cost more
    private fun side(xa: Float, ya: Float, xb: Float, yb: Float, zo: Float, zi: Float, ua: Float, va: Float, ub: Float, vb: Float, nx: Float, ny: Float) {
        quad.corner(0, xa, ya, zo, ua, va)
        quad.corner(1, xb, yb, zo, ub, vb)
        quad.corner(2, xb, yb, zi, ub, vb)
        quad.corner(3, xa, ya, zi, ua, va)
        quad.emit(nx, ny, 0f)
    }

    private companion object {
        const val OUTER_U = 1f
        const val INNER_U = 22f
        const val FLUSH = 1e-3f

        // Keeps side faces sampling inside their texel instead of bleeding into the neighbour.
        const val EDGE_INSET = 0.5f
    }
}
