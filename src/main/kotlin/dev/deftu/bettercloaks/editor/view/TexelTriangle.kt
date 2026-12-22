package dev.deftu.bettercloaks.editor.view

/** One mesh triangle in texel space, for mapping texel points back onto the triangle. */
class TexelTriangle {
    private val x = FloatArray(3)
    private val y = FloatArray(3)

    /** Twice the signed area; near zero for a triangle that shows a single line of texels. */
    var area = 0f
        private set

    @Suppress("LongParameterList") // three vertices of one triangle
    fun set(uv: FloatArray, i0: Int, i1: Int, i2: Int, width: Float, height: Float) {
        x[0] = uv[i0 * 2] * width
        y[0] = uv[i0 * 2 + 1] * height
        x[1] = uv[i1 * 2] * width
        y[1] = uv[i1 * 2 + 1] * height
        x[2] = uv[i2 * 2] * width
        y[2] = uv[i2 * 2 + 1] * height
        area = (x[1] - x[0]) * (y[2] - y[0]) - (y[1] - y[0]) * (x[2] - x[0])
    }

    /** Barycentric weight of vertex [e] at (px, py): 1 on it, 0 on the opposite edge, negative past it. */
    fun weight(e: Int, px: Float, py: Float): Float {
        val a = (e + 1) % 3
        val b = (e + 2) % 3
        return ((x[b] - x[a]) * (py - y[a]) - (y[b] - y[a]) * (px - x[a])) / area
    }

    fun overlaps(left: Float, top: Float, right: Float, bottom: Float): Boolean =
        minOf(x[0], x[1], x[2]) < right && maxOf(x[0], x[1], x[2]) > left &&
            minOf(y[0], y[1], y[2]) < bottom && maxOf(y[0], y[1], y[2]) > top
}
