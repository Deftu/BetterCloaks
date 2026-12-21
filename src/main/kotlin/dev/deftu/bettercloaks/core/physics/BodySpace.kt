package dev.deftu.bettercloaks.core.physics

import kotlin.math.cos
import kotlin.math.sin

object BodySpace {
    /**
     * World vector into body space for Minecraft's `bodyRot` in degrees and a forward [pitch] in radians.
     * [upsideDown] is vanilla's 180° turn about Z between the yaw and the pitch, which cancels the model's
     * own x and y flip.
     */
    @Suppress("LongParameterList") // one vector plus the pose, all plain values on a hot path
    fun worldToBody(bodyYawDeg: Float, pitch: Float, upsideDown: Boolean, wx: Float, wy: Float, wz: Float, out: FloatArray) {
        val a = (180f - bodyYawDeg) * DEG_TO_RAD
        val c = cos(a)
        val s = sin(a)
        val across = wx * c - wz * s
        val x = if (upsideDown) across else -across
        val y = if (upsideDown) wy else -wy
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
