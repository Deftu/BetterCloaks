package dev.deftu.bettercloaks.core.mesh

// normal() applies to the vertices after it; flat quads send it once so the sink transforms it once.
interface CapeVertexSink {
    fun normal(nx: Float, ny: Float, nz: Float)

    fun vertex(x: Float, y: Float, z: Float, u: Float, v: Float)
}
