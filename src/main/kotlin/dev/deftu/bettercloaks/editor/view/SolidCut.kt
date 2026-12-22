package dev.deftu.bettercloaks.editor.view

import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Boxes that hide whatever lies inside them, for cutting static geometry once, so nothing hidden
 * inside another box gets a hover outline.
 *
 * Polygons are flat arrays of (x, y, z, u, v) corners. Cut points are computed the same way from
 * either end of an edge, so two cells that share an edge get bit-identical points on it.
 * Allocates freely: use it while building geometry, never per frame.
 */
class SolidCut {
    private val solids = ArrayList<FloatArray>()

    val isEmpty get() = solids.isEmpty()

    /** Adds [cube] placed by [pose] as an obstacle. */
    fun add(cube: ModelCube, pose: PartPose) {
        val min = floatArrayOf(cube.x - cube.inflate, cube.y - cube.inflate, cube.z - cube.inflate)
        val max = floatArrayOf(
            cube.x + cube.width + cube.inflate,
            cube.y + cube.height + cube.inflate,
            cube.z + cube.depth + cube.inflate,
        )
        val planes = FloatArray(PLANES * 4)
        val n = FloatArray(3)
        val p = FloatArray(3)
        val local = FloatArray(3)
        for (axis in 0 until 3) {
            for (side in 0 until 2) {
                local.fill(0f)
                local[axis] = if (side == 0) -1f else 1f
                pose.direction(local[0], local[1], local[2], n, 0)
                val corner = if (side == 0) min else max
                pose.point(corner[0], corner[1], corner[2], p, 0)
                val o = (axis * 2 + side) * 4
                planes[o] = n[0]
                planes[o + 1] = n[1]
                planes[o + 2] = n[2]
                planes[o + 3] = n[0] * p[0] + n[1] * p[1] + n[2] * p[2]
            }
        }

        solids += planes
    }

    /** [OUTSIDE] when the polygon is clear of every box, [INSIDE] when one box holds all of it, else [PARTIAL]. */
    fun classify(poly: FloatArray): Int {
        var partial = false
        for (planes in solids) {
            when (classify(poly, planes)) {
                INSIDE -> return INSIDE
                PARTIAL -> partial = true
            }
        }

        return if (partial) PARTIAL else OUTSIDE
    }

    private fun classify(poly: FloatArray, planes: FloatArray): Int {
        val count = poly.size / STRIDE
        var inside = true
        for (i in 0 until PLANES) {
            var allOut = true
            for (k in 0 until count) {
                val f = side(poly, k * STRIDE, planes, i)
                if (f < -EPSILON) allOut = false
                if (f > EPSILON) inside = false
            }

            if (allOut) return OUTSIDE
        }

        return if (inside) INSIDE else PARTIAL
    }

    /** The parts of [poly] outside every box, as convex polygons. */
    fun cut(poly: FloatArray, pieces: MutableList<FloatArray>) {
        var current = listOf(poly)
        for (planes in solids) {
            val next = ArrayList<FloatArray>()
            for (piece in current) subtract(piece, planes, next)
            current = next
        }

        pieces += current
    }

    // The polygon outside a convex box is, plane by plane, the part past that plane but inside the ones before it.
    private fun subtract(poly: FloatArray, planes: FloatArray, pieces: MutableList<FloatArray>) {
        if (classify(poly, planes) == OUTSIDE) {
            pieces += poly
            return
        }

        var rest = poly
        for (i in 0 until PLANES) {
            clip(rest, planes, i, 1f)?.let(pieces::add)
            rest = clip(rest, planes, i, -1f) ?: return
        }
    }

    // Sutherland-Hodgman: keeps the side of plane i where sign * (n·p - d) >= 0.
    private fun clip(poly: FloatArray, planes: FloatArray, i: Int, sign: Float): FloatArray? {
        val count = poly.size / STRIDE
        val out = ArrayList<Float>()
        for (k in 0 until count) {
            val a = k * STRIDE
            val b = (k + 1) % count * STRIDE
            val fa = sign * side(poly, a, planes, i)
            val fb = sign * side(poly, b, planes, i)
            if (fa >= 0f) for (s in 0 until STRIDE) out += poly[a + s]
            if ((fa >= 0f) != (fb >= 0f)) {
                val wa = abs(fb)
                val wb = abs(fa)
                val sum = wa + wb
                for (s in 0 until STRIDE) out += (poly[a + s] * wa + poly[b + s] * wb) / sum
            }
        }

        val result = out.toFloatArray()
        return if (result.size / STRIDE >= 3 && area(result) > MIN_AREA) result else null
    }

    private fun side(poly: FloatArray, a: Int, planes: FloatArray, i: Int): Float {
        val o = i * 4
        return planes[o] * poly[a] + planes[o + 1] * poly[a + 1] + planes[o + 2] * poly[a + 2] - planes[o + 3]
    }

    private fun area(poly: FloatArray): Float {
        var x = 0f
        var y = 0f
        var z = 0f
        val count = poly.size / STRIDE
        for (k in 1 until count - 1) {
            val a = k * STRIDE
            val b = (k + 1) * STRIDE
            val ux = poly[a] - poly[0]
            val uy = poly[a + 1] - poly[1]
            val uz = poly[a + 2] - poly[2]
            val vx = poly[b] - poly[0]
            val vy = poly[b + 1] - poly[1]
            val vz = poly[b + 2] - poly[2]
            x += uy * vz - uz * vy
            y += uz * vx - ux * vz
            z += ux * vy - uy * vx
        }

        return sqrt(x * x + y * y + z * z) * 0.5f
    }

    companion object {
        const val OUTSIDE = 0
        const val INSIDE = 1
        const val PARTIAL = 2
        const val STRIDE = 5
        private const val PLANES = 6
        private const val EPSILON = 1e-5f
        private const val MIN_AREA = 1e-7f
    }
}
