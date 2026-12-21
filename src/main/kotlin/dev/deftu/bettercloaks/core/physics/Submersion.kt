package dev.deftu.bettercloaks.core.physics

/** How much of a standing player's cape is under water, from 0 to 1. */
object Submersion {
    // Blocks above the feet, for a player at normal scale.
    private const val HEM = 0.47f
    private const val SHOULDERS = 1.41f

    fun of(depth: Float): Float = ((depth - HEM) / (SHOULDERS - HEM)).coerceIn(0f, 1f)
}
