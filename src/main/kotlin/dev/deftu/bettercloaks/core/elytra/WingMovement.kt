package dev.deftu.bettercloaks.core.elytra

import dev.deftu.bettercloaks.core.physics.DEG_TO_RAD
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max

/** Follows what the wearer does over time. [WingPoser] turns it into angles. */
internal class WingMovement {
    val beat = WingBeat()

    // Eased from 0 to 1: gliding, and free to hold the wings open on the ground.
    var glide = 0f
        private set
    var hold = 0f
        private set

    /** From 0 to 1, how far vanilla has spread the wings for a glide. */
    var spread = 0f
        private set

    /** 0 on the ground, up to 1 in a long fall. Swings past 0 on landing. */
    val aloft: Float get() = air.value
    val breathing: Float get() = rest * breath.value
    val dive: Float get() = tracker.dive
    val turn: Float get() = tracker.turn

    private val tracker = WingTracker()
    private val cruise = WingCruise()
    private val breath = WingBreath()
    private val air = WingSpring()
    private var rest = 0f
    private var wasGliding = false

    fun reset(inputs: WingInputs) {
        val seed = seed(inputs.x, inputs.z)
        tracker.reset(inputs)
        beat.stop()
        cruise.reset(seed)
        breath.reset(seed)
        air.reset(airTarget(inputs))
        glide = glideTarget(inputs)
        hold = holdTarget(inputs)
        rest = restTarget(inputs)
        spread = spreadOf(inputs)
        wasGliding = inputs.gliding
    }

    fun advance(seconds: Float, inputs: WingInputs, feel: WingFeel) {
        tracker.sample(seconds, inputs)
        spread = spreadOf(inputs)
        if (inputs.gliding && !wasGliding) {
            beat.takeOff()
            cruise.restart()
        }

        wasGliding = inputs.gliding
        val steps = ceil(seconds / STEP_SECONDS).toInt().coerceIn(1, MAX_STEPS)
        repeat(steps) { step(seconds / steps, inputs, feel) }
    }

    private fun step(dt: Float, inputs: WingInputs, feel: WingFeel) {
        tracker.step(dt)
        glide += (glideTarget(inputs) - glide) * WingEase.share(dt, GLIDE_SECONDS)
        hold += (holdTarget(inputs) - hold) * WingEase.share(dt, HOLD_SECONDS)
        rest += (restTarget(inputs) - rest) * WingEase.share(dt, REST_SECONDS)
        air.step(dt, airTarget(inputs))
        breath.step(dt, feel.idleSpeed)
        flap(dt, inputs, feel)
    }

    private fun flap(dt: Float, inputs: WingInputs, feel: WingFeel) {
        if (feel.flap == 0f || (!inputs.gliding && glide <= LANDED)) {
            beat.stop()
            return
        }

        val cruising = cruise.step(dt, feel.effort)
        // Half-open wings can't beat, so the take-off waits for them to spread.
        val ready = inputs.gliding && spread >= READY_SPREAD
        if (!ready && !beat.moving) return
        val strength = if (ready) strength(inputs, cruising) else 0f
        beat.step(dt, strength, feel.flapSpeed * if (inputs.boosting) BOOST_PACE else 1f)
    }

    private fun strength(inputs: WingInputs, cruising: Float): Float {
        if (inputs.boosting) return 1f
        val climb = WingEase.ramp(CLIMB_SLOW, CLIMB_FAST, tracker.up)
        return if (climb > 0f) max(cruising, CLIMB_STRENGTH + CLIMB_EXTRA * climb) else cruising
    }

    private fun spreadOf(inputs: WingInputs): Float = WingEase.ramp(HALF_SPREAD, NEARLY_SPREAD, abs(inputs.roll))

    private fun glideTarget(inputs: WingInputs): Float = if (inputs.gliding) 1f else 0f

    private fun holdTarget(inputs: WingInputs): Float = if (inputs.gliding || inputs.crouching || inputs.riding) 0f else 1f - inputs.swim

    private fun restTarget(inputs: WingInputs): Float {
        if (!inputs.onGround) return 0f
        val walking = WingEase.ramp(STILL_WALK, MOVING_WALK, inputs.walkSpeed)
        val sliding = WingEase.ramp(STILL_SPEED, MOVING_SPEED, tracker.across)
        return holdTarget(inputs) * (1f - max(walking, sliding))
    }

    // Stays open under a glide, so that landing from one wobbles too.
    private fun airTarget(inputs: WingInputs): Float = when {
        inputs.gliding -> 1f
        inputs.onGround || inputs.riding -> 0f
        else -> WingEase.mix(HOP_OPEN, 1f, WingEase.ramp(HOP_SPEED, FALL_SPEED, -tracker.up))
    }

    // From where the wearer is first seen, so that two players side by side don't move in step.
    private fun seed(x: Double, z: Double): Float {
        val bits = (x.toRawBits() * SEED_X + z.toRawBits()) * SEED_Z
        return (bits ushr SEED_SHIFT).toFloat() / (1 shl SEED_BITS)
    }

    private companion object {
        const val STEP_SECONDS = 1f / 120f
        const val MAX_STEPS = 30

        const val GLIDE_SECONDS = 0.1f
        const val HOLD_SECONDS = 0.15f
        const val REST_SECONDS = 0.3f
        const val LANDED = 0.01f

        const val HALF_SPREAD = 35 * DEG_TO_RAD
        const val NEARLY_SPREAD = 75 * DEG_TO_RAD
        const val READY_SPREAD = 0.5f

        const val STILL_WALK = 0.03f
        const val MOVING_WALK = 0.3f

        // Speeds in blocks per second.
        const val STILL_SPEED = 0.2f
        const val MOVING_SPEED = 1.5f
        const val HOP_OPEN = 0.65f
        const val HOP_SPEED = 3f
        const val FALL_SPEED = 14f
        const val CLIMB_SLOW = 1f
        const val CLIMB_FAST = 6f
        const val CLIMB_STRENGTH = 0.6f
        const val CLIMB_EXTRA = 0.15f
        const val BOOST_PACE = 1.2f

        const val SEED_X = -7046029254386353131L
        const val SEED_Z = -4658895280553007687L
        const val SEED_BITS = 24
        const val SEED_SHIFT = 40
    }
}
