package dev.deftu.bettercloaks.core.banner

enum class BannerCodeError {
    EMPTY,
    ODD_LENGTH,
    TOO_MANY_LAYERS,
    BAD_BASE,
    UNKNOWN_COLOUR,
    UNKNOWN_PATTERN,
    ;

    val langKey = "bettercloaks.banner.error.${name.lowercase()}"
}
