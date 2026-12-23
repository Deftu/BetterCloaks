package dev.deftu.bettercloaks.core.elytra

import dev.deftu.bettercloaks.core.physics.DEG_TO_RAD
import kotlin.math.abs

class WingPose {
    val left = WingAngles()
    val right = WingAngles()

    /** From 0, folded, to 1, spread wide. */
    var open = 0f
        private set

    fun of(side: WingSide): WingAngles = if (side == WingSide.LEFT) left else right

    /** Turns both wings. [yaw] and [roll] are the left wing's, and the right one mirrors them. */
    internal fun turn(leftPitch: Float, rightPitch: Float, yaw: Float, roll: Float) {
        left.turn(leftPitch, yaw, roll)
        right.turn(rightPitch, -yaw, -roll)
        open = ((abs(roll) - ElytraFit.FOLDED_ROLL) / (SPREAD_ROLL - ElytraFit.FOLDED_ROLL)).coerceIn(0f, 1f)
    }

    internal companion object {
        const val SPREAD_ROLL = 90 * DEG_TO_RAD
    }
}
