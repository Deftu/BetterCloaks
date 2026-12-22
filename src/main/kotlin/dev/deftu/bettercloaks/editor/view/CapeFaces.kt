package dev.deftu.bettercloaks.editor.view

import dev.deftu.bettercloaks.core.mesh.CapeVertexSink

/** Collects the cape mesher's quads as [TexelFace]s on a frame of [width] × [height] texels. */
class CapeFaces(private val faces: FacePool) : CapeVertexSink {
    var width = 1f
    var height = 1f

    private var nx = 0f
    private var ny = 0f
    private var nz = 1f
    private var corner = 0
    private var face: TexelFace? = null
    private val xyz = FloatArray(QUAD * 3)
    private val normal = FloatArray(3)

    override fun normal(nx: Float, ny: Float, nz: Float) {
        this.nx = nx
        this.ny = ny
        this.nz = nz
    }

    override fun vertex(x: Float, y: Float, z: Float, u: Float, v: Float) {
        val target = if (corner == 0) start() else checkNotNull(face)
        target.corner(corner, x, y, z, u * width, v * height)
        xyz[corner * 3] = x
        xyz[corner * 3 + 1] = y
        xyz[corner * 3 + 2] = z
        normal[0] += nx
        normal[1] += ny
        normal[2] += nz
        if (++corner < QUAD) return

        target.flip = !outward()
        target.build()
        corner = 0
    }

    private fun start(): TexelFace {
        normal.fill(0f)
        return faces.next().also {
            it.kind = PreviewPart.CAPE
            it.skinTexture = false
            it.block = 0
            face = it
        }
    }

    // Whether corners 0 → 1 and 0 → 3 turn round the quad's mean normal the right way.
    private fun outward(): Boolean {
        val ax = xyz[3] - xyz[0]
        val ay = xyz[4] - xyz[1]
        val az = xyz[5] - xyz[2]
        val bx = xyz[9] - xyz[0]
        val by = xyz[10] - xyz[1]
        val bz = xyz[11] - xyz[2]
        return (ay * bz - az * by) * normal[0] + (az * bx - ax * bz) * normal[1] + (ax * by - ay * bx) * normal[2] >= 0f
    }

    private companion object {
        const val QUAD = 4
    }
}
