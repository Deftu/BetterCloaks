package dev.deftu.bettercloaks.core.banner

/** A saved OptiFine banner cape. [top] and [bottom] are RGB fill colours for the cape around the banner. */
data class BannerDesign(val code: BannerCode, val valign: BannerVAlign, val top: Int, val bottom: Int) {
    companion object {
        private const val MARKER = "Cape updated, design: banner_"
        private const val HEX_RADIX = 16
        private val design = Regex("""([A-Za-z0-9]+)_([stmb])_([0-9A-Fa-f]{6})_([0-9A-Fa-f]{6})(?![0-9A-Za-z_])""")

        /** Reads the design OptiFine reports after a save; null for non-banner or malformed designs. */
        fun parse(response: String): BannerDesign? {
            val start = response.indexOf(MARKER)
            if (start < 0) return null
            val match = design.matchAt(response, start + MARKER.length) ?: return null
            val (code, valign, top, bottom) = match.destructured
            return BannerDesign(
                BannerCodec.decode(code) ?: return null,
                BannerVAlign.byCode(valign[0]) ?: return null,
                top.toInt(HEX_RADIX),
                bottom.toInt(HEX_RADIX),
            )
        }
    }
}
