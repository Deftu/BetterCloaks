package dev.deftu.bettercloaks.core.physics

import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

// Incommensurate sines so the gusts never visibly repeat. Shared by every cape so they move together.
@Suppress("MagicNumber") // tuning constants of the noise
object WindField {
    // Writes world-space (x, z) acceleration in px/s² into out.
    fun sample(time: Float, strength: Float, out: FloatArray) {
        if (strength <= 0f) {
            out[0] = 0f
            out[1] = 0f
            return
        }

        val heading = 0.6f * sin(time * 0.031f) + 0.4f * sin(time * 0.017f + 1.3f)
        val gust = sin(time * 0.53f) * sin(time * 0.29f + 0.7f) + 0.5f * sin(time * 1.7f + 2.1f)
        val magnitude = BASE * strength * max(0.15f, 0.6f + 0.5f * gust)
        out[0] = cos(heading) * magnitude
        out[1] = sin(heading) * magnitude
    }

    private const val BASE = 90f
}
