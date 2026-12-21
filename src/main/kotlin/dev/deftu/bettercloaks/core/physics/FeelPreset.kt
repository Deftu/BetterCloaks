package dev.deftu.bettercloaks.core.physics

@Suppress("MagicNumber") // preset tuning values
enum class FeelPreset(val feel: Feel) {
    VANILLA_PLUS(feel(gravity = 320f, damping = 0.08f, stiffness = 0.5f, shear = 0.8f, follow = 0.2f, maxSwing = 90f, wind = 0.5f)),
    SILK(feel(gravity = 220f, damping = 0.04f, stiffness = 0.3f, shear = 0.6f, follow = 0.05f, maxSwing = 90f, maxSide = 50f, wind = 1.2f)),
    HEAVY(feel(gravity = 520f, damping = 0.14f, stiffness = 0.7f, shear = 0.9f, iterations = 5, follow = 0.35f, maxSwing = 90f, maxSide = 30f, wind = 0.3f)),
    STIFF(feel(gravity = 360f, damping = 0.12f, stiffness = 1f, shear = 1f, iterations = 6, follow = 0.4f, maxSwing = 80f, maxSide = 25f, maxTwist = 20f, wind = 0.2f)),
    FLOWING(feel(gravity = 260f, damping = 0.04f, stiffness = 0.35f, shear = 0.6f, follow = 0.1f, maxSwing = 90f, maxSide = 45f, wind = 1f, wave = 40f, waveSpeed = 0.6f, waveLength = 24f)),
    CLOTH(feel(gravity = 280f, damping = 0.05f, stiffness = 0.3f, shear = 0.6f, iterations = 5, follow = 0.1f, edgeDrag = 0.3f, maxSwing = 90f, maxSide = 50f, maxTwist = 50f, wind = 1f)),
    FLAG(feel(gravity = 160f, damping = 0.03f, stiffness = 0.25f, shear = 0.5f, follow = 0.1f, maxSwing = 90f, maxSide = 60f, wind = 2f, wave = 90f, waveSpeed = 1.2f, waveLength = 14f, sideWave = 0.4f)),
    WAVEY(feel(gravity = 300f, damping = 0.06f, stiffness = 0.6f, shear = 1f, follow = 0.15f, forward = 1.2f, turn = 0.6f, maxSwing = 90f, maxSide = 35f, wind = 0.6f, wave = 60f, waveSpeed = 0.8f, waveLength = 20f)),
}

@Suppress("LongParameterList") // preset builder, always called with named arguments
private fun feel(
    gravity: Float,
    damping: Float,
    stiffness: Float,
    shear: Float,
    iterations: Int = 4,
    follow: Float,
    edgeDrag: Float = 0.2f,
    forward: Float = 1f,
    turn: Float = 1f,
    maxSwing: Float,
    maxSide: Float = 40f,
    maxTwist: Float = 35f,
    wind: Float,
    wave: Float = 0f,
    waveSpeed: Float = 0.8f,
    waveLength: Float = 20f,
    sideWave: Float = 0f,
) = Feel(
    gravity = gravity,
    damping = damping,
    stiffness = stiffness,
    shear = shear,
    iterations = iterations,
    follow = follow,
    edgeDrag = edgeDrag,
    forwardResponse = forward,
    sideResponse = 1f,
    verticalResponse = 1f,
    turnResponse = turn,
    maxSwing = maxSwing,
    maxSideSwing = maxSide,
    maxTwist = maxTwist,
    windResponse = wind,
    waveAmplitude = wave,
    waveSpeed = waveSpeed,
    waveLength = waveLength,
    sideWave = sideWave,
)
