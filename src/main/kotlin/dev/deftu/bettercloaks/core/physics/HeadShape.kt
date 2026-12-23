package dev.deftu.bettercloaks.core.physics

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tan

/** The back of the wearer's head, with its hat, as it turns and nods. In the same space as [Cloth]. */
internal class HeadShape {
    private var yawSin = 0f
    private var yawCos = 1f
    private var slope = 0f
    private var neck = HALF_WIDTH
    private var furthest = HALF_WIDTH

    /** Yaw relative to the body and pitch relative to the neck, in radians as the game's head model has them. */
    fun turnTo(yaw: Float, pitch: Float) {
        val turn = yaw.coerceIn(-MAX_TURN, MAX_TURN)
        yawSin = sin(turn)
        yawCos = cos(turn)
        val up = (-pitch).coerceIn(-MAX_TURN, MAX_TURN)
        slope = tan(up)
        neck = HALF_WIDTH / cos(up)
        furthest = HALF_WIDTH * cos(up) + HEIGHT * max(sin(up), 0f)
    }

    /** How far back the head reaches at [x], [above] pixels over the neck. */
    fun back(x: Float, above: Float): Float {
        val rear = (min(neck + above * slope, furthest) - x * yawSin) / yawCos
        if (abs(yawSin) < STRAIGHT) return if (abs(x) <= HALF_WIDTH) rear else 0f
        val side = (HALF_WIDTH + if (yawSin > 0f) x * yawCos else -x * yawCos) / abs(yawSin)
        return min(rear, side)
    }

    private companion object {
        // 3D Skin Layers' hat, which is the bulkiest.
        const val HALF_WIDTH = 4.75f
        const val HEIGHT = 8.75f

        // 75°, short of where the tangent runs off.
        const val MAX_TURN = 1.309f
        const val STRAIGHT = 1e-3f
    }
}
