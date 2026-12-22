package dev.deftu.bettercloaks.optifine.screen

enum class EditorMode {
    PRESET,
    CUSTOM,
    BANNER;

    val langKey = "bettercloaks.optifine.mode.${name.lowercase()}"
}
