package dev.deftu.bettercloaks.core.mesh

import dev.deftu.bettercloaks.core.mesh.CapeMesher.Companion.TEXELS_ACROSS
import dev.deftu.bettercloaks.core.mesh.CapeMesher.Companion.TEXELS_DOWN
import kotlin.math.sqrt

internal class BlockyMesh(private val quad: QuadBuilder, private val texels: TexelGrid) {
    // Centre-line corners of the current row: left top, right top, left bottom, right bottom.
    private val box = FloatArray(BOX_CORNERS * 3)
    private val n = FloatArray(3)
    private val a = FloatArray(3)
    private val d = FloatArray(3)

    // A step above 0 snaps each row's corners to a grid that size, measured from the flat cape.
    fun emit(half: Float, step: Float, restZ: Float) {
        val pts = texels.points
        for (j in 0 until TEXELS_DOWN) {
            copy(pts, texels.index(0, j), 0)
            copy(pts, texels.index(TEXELS_ACROSS, j), 1)
            copy(pts, texels.index(0, j + 1), 2)
            copy(pts, texels.index(TEXELS_ACROSS, j + 1), 3)
            if (step > 0f) {
                snap(0, HALF_WIDTH, j.toFloat(), restZ, step)
                snap(1, -HALF_WIDTH, j.toFloat(), restZ, step)
                snap(2, HALF_WIDTH, j + 1f, restZ, step)
                snap(3, -HALF_WIDTH, j + 1f, restZ, step)
            }
            for (k in 0 until 3) {
                a[k] = (box[3 + k] - box[k]) + (box[9 + k] - box[6 + k])
                d[k] = (box[6 + k] - box[k]) + (box[9 + k] - box[3 + k])
            }

            normalize(a, -1f, 0f, 0f)
            normalize(d, 0f, 1f, 0f)
            n[0] = d[1] * a[2] - d[2] * a[1]
            n[1] = d[2] * a[0] - d[0] * a[2]
            n[2] = d[0] * a[1] - d[1] * a[0]
            normalize(n, 0f, 0f, 1f)
            emitBox(j, half)
        }
    }

    private fun emitBox(row: Int, half: Float) {
        val v0 = 1f + row
        val v1 = v0 + 1f
        val vMid = v0 + 0.5f

        face(0, 1, 3, 2, half, half, half, half)
        uv(OUTER_U, v0, OUTER_U + TEXELS_ACROSS, v0, OUTER_U + TEXELS_ACROSS, v1, OUTER_U, v1)
        quad.emit(n[0], n[1], n[2])

        face(0, 1, 3, 2, -half, -half, -half, -half)
        uv(INNER_U, v0, INNER_U - TEXELS_ACROSS, v0, INNER_U - TEXELS_ACROSS, v1, INNER_U, v1)
        quad.emit(-n[0], -n[1], -n[2])

        face(0, 0, 2, 2, half, -half, -half, half)
        uv(1f, v0, 0f, v0, 0f, v1, 1f, v1)
        quad.emit(-a[0], -a[1], -a[2])

        face(1, 1, 3, 3, half, -half, -half, half)
        uv(RIGHT_EDGE_U, v0, RIGHT_EDGE_U + 1f, v0, RIGHT_EDGE_U + 1f, v1, RIGHT_EDGE_U, v1)
        quad.emit(a[0], a[1], a[2])

        face(0, 1, 1, 0, half, half, -half, -half)
        if (row == 0) {
            uv(OUTER_U, 1f, OUTER_U + TEXELS_ACROSS, 1f, OUTER_U + TEXELS_ACROSS, 0f, OUTER_U, 0f)
        } else {
            seam(vMid, opensInside = lean(row - 1) < 0f)
        }
        quad.emit(-d[0], -d[1], -d[2])

        face(2, 3, 3, 2, half, half, -half, -half)
        if (row == TEXELS_DOWN - 1) {
            uv(BOTTOM_U, 1f, BOTTOM_U + TEXELS_ACROSS, 1f, BOTTOM_U + TEXELS_ACROSS, 0f, BOTTOM_U, 0f)
        } else {
            seam(vMid, opensInside = lean(row + 1) > 0f)
        }
        quad.emit(d[0], d[1], d[2])
    }

    // How far [row] points out of the current row's outside face.
    private fun lean(row: Int): Float {
        val from = texels.index(0, row) * 3
        val to = texels.index(0, row + 1) * 3
        val pts = texels.points
        return (pts[to] - pts[from]) * n[0] + (pts[to + 1] - pts[from + 1]) * n[1] + (pts[to + 2] - pts[from + 2]) * n[2]
    }

    // The ends of two rows only show through the gap between them, so they match the side it opens on.
    private fun seam(v: Float, opensInside: Boolean) {
        val left = if (opensInside) INNER_U else OUTER_U
        val right = if (opensInside) INNER_U - TEXELS_ACROSS else OUTER_U + TEXELS_ACROSS
        uv(left, v, right, v, right, v, left, v)
    }

    private val faceCorners = IntArray(4)
    private val faceOffsets = FloatArray(4)

    @Suppress("LongParameterList") // four corners, each with its own offset
    private fun face(c0: Int, c1: Int, c2: Int, c3: Int, o0: Float, o1: Float, o2: Float, o3: Float) {
        faceCorners[0] = c0
        faceCorners[1] = c1
        faceCorners[2] = c2
        faceCorners[3] = c3
        faceOffsets[0] = o0
        faceOffsets[1] = o1
        faceOffsets[2] = o2
        faceOffsets[3] = o3
    }

    @Suppress("LongParameterList") // four (u, v) pairs
    private fun uv(u0: Float, v0: Float, u1: Float, v1: Float, u2: Float, v2: Float, u3: Float, v3: Float) {
        corner(0, u0, v0)
        corner(1, u1, v1)
        corner(2, u2, v2)
        corner(3, u3, v3)
    }

    private fun corner(slot: Int, u: Float, v: Float) {
        val b = faceCorners[slot] * 3
        val o = faceOffsets[slot]
        quad.corner(slot, box[b] + n[0] * o, box[b + 1] + n[1] * o, box[b + 2] + n[2] * o, u, v)
    }

    private fun copy(src: FloatArray, point: Int, slot: Int) {
        set(slot, src[point * 3], src[point * 3 + 1], src[point * 3 + 2])
    }

    private fun snap(slot: Int, x: Float, y: Float, z: Float, step: Float) {
        box[slot * 3] = snapTo(box[slot * 3], x, step)
        box[slot * 3 + 1] = snapTo(box[slot * 3 + 1], y, step)
        box[slot * 3 + 2] = snapTo(box[slot * 3 + 2], z, step)
    }

    private fun set(slot: Int, x: Float, y: Float, z: Float) {
        box[slot * 3] = x
        box[slot * 3 + 1] = y
        box[slot * 3 + 2] = z
    }

    private fun normalize(v: FloatArray, fx: Float, fy: Float, fz: Float) {
        val len = sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2])
        if (len < MIN_LENGTH) {
            v[0] = fx
            v[1] = fy
            v[2] = fz
            return
        }

        v[0] /= len
        v[1] /= len
        v[2] /= len
    }

    private companion object {
        const val BOX_CORNERS = 4
        const val HALF_WIDTH = TEXELS_ACROSS * 0.5f
        const val OUTER_U = 1f
        const val INNER_U = 22f
        const val RIGHT_EDGE_U = 11f
        const val BOTTOM_U = 11f
        const val MIN_LENGTH = 1e-6f
    }
}
