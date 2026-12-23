package dev.deftu.bettercloaks.core.elytra

/** Bends one wing under the air that carries it, and lets its tip trail behind when it tilts. */
internal class WingFlex {
    private var pitch = 0f
    private var tilt = 0f

    fun reset(pitch: Float) {
        this.pitch = pitch
        tilt = 0f
    }

    fun follow(dt: Float, pitch: Float) {
        tilt += ((pitch - this.pitch) / dt - tilt) * WingEase.share(dt, TRAIL_SECONDS)
        this.pitch = pitch
    }

    fun bend(load: Float, amount: Float): Float = WingEase.limit((load * LOAD_BEND - tilt * TRAIL_BEND) * amount, MAX_BEND)

    private companion object {
        const val TRAIL_SECONDS = 0.05f
        const val LOAD_BEND = 0.14f
        const val TRAIL_BEND = 0.1f
        const val MAX_BEND = 0.9f
    }
}
