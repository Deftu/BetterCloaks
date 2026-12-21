package dev.deftu.bettercloaks.core.physics

import kotlin.math.cos
import kotlin.math.sin

object BodySpace {
    /** World vector into body space for Minecraft's `bodyRot` in degrees and a forward [pitch] in radians. */
    fun worldToBody(bodyYawDeg: Float, pitch: Float, wx: Float, wy: Float, wz: Float, out: FloatArray) {
        val a = (180f - bodyYawDeg) * DEG_TO_RAD
        val c = cos(a)
        val s = sin(a)
        val x = -(wx * c - wz * s)
        val y = -wy
        val z = wx * s + wz * c
        if (pitch == 0f) {
            out[0] = x
            out[1] = y
            out[2] = z
            return
        }

        val pc = cos(-pitch)
        val ps = sin(-pitch)
        out[0] = x
        out[1] = y * pc - z * ps
        out[2] = y * ps + z * pc
    }
}
