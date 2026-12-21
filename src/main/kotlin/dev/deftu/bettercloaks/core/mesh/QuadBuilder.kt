package dev.deftu.bettercloaks.core.mesh

// Corners take UVs in cape texture pixels (64 × 32 layout); winding is fixed up from the normals.
internal class QuadBuilder {
    private val c = FloatArray(CORNERS * STRIDE)

    var sink: CapeVertexSink? = null

    private var flat = false

    fun corner(i: Int, x: Float, y: Float, z: Float, u: Float, v: Float) {
        val o = i * STRIDE
        c[o] = x
        c[o + 1] = y
        c[o + 2] = z
        c[o + 3] = u
        c[o + 4] = v
    }

    fun normal(i: Int, nx: Float, ny: Float, nz: Float) {
        val o = i * STRIDE
        c[o + 5] = nx
        c[o + 6] = ny
        c[o + 7] = nz
    }

    fun emit(nx: Float, ny: Float, nz: Float) {
        for (i in 0 until CORNERS) normal(i, nx, ny, nz)
        flat = true
        write()
    }

    fun emit() {
        flat = false
        write()
    }

    private fun write() {
        val e1x = c[STRIDE] - c[0]
        val e1y = c[STRIDE + 1] - c[1]
        val e1z = c[STRIDE + 2] - c[2]
        val e2x = c[2 * STRIDE] - c[0]
        val e2y = c[2 * STRIDE + 1] - c[1]
        val e2z = c[2 * STRIDE + 2] - c[2]
        val cx = e1y * e2z - e1z * e2y
        val cy = e1z * e2x - e1x * e2z
        val cz = e1x * e2y - e1y * e2x
        var nx = 0f
        var ny = 0f
        var nz = 0f
        for (i in 0 until CORNERS) {
            nx += c[i * STRIDE + 5]
            ny += c[i * STRIDE + 6]
            nz += c[i * STRIDE + 7]
        }

        if (flat) sink?.normal(c[5], c[6], c[7])
        if (cx * nx + cy * ny + cz * nz >= 0f) {
            put(0)
            put(1)
            put(2)
            put(3)
        } else {
            put(0)
            put(3)
            put(2)
            put(1)
        }
    }

    private fun put(i: Int) {
        val o = i * STRIDE
        val sink = sink ?: return
        if (!flat) sink.normal(c[o + 5], c[o + 6], c[o + 7])
        sink.vertex(c[o], c[o + 1], c[o + 2], c[o + 3] / TEX_W, c[o + 4] / TEX_H)
    }

    private companion object {
        const val CORNERS = 4
        const val STRIDE = 8
        const val TEX_W = 64f
        const val TEX_H = 32f
    }
}
