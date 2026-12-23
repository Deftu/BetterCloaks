package dev.deftu.bettercloaks.core.elytra.mesh

import kotlin.math.cos
import kotlin.math.sin

// The bent line a strip follows down the wing, and the way its outside faces at every node.
internal class StripPath {
    val x = FloatArray(MAX_NODES)
    val y = FloatArray(MAX_NODES)
    val z = FloatArray(MAX_NODES)
    val normalX = FloatArray(MAX_NODES)
    val normalY = FloatArray(MAX_NODES)
    val normalZ = FloatArray(MAX_NODES)
    val v = FloatArray(MAX_NODES)
    var last = -1
        private set

    // Unit vectors of the strip's plane: across it to the wing's outer edge, along it to the tip, and out of the back.
    var acrossX = 0f
        private set
    var acrossY = 0f
        private set
    var acrossZ = 0f
        private set
    private var alongX = 0f
    private var alongY = 0f
    private var alongZ = 0f
    var outY = 0f
        private set
    var outZ = 0f
        private set

    private var lastLean = 0f

    /** Begins an empty path. [lean] tilts its plane out of the back and [fan] turns it to the wing's outer edge, in radians. */
    fun start(outward: Float, lean: Float = 0f, fan: Float = 0f) {
        val leanCos = cos(lean)
        val leanSin = sin(lean)
        val fanCos = cos(fan)
        val fanSin = sin(fan)
        acrossX = outward * fanCos
        acrossY = -fanSin * leanCos
        acrossZ = -fanSin * leanSin
        alongX = outward * fanSin
        alongY = fanCos * leanCos
        alongZ = fanCos * leanSin
        outY = -leanSin
        outZ = leanCos
        last = -1
    }

    /** Adds a node where the strip leans [lean] radians out of its own plane. */
    fun add(x: Float, y: Float, z: Float, lean: Float, v: Float) {
        val i = ++last
        val c = cos(lean)
        val s = sin(lean)
        this.x[i] = x
        this.y[i] = y
        this.z[i] = z
        this.v[i] = v
        normalX[i] = -alongX * s
        normalY[i] = outY * c - alongY * s
        normalZ[i] = outZ * c - alongZ * s
        lastLean = lean
    }

    /** Adds the node [length] before the given place. */
    fun addBefore(x: Float, y: Float, z: Float, length: Float, lean: Float, v: Float) = addFrom(x, y, z, -length, lean * 0.5f, lean, v)

    /** Adds the node [length] after the last one. */
    fun extend(length: Float, lean: Float, v: Float) = addFrom(x[last], y[last], z[last], length, (lastLean + lean) * 0.5f, lean, v)

    private fun addFrom(x: Float, y: Float, z: Float, length: Float, direction: Float, lean: Float, v: Float) {
        val along = cos(direction) * length
        val out = sin(direction) * length
        add(x + alongX * along, y + alongY * along + outY * out, z + alongZ * along + outZ * out, lean, v)
    }

    private companion object {
        const val MAX_NODES = 8
    }
}
