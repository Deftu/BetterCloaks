package dev.deftu.bettercloaks.core.elytra

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sqrt

internal object WingEase {
    private const val GOLDEN = 0.618034f

    /** Fraction of the way to a target covered in [dt]. Splitting [dt] up ends at the same place, so frame rate doesn't matter. */
    fun share(dt: Float, seconds: Float): Float = 1f - exp(-dt / seconds)

    fun ramp(from: Float, to: Float, value: Float): Float {
        val t = ((value - from) / (to - from)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    fun mix(from: Float, to: Float, share: Float): Float = from + (to - from) * share

    /** Close to [value] when it is small, and never past [limit]. */
    fun limit(value: Float, limit: Float): Float {
        val share = value / limit
        return value / sqrt(1f + share * share)
    }

    /** Like [limit], but slows down from the start. */
    fun settle(value: Float, limit: Float): Float = value / (1f + abs(value) / limit)

    /** Golden-ratio steps from 0 to 1, so values in a row never land close together. */
    fun next(share: Float): Float = (share + GOLDEN) % 1f
}
