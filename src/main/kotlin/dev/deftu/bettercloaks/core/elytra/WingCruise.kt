package dev.deftu.bettercloaks.core.elytra

/** Level flight, which alternates between gliding and a few beats. */
internal class WingCruise {
    private var cycle = 0f
    private var chance = 0f

    fun reset(seed: Float) {
        chance = seed
        restart()
    }

    /** Begins a new cycle, which starts with the glide. */
    fun restart() {
        cycle = 0f
    }

    /** How strongly to beat right now, from 0 to 1. */
    fun step(dt: Float, effort: Float): Float {
        cycle += dt / (CYCLE_SECONDS + CYCLE_SPREAD * (chance - 0.5f))
        if (cycle >= 1f) {
            cycle -= 1f
            chance = WingEase.next(chance)
        }

        return if (effort > 0f && cycle >= 1f - effort) STRENGTH + EFFORT_STRENGTH * effort else 0f
    }

    private companion object {
        const val CYCLE_SECONDS = 6f
        const val CYCLE_SPREAD = 3f
        const val STRENGTH = 0.45f
        const val EFFORT_STRENGTH = 0.25f
    }
}
