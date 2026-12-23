package dev.deftu.bettercloaks.core.editor

internal object PixelScaling {
    /** Scales to exactly [dw] × [dh]. Enlarging keeps pixel art sharp, shrinking averages. */
    fun fit(src: IntArray, sw: Int, sh: Int, dw: Int, dh: Int): IntArray {
        val dst = IntArray(dw * dh)
        if (dw >= sw && dh >= sh) nearest(src, sw, sh, dst, dw, dh) else box(src, sw, sh, dst, dw, dh)
        return dst
    }

    /** Samples each target pixel's centre, so power-of-two resizes round trip exactly. */
    fun nearest(src: IntArray, sw: Int, sh: Int, dst: IntArray, dw: Int, dh: Int) {
        for (y in 0 until dh) {
            val row = ((2L * y + 1) * sh / (2L * dh)).toInt() * sw
            for (x in 0 until dw) {
                dst[y * dw + x] = src[row + ((2L * x + 1) * sw / (2L * dw)).toInt()]
            }
        }
    }

    /**
     * Averages the source pixels under each target pixel. Colour is weighted by alpha, so
     * transparent pixels don't darken the edges of what they surround.
     */
    fun box(src: IntArray, sw: Int, sh: Int, dst: IntArray, dw: Int, dh: Int) {
        for (y in 0 until dh) {
            val y0 = (y.toLong() * sh / dh).toInt()
            val y1 = maxOf(y0 + 1, ((y + 1L) * sh / dh).toInt())
            for (x in 0 until dw) {
                val x0 = (x.toLong() * sw / dw).toInt()
                val x1 = maxOf(x0 + 1, ((x + 1L) * sw / dw).toInt())
                var a = 0L
                var r = 0L
                var g = 0L
                var b = 0L
                for (sy in y0 until y1) {
                    for (sx in x0 until x1) {
                        val c = src[sy * sw + sx]
                        val ca = (c ushr 24).toLong()
                        a += ca
                        r += (c shr 16 and 0xFF) * ca
                        g += (c shr 8 and 0xFF) * ca
                        b += (c and 0xFF) * ca
                    }
                }

                val count = (y1 - y0) * (x1 - x0)
                dst[y * dw + x] = if (a == 0L) {
                    0
                } else {
                    ((a / count).toInt() shl 24) or ((r / a).toInt() shl 16) or ((g / a).toInt() shl 8) or (b / a).toInt()
                }
            }
        }
    }
}
