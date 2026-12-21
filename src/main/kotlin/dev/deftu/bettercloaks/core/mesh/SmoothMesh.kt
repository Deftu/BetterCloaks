package dev.deftu.bettercloaks.core.mesh

import kotlin.math.sqrt

internal class SmoothMesh(private val quad: QuadBuilder) {
    private var normals = FloatArray(0)
    private var points = normals
    private var cols = 0
    private var rows = 0
    private var half = 0f

    fun emit(points: FloatArray, cols: Int, rows: Int, half: Float) {
        if (normals.size < cols * rows * 3) normals = FloatArray(cols * rows * 3)
        this.points = points
        this.cols = cols
        this.rows = rows
        this.half = half
        computeNormals()

        for (j in 0 until rows - 1) {
            for (i in 0 until cols - 1) {
                val a = j * cols + i
                surface(a, a + 1, a + cols + 1, a + cols, outer = true)
                surface(a, a + 1, a + cols + 1, a + cols, outer = false)
            }
        }

        for (j in 0 until rows - 1) {
            val l = j * cols
            edge(l, l + cols, l + 1, EDGE_LEFT)
            val r = l + cols - 1
            edge(r, r + cols, r - 1, EDGE_RIGHT)
        }

        for (i in 0 until cols - 1) {
            edge(i, i + 1, i + cols, EDGE_TOP)
            val b = (rows - 1) * cols + i
            edge(b, b + 1, b - cols, EDGE_BOTTOM)
        }
    }

    private fun surface(k0: Int, k1: Int, k2: Int, k3: Int, outer: Boolean) {
        surfaceCorner(0, k0, outer)
        surfaceCorner(1, k1, outer)
        surfaceCorner(2, k2, outer)
        surfaceCorner(3, k3, outer)
        quad.emit()
    }

    private fun surfaceCorner(slot: Int, k: Int, outer: Boolean) {
        val p = k * 3
        val side = if (outer) 1f else -1f
        val nx = normals[p] * side
        val ny = normals[p + 1] * side
        val nz = normals[p + 2] * side
        val s = (k % cols).toFloat() / (cols - 1) * CapeMesher.TEXELS_ACROSS
        val t = (k / cols).toFloat() / (rows - 1) * CapeMesher.TEXELS_DOWN
        quad.corner(
            slot,
            points[p] + nx * half,
            points[p + 1] + ny * half,
            points[p + 2] + nz * half,
            if (outer) OUTER_U + s else INNER_U - s,
            1f + t,
        )
        quad.normal(slot, nx, ny, nz)
    }

    private fun edge(k0: Int, k1: Int, inward: Int, kind: Int) {
        edgeCorner(0, k0, true, kind)
        edgeCorner(1, k1, true, kind)
        edgeCorner(2, k1, false, kind)
        edgeCorner(3, k0, false, kind)
        val a = k0 * 3
        val b = inward * 3
        var x = points[a] - points[b]
        var y = points[a + 1] - points[b + 1]
        var z = points[a + 2] - points[b + 2]
        val len = sqrt(x * x + y * y + z * z)
        if (len > MIN_LENGTH) {
            x /= len
            y /= len
            z /= len
        }

        quad.emit(x, y, z)
    }

    private fun edgeCorner(slot: Int, k: Int, outer: Boolean, kind: Int) {
        val p = k * 3
        val s = (k % cols).toFloat() / (cols - 1) * CapeMesher.TEXELS_ACROSS
        val t = (k / cols).toFloat() / (rows - 1) * CapeMesher.TEXELS_DOWN
        val u: Float
        val v: Float
        when (kind) {
            EDGE_LEFT -> {
                u = if (outer) 1f else 0f
                v = 1f + t
            }
            EDGE_RIGHT -> {
                u = if (outer) OUTER_U + CapeMesher.TEXELS_ACROSS else OUTER_U + CapeMesher.TEXELS_ACROSS + 1f
                v = 1f + t
            }
            EDGE_TOP -> {
                u = OUTER_U + s
                v = if (outer) 1f else 0f
            }
            else -> {
                u = BOTTOM_U + s
                v = if (outer) 1f else 0f
            }
        }

        val offset = if (outer) half else -half
        quad.corner(
            slot,
            points[p] + normals[p] * offset,
            points[p + 1] + normals[p + 1] * offset,
            points[p + 2] + normals[p + 2] * offset,
            u,
            v,
        )
    }

    private fun computeNormals() {
        for (j in 0 until rows) {
            val up = maxOf(j - 1, 0) * cols
            val down = minOf(j + 1, rows - 1) * cols
            for (i in 0 until cols) {
                val l = (j * cols + maxOf(i - 1, 0)) * 3
                val r = (j * cols + minOf(i + 1, cols - 1)) * 3
                val u = (up + i) * 3
                val d = (down + i) * 3
                val ux = points[r] - points[l]
                val uy = points[r + 1] - points[l + 1]
                val uz = points[r + 2] - points[l + 2]
                val vx = points[d] - points[u]
                val vy = points[d + 1] - points[u + 1]
                val vz = points[d + 2] - points[u + 2]
                var nx = vy * uz - vz * uy
                var ny = vz * ux - vx * uz
                var nz = vx * uy - vy * ux
                val len = sqrt(nx * nx + ny * ny + nz * nz)
                if (len > MIN_LENGTH) {
                    nx /= len
                    ny /= len
                    nz /= len
                } else {
                    nx = 0f
                    ny = 0f
                    nz = 1f
                }

                val p = (j * cols + i) * 3
                normals[p] = nx
                normals[p + 1] = ny
                normals[p + 2] = nz
            }
        }
    }

    private companion object {
        const val OUTER_U = 1f
        const val INNER_U = 22f
        const val BOTTOM_U = 11f
        const val MIN_LENGTH = 1e-6f
        const val EDGE_LEFT = 0
        const val EDGE_RIGHT = 1
        const val EDGE_TOP = 2
        const val EDGE_BOTTOM = 3
    }
}
