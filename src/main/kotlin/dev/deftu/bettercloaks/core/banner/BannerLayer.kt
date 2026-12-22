package dev.deftu.bettercloaks.core.banner

data class BannerLayer(val colour: BannerColour, val pattern: BannerPattern) {
    val isEmpty: Boolean
        get() = pattern == BannerPattern.EMPTY
}
