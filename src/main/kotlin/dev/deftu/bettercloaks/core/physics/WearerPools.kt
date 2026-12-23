package dev.deftu.bettercloaks.core.physics

// Previews turn a player to face the mouse and stand still, so they can't share what the world's movement pulls on.
class WearerPools<K : Any, V : Wearer>(create: () -> V) {
    private val level = WearerPool<K, V>(create = create)
    private val previews = WearerPool<K, V>(MAX_PREVIEWS, create)
    private var lastSweep = 0L

    fun get(key: K, inLevel: Boolean): V = if (inLevel) level.get(key) else previews.get(key)

    fun sweep(nowNanos: Long) {
        if (nowNanos - lastSweep <= SWEEP_INTERVAL_NANOS) return
        lastSweep = nowNanos
        level.sweep(nowNanos - FORGET_AFTER_NANOS)
        previews.sweep(nowNanos - FORGET_AFTER_NANOS)
    }

    private companion object {
        const val MAX_PREVIEWS = 16
        const val SWEEP_INTERVAL_NANOS = 1_000_000_000L
        const val FORGET_AFTER_NANOS = 30_000_000_000L
    }
}
