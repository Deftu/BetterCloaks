package dev.deftu.bettercloaks.core.source

/** ARGB pixels, one array of [width] × [height] per animation frame. */
class CapeImage(val width: Int, val height: Int, val frames: List<IntArray>) {
    /** Whether any pixel the cape model shows is see-through. The rest of the texture is empty on most capes. */
    fun isTranslucent(): Boolean {
        val scale = width / BASE_WIDTH
        for (y in 0 until minOf(height, CAPE_HEIGHT * scale)) {
            val inset = if (y < scale) scale else 0
            for (x in inset until CAPE_WIDTH * scale - inset) {
                for (frame in frames) if (frame[y * width + x] ushr ALPHA_SHIFT != OPAQUE) return true
            }
        }

        return false
    }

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
        const val MAX_WIDTH = 1024
        const val MAX_FRAMES = 256
        private const val CAPE_WIDTH = 22
        private const val CAPE_HEIGHT = 17
        private const val ELYTRA_X = 22
        private const val ELYTRA_END = 46
        private const val ELYTRA_HEIGHT = 22
        private const val ALPHA_SHIFT = 24
        private const val OPAQUE = 0xFF
    }
}
