package dev.deftu.bettercloaks.core.elytra

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The slow opening and closing of resting wings, from 0 to 1. */
internal class WingBreath {
    var value = 0f
        private set
    private var phase = 0f
    private var pace = 0f
    private var depth = 0f

    fun reset(seed: Float) {
        phase = seed * TURN
        pace = WingEase.next(seed) * TURN
        depth = WingEase.next(WingEase.next(seed)) * TURN
        step(0f, 0f)
    }

    fun step(dt: Float, cyclesPerSecond: Float) {
        pace = (pace + dt * cyclesPerSecond * PACE_DRIFT) % TURN
        depth = (depth + dt * cyclesPerSecond * DEPTH_DRIFT) % TURN
        phase = (phase + dt * cyclesPerSecond * TURN * (1f + PACE_CHANGE * sin(pace))) % TURN
        value = (0.5f - 0.5f * cos(phase)) * (1f - DEPTH_CHANGE * (0.5f + 0.5f * sin(depth)))
    }

    private companion object {
        const val TURN = (PI * 2).toFloat()

        // Radians per cycle, incommensurate so the breathing never visibly repeats.
        const val PACE_DRIFT = 1.37f
        const val DEPTH_DRIFT = 2.23f
        const val PACE_CHANGE = 0.3f
        const val DEPTH_CHANGE = 0.4f
    }
}
