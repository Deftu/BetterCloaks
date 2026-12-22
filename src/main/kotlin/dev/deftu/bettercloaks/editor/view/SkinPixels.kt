package dev.deftu.bettercloaks.editor.view

/** A 64 × 64 player skin as row-major ARGB, laid out and alpha-fixed the way vanilla uploads it. */
class SkinPixels(val argb: IntArray, val slim: Boolean) {
    init {
        require(argb.size == SIZE * SIZE) { "A skin is $SIZE × $SIZE" }
    }

    companion object {
        const val SIZE = 64
        private const val LEGACY_HEIGHT = 32
        private const val ALPHA_SHIFT = 24
        private const val OPAQUE = 0xFF000000.toInt()
        private const val HALF_ALPHA = 128

        /** A flat grey body for when no skin could be read at all. */
        fun blank(slim: Boolean = false) = SkinPixels(IntArray(SIZE * SIZE) { BLANK }, slim)

        private const val BLANK = 0xFF8A8A8A.toInt()

        /**
         * A skin file as vanilla's downloader fixes it: 64 × 32 legacy skins get the 64 × 64
         * layout with mirrored limbs, and the inner layer is made opaque. Null for other sizes.
         */
        fun fromImage(width: Int, height: Int, argb: IntArray, slim: Boolean): SkinPixels? {
            if (width != SIZE || (height != SIZE && height != LEGACY_HEIGHT)) return null
            val out = IntArray(SIZE * SIZE)
            argb.copyInto(out, 0, 0, width * height)
            val legacy = height == LEGACY_HEIGHT
            if (legacy) convertLegacy(out)
            setNoAlpha(out, 0, 0, 32, 16)
            if (legacy) notchTransparency(out, 32, 0, 64, 32)
            setNoAlpha(out, 0, 16, 64, 32)
            setNoAlpha(out, 16, 48, 48, 64)
            //? if <1.21 {
            /*// 1.8.9 drops an outer layer without a single see-through pixel, on every skin.
            notchTransparency(out, 32, 0, 64, 32)
            notchTransparency(out, 0, 32, 16, 48)
            notchTransparency(out, 16, 32, 40, 48)
            notchTransparency(out, 40, 32, 56, 48)
            notchTransparency(out, 0, 48, 16, 64)
            notchTransparency(out, 48, 48, 64, 64)
            *///?}
            return SkinPixels(out, slim)
        }

        @Suppress("MagicNumber") // vanilla's legacy skin copy table
        private fun convertLegacy(p: IntArray) {
            copyRect(p, 4, 16, 16, 32, 4, 4)
            copyRect(p, 8, 16, 16, 32, 4, 4)
            copyRect(p, 0, 20, 24, 32, 4, 12)
            copyRect(p, 4, 20, 16, 32, 4, 12)
            copyRect(p, 8, 20, 8, 32, 4, 12)
            copyRect(p, 12, 20, 16, 32, 4, 12)
            copyRect(p, 44, 16, -8, 32, 4, 4)
            copyRect(p, 48, 16, -8, 32, 4, 4)
            copyRect(p, 40, 20, 0, 32, 4, 12)
            copyRect(p, 44, 20, -8, 32, 4, 12)
            copyRect(p, 48, 20, -16, 32, 4, 12)
            copyRect(p, 52, 20, -8, 32, 4, 12)
        }

        // NativeImage.copyRect with flipX: the block moves by (dx, dy) and is mirrored left to right.
        @Suppress("LongParameterList") // one rectangle copy
        private fun copyRect(p: IntArray, x: Int, y: Int, dx: Int, dy: Int, w: Int, h: Int) {
            for (row in 0 until h) {
                for (col in 0 until w) {
                    p[(y + dy + row) * SIZE + x + dx + w - 1 - col] = p[(y + row) * SIZE + x + col]
                }
            }
        }

        private fun setNoAlpha(p: IntArray, x0: Int, y0: Int, x1: Int, y1: Int) {
            for (y in y0 until y1) {
                for (x in x0 until x1) p[y * SIZE + x] = p[y * SIZE + x] or OPAQUE
            }
        }

        // Old skins often filled the hat area with an opaque colour; vanilla clears it when nothing there is see-through.
        private fun notchTransparency(p: IntArray, x0: Int, y0: Int, x1: Int, y1: Int) {
            for (y in y0 until y1) {
                for (x in x0 until x1) {
                    if (p[y * SIZE + x] ushr ALPHA_SHIFT < HALF_ALPHA) return
                }
            }

            for (y in y0 until y1) {
                for (x in x0 until x1) p[y * SIZE + x] = p[y * SIZE + x] and 0xFFFFFF
            }
        }
    }
}
