package dev.deftu.bettercloaks.editor.view

/** The pixels the preview reads texel colours from: the shown cape frame and the skin. */
class TexelSource {
    var cape: IntArray? = null
    var capeWidth = DEFAULT_WIDTH
    var skin: IntArray? = null

    val capeHeight get() = capeWidth / 2

    /**
     * The colour of a texel as a run key: see-through cape texels all become 0 (still drawn, so
     * they can be painted on) and see-through skin texels [SKIP] (not drawn).
     */
    fun key(skinTexture: Boolean, x: Int, y: Int): Int {
        val c = if (skinTexture) {
            val pixels = skin ?: return SKIP
            pixels[y.coerceIn(0, SkinPixels.SIZE - 1) * SkinPixels.SIZE + x.coerceIn(0, SkinPixels.SIZE - 1)]
        } else {
            val pixels = cape ?: return 0
            pixels[y.coerceIn(0, capeHeight - 1) * capeWidth + x.coerceIn(0, capeWidth - 1)]
        }

        return if (c ushr ALPHA_SHIFT != 0) c else if (skinTexture) SKIP else 0
    }

    companion object {
        /** No geometry: a see-through skin texel or a cell hidden inside another part. */
        const val SKIP = 1

        /** A cell cut by another part, drawn from its own pieces. Never merged into a run. */
        const val PARTIAL = 2

        private const val DEFAULT_WIDTH = 64
        private const val ALPHA_SHIFT = 24
    }
}
