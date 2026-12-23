package dev.deftu.bettercloaks.core.elytra

import kotlin.math.PI
import kotlin.math.abs

// How far folded wings move from vanilla's place to sit close to the back. Lengths in model pixels, angles in radians.
object ElytraFit {
    const val SPREAD = 0.8f
    const val DROP = 0.3f
    const val PULL = 1.9f
    const val TUCK = (PI / 36).toFloat()

    // Vanilla folds the wings to 15° for a standing player and opens them to 45° and beyond to crouch or glide.
    internal const val FOLDED_ROLL = (PI / 12).toFloat()
    private const val OPENING = (PI / 6).toFloat()

    /** 1 for wings folded as on a standing player, down to 0 once they are open. */
    fun folded(roll: Float): Float = (1f - (abs(roll) - FOLDED_ROLL) / OPENING).coerceIn(0f, 1f)
}
