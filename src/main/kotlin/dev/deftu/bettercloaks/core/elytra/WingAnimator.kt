package dev.deftu.bettercloaks.core.elytra

class WingAnimator {
    val pose = WingPose()

    var lastSeenNanos = 0L
        private set

    private val movement = WingMovement()
    private val poser = WingPoser()
    private val leftFlex = WingFlex()
    private val rightFlex = WingFlex()
    private var running = false

    fun update(nowNanos: Long, inputs: WingInputs, feel: WingFeel) {
        val elapsed = (nowNanos - lastSeenNanos) / NANOS_PER_SECOND
        lastSeenNanos = nowNanos
        when {
            feel.still -> showVanilla(inputs)
            !running || elapsed > STALE_SECONDS -> restart(inputs, feel)
            // Two draws can fall on the same tick of the clock.
            elapsed > 0f -> advance(elapsed, inputs, feel)
        }
    }

    private fun showVanilla(inputs: WingInputs) {
        running = false
        pose.turn(inputs.pitch, inputs.pitch, inputs.yaw, inputs.roll)
        pose.left.flex = 0f
        pose.right.flex = 0f
    }

    private fun restart(inputs: WingInputs, feel: WingFeel) {
        running = true
        movement.reset(inputs)
        poser.apply(pose, inputs, movement, feel)
        leftFlex.reset(pose.left.pitch)
        rightFlex.reset(pose.right.pitch)
        bend(feel)
    }

    private fun advance(seconds: Float, inputs: WingInputs, feel: WingFeel) {
        movement.advance(seconds, inputs, feel)
        poser.apply(pose, inputs, movement, feel)
        leftFlex.follow(seconds, pose.left.pitch)
        rightFlex.follow(seconds, pose.right.pitch)
        bend(feel)
    }

    private fun bend(feel: WingFeel) {
        val load = movement.glide * pose.open
        pose.left.flex = leftFlex.bend(load, feel.flex)
        pose.right.flex = rightFlex.bend(load, feel.flex)
    }

    private companion object {
        const val NANOS_PER_SECOND = 1e9f
        const val STALE_SECONDS = 0.5f
    }
}
