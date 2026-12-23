package dev.deftu.bettercloaks.editor

/** Seconds between UI frames, capped so that a stall doesn't throw the cloth around. */
class FrameClock {
    private var last = 0L

    fun tick(nowNanos: Long): Float {
        val seconds = if (last == 0L) 0f else minOf((nowNanos - last) / NANOS_PER_SECOND, MAX_SECONDS)
        last = nowNanos
        return seconds
    }

    private companion object {
        const val NANOS_PER_SECOND = 1e9f
        const val MAX_SECONDS = 0.1f
    }
}
