package dev.deftu.bettercloaks.core.banner

/** A banner as OptiFine stores it. A null [base] is the transparent base (`ZZ`). */
data class BannerCode(val base: BannerColour?, val layers: List<BannerLayer>) {
    init {
        require(layers.size <= MAX_LAYERS) { "at most $MAX_LAYERS layers" }
    }

    companion object {
        /** Most pairs a code can hold, base included. */
        const val MAX_PAIRS = 17
        const val MAX_LAYERS = MAX_PAIRS - 1
    }
}
