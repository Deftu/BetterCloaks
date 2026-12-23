package dev.deftu.bettercloaks.core.elytra

/** One wing beat after another. Raised wings always press down and come back to rest before they stop. */
internal class WingBeat {
    /** 1 raised, -1 pressed down, 0 at rest. */
    val height: Float get() = place * strength
    val fold: Float get() = if (stroke == Stroke.UP) hump() * strength else 0f
    val twist: Float get() = if (stroke == Stroke.DOWN) hump() * strength else 0f
    val moving: Boolean get() = stroke != Stroke.STILL

    private var stroke = Stroke.STILL
    private var progress = 0f
    private var place = 0f
    private var startPlace = 0f
    private var startSpeed = 0f
    private var strength = 0f
    private var pace = 0f
    private var takingOff = false

    fun stop() {
        stroke = Stroke.STILL
        progress = 0f
        place = 0f
        startPlace = 0f
        startSpeed = 0f
        strength = 0f
        takingOff = false
    }

    /** Makes the next beat a full one, whatever [step] asks for. */
    fun takeOff() {
        takingOff = true
    }

    fun step(dt: Float, wantedStrength: Float, beatsPerSecond: Float) {
        val wanted = if (takingOff) 1f else wantedStrength
        if (!moving && wanted == 0f) return
        if (moving) {
            val share = WingEase.share(dt, CHANGE_SECONDS)
            if (wanted > 0f) strength += (wanted - strength) * share
            pace += (beatsPerSecond - pace) * share
        } else {
            strength = wanted
            pace = beatsPerSecond
        }

        if (wanted > 0f && (stroke == Stroke.STILL || stroke == Stroke.SETTLE)) begin(Stroke.RAISE)
        advance(dt * pace, wanted > 0f)
    }

    private fun advance(beats: Float, goOn: Boolean) {
        progress += beats / stroke.share
        if (progress >= 1f) {
            // What is left of the step belongs to the next stroke, or the beat would run slower at low frame rates.
            val spare = (progress - 1f) * stroke.share
            progress = 1f
            begin(next(goOn))
            progress = (spare / stroke.share).coerceAtMost(1f)
        }

        place = placeAt(progress)
    }

    private fun next(goOn: Boolean): Stroke = when (stroke) {
        Stroke.RAISE, Stroke.UP -> Stroke.DOWN
        Stroke.DOWN -> if (goOn) Stroke.UP else Stroke.SETTLE
        Stroke.SETTLE, Stroke.STILL -> Stroke.STILL
    }

    private fun begin(next: Stroke) {
        val speed = speedAt(progress) / stroke.share
        startPlace = placeAt(progress)
        startSpeed = speed * next.share
        stroke = next
        progress = 0f
        if (next == Stroke.DOWN) takingOff = false
    }

    // A cubic that picks up the last stroke's place and speed and arrives without speed, so strokes join smoothly.
    private fun placeAt(t: Float): Float {
        val u = 1f - t
        return u * u * ((1f + 2f * t) * startPlace + t * startSpeed) + t * t * (3f - 2f * t) * stroke.end
    }

    private fun speedAt(t: Float): Float =
        6f * t * (1f - t) * (stroke.end - startPlace) + (1f - t) * (1f - 3f * t) * startSpeed

    private fun hump(): Float {
        val rise = 4f * progress * (1f - progress)
        return rise * rise
    }

    /** [share] is the part of a whole beat the stroke takes. */
    private enum class Stroke(val end: Float, val share: Float) {
        STILL(0f, 1f),
        RAISE(1f, 0.4f),
        DOWN(-1f, 0.36f),
        UP(1f, 0.64f),
        SETTLE(0f, 0.6f),
    }

    private companion object {
        const val CHANGE_SECONDS = 0.12f
    }
}
