package dev.deftu.bettercloaks.core.elytra

import kotlin.math.IEEErem
import kotlin.math.sqrt

// Speeds in blocks and degrees per second.
internal class WingTracker {
    val up: Float get() = speedY.value
    val turn: Float get() = speedYaw.value
    val across: Float get() = length(speedX.value, speedZ.value)

    /** From 0 in level flight to 1 in a steep dive at speed. */
    val dive: Float
        get() {
            val speed = length(across, up)
            if (speed < DIVE_SLOW) return 0f
            return WingEase.ramp(DIVE_SHALLOW, DIVE_STEEP, -up / speed) * WingEase.ramp(DIVE_SLOW, DIVE_FAST, speed)
        }

    private val speedX = SmoothedSpeed()
    private val speedY = SmoothedSpeed()
    private val speedZ = SmoothedSpeed()
    private val speedYaw = SmoothedSpeed()
    private var lastX = 0.0
    private var lastY = 0.0
    private var lastZ = 0.0
    private var lastYaw = 0f

    fun reset(inputs: WingInputs) {
        speedX.reset()
        speedY.reset()
        speedZ.reset()
        speedYaw.reset()
        remember(inputs)
    }

    fun sample(dt: Float, inputs: WingInputs) {
        val dx = (inputs.x - lastX).toFloat()
        val dy = (inputs.y - lastY).toFloat()
        val dz = (inputs.z - lastZ).toFloat()
        if (dx * dx + dy * dy + dz * dz <= TELEPORT * TELEPORT) {
            speedX.sample(dx / dt)
            speedY.sample(dy / dt)
            speedZ.sample(dz / dt)
        } else {
            speedX.keep()
            speedY.keep()
            speedZ.keep()
        }

        speedYaw.sample((inputs.bodyYaw - lastYaw).IEEErem(FULL_TURN) / dt)
        remember(inputs)
    }

    fun step(dt: Float) {
        val share = WingEase.share(dt, SMOOTHING_SECONDS)
        speedX.step(share)
        speedY.step(share)
        speedZ.step(share)
        speedYaw.step(share)
    }

    private fun remember(inputs: WingInputs) {
        lastX = inputs.x
        lastY = inputs.y
        lastZ = inputs.z
        lastYaw = inputs.bodyYaw
    }

    private fun length(a: Float, b: Float): Float = sqrt(a * a + b * b)

    private companion object {
        const val FULL_TURN = 360f
        const val TELEPORT = 4f
        const val SMOOTHING_SECONDS = 0.07f

        // Sines of the angle downwards.
        const val DIVE_SHALLOW = 0.4f
        const val DIVE_STEEP = 0.85f
        const val DIVE_SLOW = 4f
        const val DIVE_FAST = 12f
    }
}
