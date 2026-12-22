package dev.deftu.bettercloaks.core.banner

/**
 * Reads and writes OptiFine banner codes: `<colour><pattern>` pairs, base first.
 *
 * OptiFine's cape page saves malformed codes without complaint, so anything that is not a clean
 * code is rejected here rather than passed on.
 */
object BannerCodec {
    private const val BASE_PATTERN = 'a'
    private const val TRANSPARENT = 'Z'

    fun check(code: String): BannerCodeError? {
        if (code.isEmpty()) return BannerCodeError.EMPTY
        if (code.length % 2 != 0) return BannerCodeError.ODD_LENGTH
        if (code.length / 2 > BannerCode.MAX_PAIRS) return BannerCodeError.TOO_MANY_LAYERS
        val baseColour = code[0]
        val basePattern = code[1]
        val transparent = baseColour == TRANSPARENT && basePattern == TRANSPARENT
        if (!transparent) {
            if (BannerColour.byCode(baseColour) == null && baseColour != TRANSPARENT) return BannerCodeError.UNKNOWN_COLOUR
            if (baseColour == TRANSPARENT || basePattern != BASE_PATTERN) return BannerCodeError.BAD_BASE
        }
        for (i in 2 until code.length step 2) {
            if (BannerColour.byCode(code[i]) == null) return BannerCodeError.UNKNOWN_COLOUR
            if (BannerPattern.byCode(code[i + 1]) == null) return BannerCodeError.UNKNOWN_PATTERN
        }
        return null
    }

    fun decode(code: String): BannerCode? {
        if (check(code) != null) return null
        val base = if (code[0] == TRANSPARENT) null else BannerColour.byCode(code[0])
        val layers = (2 until code.length step 2).map { i ->
            val colour = BannerColour.byCode(code[i]) ?: return null
            val pattern = BannerPattern.byCode(code[i + 1]) ?: return null
            BannerLayer(colour, pattern)
        }
        return BannerCode(base, layers)
    }

    fun encode(banner: BannerCode): String = buildString((banner.layers.size + 1) * 2) {
        if (banner.base == null) {
            append(TRANSPARENT).append(TRANSPARENT)
        } else {
            append(banner.base.code).append(BASE_PATTERN)
        }
        banner.layers.forEach { append(it.colour.code).append(it.pattern.code) }
    }
}
