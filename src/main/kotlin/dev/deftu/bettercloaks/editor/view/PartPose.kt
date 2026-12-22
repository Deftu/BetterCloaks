package dev.deftu.bettercloaks.editor.view

import kotlin.math.cos
import kotlin.math.sin

/** A model part's pivot and rotation, applied like vanilla's `ModelPart.translateAndRotate` (Z, then Y, then X). */
class PartPose(var x: Float = 0f, var y: Float = 0f, var z: Float = 0f) {
    private val m = floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)
    var xRot = 0f
        private set
    var yRot = 0f
        private set
    var zRot = 0f
        private set

    /** Places and turns the part as a vanilla `ModelPart` with these fields; false when nothing changed. */
    @Suppress("LongParameterList") // ModelPart's six pose fields
    fun set(x: Float, y: Float, z: Float, xRot: Float, yRot: Float, zRot: Float): Boolean {
        if (x == this.x && y == this.y && z == this.z && xRot == this.xRot && yRot == this.yRot && zRot == this.zRot) return false
        this.x = x
        this.y = y
        this.z = z
        rotate(xRot, yRot, zRot)
        return true
    }

    fun rotate(xRot: Float, yRot: Float, zRot: Float) {
        this.xRot = xRot
        this.yRot = yRot
        this.zRot = zRot
        val cx = cos(xRot)
        val sx = sin(xRot)
        val cy = cos(yRot)
        val sy = sin(yRot)
        val cz = cos(zRot)
        val sz = sin(zRot)
        m[0] = cz * cy
        m[1] = cz * sy * sx - sz * cx
        m[2] = cz * sy * cx + sz * sx
        m[3] = sz * cy
        m[4] = sz * sy * sx + cz * cx
        m[5] = sz * sy * cx - cz * sx
        m[6] = -sy
        m[7] = cy * sx
        m[8] = cy * cx
    }

    fun point(px: Float, py: Float, pz: Float, out: FloatArray, o: Int) {
        out[o] = x + m[0] * px + m[1] * py + m[2] * pz
        out[o + 1] = y + m[3] * px + m[4] * py + m[5] * pz
        out[o + 2] = z + m[6] * px + m[7] * py + m[8] * pz
    }

    fun direction(px: Float, py: Float, pz: Float, out: FloatArray, o: Int) {
        out[o] = m[0] * px + m[1] * py + m[2] * pz
        out[o + 1] = m[3] * px + m[4] * py + m[5] * pz
        out[o + 2] = m[6] * px + m[7] * py + m[8] * pz
    }
}
