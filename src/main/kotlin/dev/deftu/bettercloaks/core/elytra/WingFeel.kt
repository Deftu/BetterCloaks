package dev.deftu.bettercloaks.core.elytra

data class WingFeel(
    val lift: Float,
    val idle: Float,
    /** Cycles per second. */
    val idleSpeed: Float,
    val restOpen: Float,
    val fallOpen: Float,
    val flap: Float,
    /** Beats per second. */
    val flapSpeed: Float,
    /** Fraction of level flight spent beating. At 0 the wings only beat to take off, climb or boost. */
    val effort: Float,
    val tuck: Float,
    val bank: Float,
    val flex: Float,
) {
    internal val still = lift == 0f && idle == 0f && restOpen == 0f && fallOpen == 0f && flap == 0f && tuck == 0f && bank == 0f && flex == 0f

    fun scaled(amount: Float): WingFeel = copy(
        lift = lift * amount,
        idle = idle * amount,
        restOpen = restOpen * amount,
        fallOpen = fallOpen * amount,
        flap = flap * amount,
        tuck = tuck * amount,
        bank = bank * amount,
        flex = flex * amount,
    )
}
