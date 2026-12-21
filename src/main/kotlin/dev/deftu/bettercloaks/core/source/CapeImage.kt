package dev.deftu.bettercloaks.core.source

/** ARGB pixels, one array of [width] × [height] per animation frame. */
class CapeImage(val width: Int, val height: Int, val frames: List<IntArray>) {
    /** Whether [frame] has anything drawn on the elytra. Many capes don't, which would make the elytra invisible. */
    fun hasElytra(frame: Int): Boolean {
        val scale = width / BASE_WIDTH
        val argb = frames[frame]
        for (y in 0 until minOf(height, ELYTRA_HEIGHT * scale)) {
            for (x in ELYTRA_X * scale until ELYTRA_END * scale) if (argb[y * width + x] ushr ALPHA_SHIFT != 0) return true
        }

        return false
    }

    companion object {
        const val BASE_WIDTH = 64
        private const val ELYTRA_X = 22
        private const val ELYTRA_END = 46
        private const val ELYTRA_HEIGHT = 22
        private const val ALPHA_SHIFT = 24
    }
}
