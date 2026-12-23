package dev.deftu.bettercloaks.editor.view

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The preview camera: an orthographic view of body space (model pixels, y down, z out of the
 * back) turned by yaw and pitch. Depth grows away from the camera.
 */
class ViewProjection {
    private var cy = 1f
    private var sy = 0f
    private var cp = 1f
    private var sp = 0f
    private var ox = 0f
    private var oy = 0f
    private var targetY = 0f
    private var targetZ = 0f

    /** Screen pixels per model pixel. */
    var scale = 1f
        private set

    // Seen from behind the wearer: screen right is body -x, so yaw starts half a turn round.
    @Suppress("LongParameterList") // one camera, all plain values
    fun set(yaw: Float, pitch: Float, pixelsPerUnit: Float, width: Float, height: Float, targetY: Float, targetZ: Float, panX: Float = 0f, panY: Float = 0f) {
        val turn = yaw + PI.toFloat()
        cy = cos(turn)
        sy = sin(turn)
        cp = cos(pitch)
        sp = sin(pitch)
        scale = pixelsPerUnit
        ox = width * 0.5f + panX * pixelsPerUnit
        oy = height * 0.5f + panY * pixelsPerUnit
        this.targetY = targetY
        this.targetZ = targetZ
    }

    fun x(x: Float, z: Float): Float = ox + (x * cy + (z - targetZ) * sy) * scale

    fun y(x: Float, y: Float, z: Float): Float {
        val rz = (z - targetZ) * cy - x * sy
        return oy + ((y - targetY) * cp - rz * sp) * scale
    }

    fun depth(x: Float, y: Float, z: Float): Float {
        val rz = (z - targetZ) * cy - x * sy
        return (y - targetY) * sp + rz * cp
    }

    /**
     * Writes, column-major, the matrix that takes vanilla's living-entity space (blocks, as
     * `EntityRenderDispatcher.submit` hands it to a player renderer turned to body yaw 180) to
     * this view: x and y in screen pixels, z = -[depth] × [scale], so nearer is larger as an
     * orthographic GUI projection expects. The renderer's own flip, player scale and lift come
     * after it and cancel out, so model pixels land exactly where [x] and [y] put them.
     */
    fun entityToScreen(out: FloatArray) {
        val dy = ENTITY_LIFT - targetY
        val dz = -targetZ
        for (row in 0 until 3) {
            val r0 = rotation(row, 0)
            val r1 = rotation(row, 1)
            val r2 = rotation(row, 2)
            out[row] = -scale * r0 * ENTITY_SCALE
            out[4 + row] = -scale * r1 * ENTITY_SCALE
            out[8 + row] = scale * r2 * ENTITY_SCALE
            out[12 + row] = scale * (r1 * dy + r2 * dz)
        }

        out[12] += ox
        out[13] += oy
        out[3] = 0f
        out[7] = 0f
        out[11] = 0f
        out[15] = 1f
    }

    /**
     * Writes, column-major, the matrix that takes model space in blocks (model pixels / 16) to
     * this view, z towards the viewer as for [entityToScreen]. Its normal matrix is [modelNormals].
     */
    fun modelToScreen(out: FloatArray) {
        for (row in 0 until 3) {
            val r1 = rotation(row, 1)
            val r2 = rotation(row, 2)
            out[row] = scale * rotation(row, 0) * PX_PER_BLOCK
            out[4 + row] = scale * r1 * PX_PER_BLOCK
            out[8 + row] = scale * r2 * PX_PER_BLOCK
            out[12 + row] = -scale * (r1 * targetY + r2 * targetZ)
        }

        out[12] += ox
        out[13] += oy
        out[3] = 0f
        out[7] = 0f
        out[11] = 0f
        out[15] = 1f
    }

    /** Writes, column-major, the normal matrix that goes with [modelToScreen]. */
    fun modelNormals(out: FloatArray) {
        for (row in 0 until 3) {
            out[row] = rotation(row, 0)
            out[3 + row] = rotation(row, 1)
            out[6 + row] = rotation(row, 2)
        }
    }

    /** Writes, column-major, the normal matrix that goes with [entityToScreen]. */
    fun entityNormals(out: FloatArray) {
        for (row in 0 until 3) {
            out[row] = -rotation(row, 0)
            out[3 + row] = -rotation(row, 1)
            out[6 + row] = rotation(row, 2)
        }
    }

    // Rows of the turn and tilt, the last one negated so it points towards the viewer.
    private fun rotation(row: Int, column: Int): Float = when (row) {
        0 -> when (column) {
            0 -> cy
            1 -> 0f
            else -> sy
        }
        1 -> when (column) {
            0 -> sy * sp
            1 -> cp
            else -> -cy * sp
        }
        else -> when (column) {
            0 -> sy * cp
            1 -> -sp
            else -> -cy * cp
        }
    }

    private companion object {
        // LivingEntityRenderer flips y and x, AvatarRenderer scales by 0.9375 and both lift the
        // model 1.501 blocks; undoing that turns blocks back into model pixels.
        const val PX_PER_BLOCK = 16f
        const val ENTITY_SCALE = PX_PER_BLOCK / 0.9375f
        const val ENTITY_LIFT = 1.501f * PX_PER_BLOCK
    }
}
