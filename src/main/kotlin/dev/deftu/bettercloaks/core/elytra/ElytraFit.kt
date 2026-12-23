package dev.deftu.bettercloaks.core.elytra

import kotlin.math.PI
import kotlin.math.abs

/** Where the wings sit and how far moving lifts them, as changes to vanilla's pose. Lengths in model pixels, angles in radians. */
object ElytraFit {
    /** How far each wing moves away from the spine. */
    const val SPREAD = 0.8f

    /** How far the wings move down and in towards the back. */
    const val DROP = 0.3f
    const val PULL = 1.9f

    /** How much closer folded wings lie to the back. */
    const val TUCK = (PI / 36).toFloat()

    /** The tilt away from the back, and the turn outwards, at full [lift]. */
    const val LIFT_TILT = (PI * 2 / 9).toFloat()
    const val LIFT_TURN = (PI * 2 / 45).toFloat()

    // Vanilla folds the wings to 15° for a standing player and opens them to 45° and beyond to crouch or glide.
    private const val FOLDED = (PI / 12).toFloat()
    private const val OPENING = (PI / 6).toFloat()

    /** 1 for wings folded as on a standing player, down to 0 as crouching or gliding opens them to [wingRoll]. */
    @JvmStatic
    fun folded(wingRoll: Float): Float = (1f - (abs(wingRoll) - FOLDED) / OPENING).coerceIn(0f, 1f)

    /** How far moving at [walkSpeed] lifts the wings, from 0 to 1. [glide] and [swim] are how far into those poses the wearer is. */
    @JvmStatic
    fun lift(wingRoll: Float, walkSpeed: Float, glide: Float, swim: Float): Float =
        folded(wingRoll) * walkSpeed.coerceIn(0f, 1f) * (1f - glide) * (1f - swim)
}
