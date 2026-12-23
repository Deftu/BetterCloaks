package dev.deftu.bettercloaks.core.elytra

import dev.deftu.bettercloaks.core.physics.DEG_TO_RAD
import kotlin.math.max
import kotlin.math.min

/** Starts from vanilla's pose and adds each movement to it. Works on the left wing, which the right one mirrors. */
internal class WingPoser {
    private var pitch = 0f
    private var yaw = 0f
    private var roll = 0f

    fun apply(pose: WingPose, inputs: WingInputs, movement: WingMovement, feel: WingFeel) {
        pitch = inputs.pitch
        yaw = inputs.yaw
        roll = inputs.roll

        val tuck = min(1f, feel.tuck) * movement.dive * movement.glide
        val spread = movement.spread * movement.glide * (1f - tuck)
        tuck(tuck)
        val opened = open(inputs, movement, feel)
        lift(inputs, min(1f, feel.lift) * (1f - opened))
        flap(movement.beat, feel.flap * spread)

        val bank = WingEase.limit(movement.turn / FULL_BANK_TURN, 1f) * feel.bank * spread * BANK_PITCH
        pose.turn(clearOfBody(pitch + bank, movement.glide), clearOfBody(pitch - bank, movement.glide), yaw, roll)
    }

    private fun tuck(amount: Float) {
        pitch = WingEase.mix(pitch, TUCKED_PITCH, amount)
        yaw = WingEase.mix(yaw, 0f, amount)
        roll = WingEase.mix(roll, TUCKED_ROLL, amount)
    }

    // Lifting tips open wings in over the spine, where they'd cut through each other.
    private fun lift(inputs: WingInputs, amount: Float) {
        val lift = ElytraFit.folded(inputs.roll) * min(1f, inputs.walkSpeed) * (1f - inputs.glide) * (1f - inputs.swim) * amount
        pitch += lift * LIFT_PITCH
        yaw += lift * LIFT_YAW
    }

    /** From 0 to 1, how far it opened them. */
    private fun open(inputs: WingInputs, movement: WingMovement, feel: WingFeel): Float {
        val held = feel.restOpen * movement.hold
        val breathing = feel.idle * movement.breathing
        val aloft = movement.aloft * (1f - movement.glide) * (1f - inputs.swim)
        val falling = max(0f, aloft)
        val wobble = max(0f, -aloft) * feel.fallOpen

        val open = (held + max(0f, feel.fallOpen - held) * falling + breathing * BREATH_OPEN).coerceIn(0f, 1f)
        roll = WingEase.mix(roll, min(roll, -WingPose.SPREAD_ROLL), open)
        roll += min(wobble * WOBBLE_ROLL, max(0f, -roll) * 0.5f)
        pitch += held * HELD_PITCH + breathing * BREATH_PITCH + aloft * feel.fallOpen * AIR_PITCH
        return open
    }

    private fun flap(beat: WingBeat, amount: Float) {
        pitch += beat.height * amount * BEAT_PITCH
        yaw += beat.twist * amount * BEAT_YAW
        // Drawn in further than this, the wings would cross over the spine.
        roll += min(beat.fold * amount * BEAT_FOLD, max(0f, CROSSING_ROLL - roll))
    }

    // In flight, a wing stops before its root goes into the wearer's arms or its tip meets the other one over the back.
    private fun clearOfBody(pitch: Float, glide: Float): Float {
        val clear = pitch.coerceIn(LOW_PITCH, HIGH_PITCH)
        val beyond = pitch - clear
        return WingEase.mix(pitch, clear + WingEase.settle(beyond, PITCH_ROOM), glide)
    }

    private companion object {
        const val TUCKED_PITCH = 6 * DEG_TO_RAD
        const val TUCKED_ROLL = -10 * DEG_TO_RAD

        const val LIFT_PITCH = 40 * DEG_TO_RAD
        const val LIFT_YAW = 8 * DEG_TO_RAD

        const val HELD_PITCH = 8 * DEG_TO_RAD
        const val AIR_PITCH = 14 * DEG_TO_RAD
        const val WOBBLE_ROLL = 14 * DEG_TO_RAD
        const val BREATH_OPEN = 0.55f
        const val BREATH_PITCH = 10 * DEG_TO_RAD

        const val BEAT_PITCH = 42 * DEG_TO_RAD
        const val BEAT_YAW = 9 * DEG_TO_RAD
        const val BEAT_FOLD = 26 * DEG_TO_RAD
        const val CROSSING_ROLL = -67 * DEG_TO_RAD

        // Degrees per second.
        const val FULL_BANK_TURN = 90f
        const val BANK_PITCH = 26 * DEG_TO_RAD

        const val LOW_PITCH = -8 * DEG_TO_RAD
        const val HIGH_PITCH = 64 * DEG_TO_RAD
        const val PITCH_ROOM = 7 * DEG_TO_RAD
    }
}
