package dev.deftu.bettercloaks.config

enum class EffectMode {
    OFF,
    SOURCE,
    ALWAYS;

    val label get() = "bettercloaks.config.effect.${name.lowercase()}"
}
