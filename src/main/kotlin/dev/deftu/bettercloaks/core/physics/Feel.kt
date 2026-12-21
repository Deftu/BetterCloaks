package dev.deftu.bettercloaks.core.physics

import kotlin.math.cos
import kotlin.math.sin

data class Feel(
    val gravity: Float,
    /** Fraction of velocity lost per 60 Hz step. */
    val damping: Float,
    val stiffness: Float,
    val shear: Float,
    val iterations: Int,
    /** Fraction of the wearer's motion copied rigidly; the rest makes the cape trail. */
    val follow: Float,
    /** Drag from motion along the cape's own surface (edge-on), relative to motion into its face. */
    val edgeDrag: Float,
    val forwardResponse: Float,
    val sideResponse: Float,
    val verticalResponse: Float,
    val turnResponse: Float,
    val maxSwing: Float,
    val maxSideSwing: Float,
    val maxTwist: Float,
    val windResponse: Float,
    val waveAmplitude: Float,
    val waveSpeed: Float,
    val waveLength: Float,
    val sideWave: Float,
) {
    internal val keep = 1f - damping
    internal val swingCos = cos(maxSwing * DEG_TO_RAD)
    internal val swingSin = sin(maxSwing * DEG_TO_RAD)
    internal val swingRad = maxSwing * DEG_TO_RAD
    internal val sideCos = cos(maxSideSwing * DEG_TO_RAD)
    internal val sideSin = sin(maxSideSwing * DEG_TO_RAD)
    internal val sideRad = maxSideSwing * DEG_TO_RAD
    internal val twistRad = maxTwist * DEG_TO_RAD
}
