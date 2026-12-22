package dev.deftu.bettercloaks.core.optifine

/** The designs OptiFine draws itself. [id] names one in its form and image URLs. */
enum class CapePreset {
    STANDARD,
    WHITE,
    GRAY,
    BLACK,
    RED,
    GREEN,
    BLUE,
    YELLOW,
    PURPLE,
    CYAN;

    val id = name.lowercase()
    val langKey = "bettercloaks.optifine.preset.$id"
}
