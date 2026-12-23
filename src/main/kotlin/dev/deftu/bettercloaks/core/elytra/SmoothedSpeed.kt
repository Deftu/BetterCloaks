package dev.deftu.bettercloaks.core.elytra

/** Other players can move once a tick instead of every frame. One smoothing pass still lets those steps through, so this makes two. */
internal class SmoothedSpeed {
    var value = 0f
        private set
    private var target = 0f
    private var halfway = 0f

    fun reset() {
        value = 0f
        target = 0f
        halfway = 0f
    }

    fun sample(speed: Float) {
        target = speed
    }

    /** Carries on at the current speed. */
    fun keep() {
        target = halfway
    }

    fun step(share: Float) {
        halfway += (target - halfway) * share
        value += (halfway - value) * share
    }
}
