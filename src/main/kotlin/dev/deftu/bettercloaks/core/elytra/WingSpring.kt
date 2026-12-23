package dev.deftu.bettercloaks.core.elytra

/** Closes with too little damping to stop at once, so the wings wobble on landing. */
internal class WingSpring {
    var value = 0f
        private set
    private var speed = 0f

    fun reset(target: Float) {
        value = target
        speed = 0f
    }

    fun step(dt: Float, target: Float) {
        val landed = target == 0f
        val stiffness = if (landed) CLOSING else OPENING
        val damping = if (landed) CLOSING_DAMPING else OPENING_DAMPING
        speed += (stiffness * stiffness * (target - value) - 2f * damping * stiffness * speed) * dt
        value += speed * dt
    }

    private companion object {
        // Radians per second, and fractions of critical damping.
        const val OPENING = 9f
        const val OPENING_DAMPING = 0.9f
        const val CLOSING = 12f
        const val CLOSING_DAMPING = 0.26f
    }
}
