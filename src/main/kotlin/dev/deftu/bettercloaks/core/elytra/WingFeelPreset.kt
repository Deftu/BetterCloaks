package dev.deftu.bettercloaks.core.elytra

@Suppress("MagicNumber") // preset tuning values
enum class WingFeelPreset(val feel: WingFeel) {
    VANILLA(feel()),
    VANILLA_PLUS(feel(lift = 1f, idle = 0.05f, idleSpeed = 0.25f, fallOpen = 0.15f, tuck = 0.5f, bank = 0.35f, flex = 0.35f)),
    BIRD(feel(lift = 1f, idle = 0.15f, idleSpeed = 0.35f, fallOpen = 0.6f, flap = 0.6f, flapSpeed = 2.8f, effort = 0.25f, tuck = 0.9f, bank = 0.75f, flex = 0.6f)),
    DRAGON(feel(lift = 0.8f, idle = 0.3f, idleSpeed = 0.16f, restOpen = 0.3f, fallOpen = 1f, flap = 1f, flapSpeed = 1.1f, effort = 0.45f, tuck = 1f, bank = 0.6f, flex = 1f)),
    BUTTERFLY(feel(lift = 0.7f, idle = 0.9f, idleSpeed = 0.35f, restOpen = 0.15f, fallOpen = 0.85f, flap = 0.55f, flapSpeed = 5f, effort = 1f, tuck = 0.3f, bank = 0.5f, flex = 0.35f)),
    ANGEL(feel(lift = 0.9f, idle = 0.25f, idleSpeed = 0.2f, restOpen = 0.55f, fallOpen = 0.95f, flap = 0.75f, flapSpeed = 0.85f, effort = 0.35f, tuck = 0.5f, bank = 0.4f, flex = 0.7f)),
}

@Suppress("LongParameterList") // preset builder, always called with named arguments
private fun feel(
    lift: Float = 0f,
    idle: Float = 0f,
    idleSpeed: Float = 0.25f,
    restOpen: Float = 0f,
    fallOpen: Float = 0f,
    flap: Float = 0f,
    flapSpeed: Float = 2f,
    effort: Float = 0f,
    tuck: Float = 0f,
    bank: Float = 0f,
    flex: Float = 0f,
) = WingFeel(
    lift = lift,
    idle = idle,
    idleSpeed = idleSpeed,
    restOpen = restOpen,
    fallOpen = fallOpen,
    flap = flap,
    flapSpeed = flapSpeed,
    effort = effort,
    tuck = tuck,
    bank = bank,
    flex = flex,
)
