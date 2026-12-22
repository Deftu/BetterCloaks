package dev.deftu.bettercloaks.core.banner

/** Reads the 20×40 banner flag out of a vanilla pattern texture as one coverage byte per pixel. */
object BannerMask {
    const val WIDTH = 20
    const val HEIGHT = 40
    const val SIZE = WIDTH * HEIGHT
    private const val TEXTURE_SIZE = 64
    private const val FLAG_X = 1
    private const val FLAG_Y = 1
    private const val BYTE_MASK = 0xFF

    /**
     * [argb] is a pattern texture, row-major. Resource packs may ship it larger than 64×64, and of
     * any shape, so the flag is sampled across it as the game does. 1.8.9 keeps coverage in the red channel of
     * opaque pixels ([fromRed]); 1.21 and later keep it in alpha.
     */
    fun extract(argb: IntArray, width: Int, height: Int, fromRed: Boolean): ByteArray? {
        if (width < TEXTURE_SIZE || height < TEXTURE_SIZE || argb.size < width * height) return null
        val mask = ByteArray(SIZE)
        for (y in 0 until HEIGHT) {
            val row = (FLAG_Y + y) * height / TEXTURE_SIZE * width
            for (x in 0 until WIDTH) {
                val c = argb[row + (FLAG_X + x) * width / TEXTURE_SIZE]
                val alpha = c ushr 24
                mask[y * WIDTH + x] = when {
                    !fromRed -> alpha
                    alpha == 0 -> 0
                    else -> (c shr 16) and BYTE_MASK
                }.toByte()
            }
        }

        return mask
    }
}
