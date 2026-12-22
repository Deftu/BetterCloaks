package dev.deftu.bettercloaks.editor.view

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor

/** One frame of the preview's triangles in screen space, for hit testing. Buffers only grow, so a steady frame allocates nothing. */
class DrawList {
    var positions = FloatArray(INITIAL_VERTICES * 2)
        private set
    var uvs = FloatArray(INITIAL_VERTICES * 2)
        private set
    private var depths = FloatArray(INITIAL_VERTICES)
    private var kinds = ByteArray(INITIAL_VERTICES)
    var vertexCount = 0
        private set

    private var triangles = IntArray(INITIAL_VERTICES * 3)
    var triangleCount = 0
        private set

    private var patchStart = IntArray(INITIAL_PATCHES)
    private var patchEnd = IntArray(INITIAL_PATCHES)
    private var patchVisible = BooleanArray(INITIAL_PATCHES)
    private var patchCount = 0
    private var open = 0

    /** The triangles turned to the viewer, three vertex indices each. */
    var indices = IntArray(INITIAL_VERTICES * 3)
        private set

    var drawnIndices = 0
        private set

    // Results of the last covers() call.
    var u = 0f
        private set
    var v = 0f
        private set
    var depth = 0f
        private set
    var kind = 0
        private set
    private var triangle = 0

    fun clear() {
        vertexCount = 0
        triangleCount = 0
        patchCount = 0
    }

    @Suppress("LongParameterList") // one vertex, all plain values
    fun vertex(x: Float, y: Float, depth: Float, u: Float, v: Float, kind: Byte): Int {
        if (vertexCount == depths.size) growVertices()
        val i = vertexCount++
        positions[i * 2] = x
        positions[i * 2 + 1] = y
        uvs[i * 2] = u
        uvs[i * 2 + 1] = v
        depths[i] = depth
        kinds[i] = kind
        return i
    }

    fun kindOf(vertex: Int): Int = kinds[vertex].toInt()

    fun triangle(a: Int, b: Int, c: Int) {
        if ((triangleCount + 1) * 3 > triangles.size) triangles = triangles.copyOf(triangles.size * 2)
        val t = triangleCount++ * 3
        triangles[t] = a
        triangles[t + 1] = b
        triangles[t + 2] = c
    }

    fun beginPatch() {
        open = triangleCount
    }

    fun endPatch(visible: Boolean) {
        if (triangleCount == open) return
        if (patchCount == patchStart.size) growPatches()
        val p = patchCount++
        patchStart[p] = open
        patchEnd[p] = triangleCount
        patchVisible[p] = visible
    }

    fun finish() {
        if (indices.size < triangleCount * 3) indices = IntArray(triangles.size)
        var k = 0
        for (p in 0 until patchCount) {
            if (!patchVisible[p]) continue
            triangles.copyInto(indices, k, patchStart[p] * 3, patchEnd[p] * 3)
            k += (patchEnd[p] - patchStart[p]) * 3
        }

        drawnIndices = k
    }

    /** Sets [u], [v], [depth] and [kind] at the point if drawn triangle [t] (an index into [indices]) covers it. */
    fun covers(t: Int, px: Float, py: Float): Boolean {
        val i0 = indices[t]
        val i1 = indices[t + 1]
        val i2 = indices[t + 2]
        val x0 = positions[i0 * 2]
        val y0 = positions[i0 * 2 + 1]
        val x1 = positions[i1 * 2]
        val y1 = positions[i1 * 2 + 1]
        val x2 = positions[i2 * 2]
        val y2 = positions[i2 * 2 + 1]
        if (px < minOf(x0, x1, x2) || px > maxOf(x0, x1, x2) || py < minOf(y0, y1, y2) || py > maxOf(y0, y1, y2)) return false
        val d = (y1 - y2) * (x0 - x2) + (x2 - x1) * (y0 - y2)
        if (abs(d) < MIN_AREA) return false
        val b0 = ((y1 - y2) * (px - x2) + (x2 - x1) * (py - y2)) / d
        val b1 = ((y2 - y0) * (px - x2) + (x0 - x2) * (py - y2)) / d
        val b2 = 1f - b0 - b1
        if (b0 < -EDGE || b1 < -EDGE || b2 < -EDGE) return false
        u = b0 * uvs[i0 * 2] + b1 * uvs[i1 * 2] + b2 * uvs[i2 * 2]
        v = b0 * uvs[i0 * 2 + 1] + b1 * uvs[i1 * 2 + 1] + b2 * uvs[i2 * 2 + 1]
        depth = b0 * depths[i0] + b1 * depths[i1] + b2 * depths[i2]
        kind = kinds[i0].toInt()
        triangle = t
        return true
    }

    /** The drawn triangle nearest the viewer at the point, as a depth buffer would find it, or -1. */
    fun pickNearest(px: Float, py: Float): Int {
        var best = -1
        var bestDepth = Float.MAX_VALUE
        var t = 0
        while (t < drawnIndices) {
            if (covers(t, px, py) && depth < bestDepth) {
                best = t
                bestDepth = depth
            }

            t += 3
        }

        if (best >= 0) covers(best, px, py)
        return best
    }

    /**
     * The texel along [axis] (0 for u, 1 for v) of the last [covers] hit, kept inside the texels
     * its triangle shows so a point on an edge never lands on the neighbour.
     */
    fun texel(axis: Int): Int {
        var lo = Float.MAX_VALUE
        var hi = -Float.MAX_VALUE
        for (k in 0 until 3) {
            val c = uvs[indices[triangle + k] * 2 + axis]
            if (c < lo) lo = c
            if (c > hi) hi = c
        }

        val value = if (axis == 0) u else v
        val min = floor(lo + TEXEL_SLACK).toInt()
        val max = maxOf(min, ceil(hi - TEXEL_SLACK).toInt() - 1)
        return floor(value).toInt().coerceIn(min, max)
    }

    private fun growVertices() {
        val size = depths.size * 2
        positions = positions.copyOf(size * 2)
        uvs = uvs.copyOf(size * 2)
        depths = depths.copyOf(size)
        kinds = kinds.copyOf(size)
    }

    private fun growPatches() {
        val size = patchStart.size * 2
        patchStart = patchStart.copyOf(size)
        patchEnd = patchEnd.copyOf(size)
        patchVisible = patchVisible.copyOf(size)
    }

    private companion object {
        const val INITIAL_VERTICES = 8192
        const val INITIAL_PATCHES = 1024
        const val MIN_AREA = 1e-6f
        const val EDGE = 1e-4f
        const val TEXEL_SLACK = 1e-3f
    }
}
