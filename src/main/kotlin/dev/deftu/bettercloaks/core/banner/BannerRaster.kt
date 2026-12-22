package dev.deftu.bettercloaks.core.banner

/** Draws banner capes to match OptiFine's `showBanner` renders, so patterns are flat colours without vanilla's cloth shading. */
object BannerRaster {
    const val WIDTH = 92
    const val HEIGHT = 44
    const val FRONT_X = 2
    const val FRONT_Y = 2
    const val FRONT_WIDTH = 20
    const val FRONT_HEIGHT = 32

    private const val NATIVE_TEXTURE_WIDTH = 128
    private const val MIN_TEXTURE_WIDTH = 64
    private const val CAPE_LAST_ROW = 33
    private const val CAPE_COLUMNS = 44
    private const val BACK_X = 22
    private const val BACK_END = 42
    private const val FLAG_STEP = BannerMask.HEIGHT - FRONT_HEIGHT
    private const val MIDDLE_OFFSET = FLAG_STEP / 2
    private const val OPAQUE = 0xFF000000.toInt()
    private const val CHANNEL = 0xFF
    private const val CHANNEL_MAX = 255
    private const val ROUND = 127
    private const val HALF = 0.5f
    private const val ALPHA = 24
    private const val RED = 16
    private const val GREEN = 8
    private const val BLUE = 0

    // OptiFine draws a transparent base on black.
    private const val TRANSPARENT_BASE = OPAQUE

    // Each fill gradient as (row where it starts, rows it spans), fitted to OptiFine's renders.
    // They match to within 4 colour levels.
    private const val CAPE_START = 0.364f
    private const val CAPE_SPAN = 33.543f
    private const val WING_START = 2.218f
    private const val WING_SPAN = 44.110f
    private const val SIDE_START = 5.082f
    private const val SIDE_SPAN = 38.897f

    // Elytra cells, in 46×22 units like the vanilla elytra texture.
    private const val WING_TOP_X = 31
    private const val WING_TOP_END = 33
    private const val WING_INNER_TOP_X = 32
    private const val WING_UNDER_X = 34
    private const val WING_UNDER_END = 39
    private const val WING_FIRST_ROW = 2
    private const val WING_FLAG_COLUMN = 36
    private const val WING_FLAG_Y = 4
    private const val SIDE_COLUMN = 22
    private const val SIDE_FIRST_ROW = 11
    private const val SIDE_LAST_ROW = 21
    private val WING_FROM = intArrayOf(34, 34, 35, 35, 35, 35, 35, 35, 35, 36, 36, 36, 36, 36, 37, 37, 37, 38, 38, 39)
    private val WING_TO = intArrayOf(41, 42, 43, 43, 43, 44, 44, 44, 44, 45, 45, 45, 45, 45, 45, 45, 45, 45, 45, 45)

    /** Renders [design] for a cape texture [textureWidth] wide: ARGB, `textureWidth × textureWidth / 2`, alpha 0 outside the banner cape. */
    fun render(design: BannerDesign, masks: (BannerPattern) -> ByteArray?, textureWidth: Int): IntArray {
        val flag = IntArray(BannerMask.SIZE)
        val cape = IntArray(WIDTH * HEIGHT)
        val out = IntArray(textureWidth * (textureWidth / 2))
        drawFlag(design.code, masks, flag)
        drawCape(flag, design.valign, design.top, design.bottom, cape)
        scale(cape, textureWidth, out)
        return out
    }

    /**
     * Layers [code] into the 20×40 [out]. A layer whose pattern [masks] has no mask for is left
     * out, as is [BannerPattern.EMPTY]; [BannerPattern.FIELD] needs no mask.
     */
    fun drawFlag(code: BannerCode, masks: (BannerPattern) -> ByteArray?, out: IntArray) {
        out.fill(code.base?.argb ?: TRANSPARENT_BASE)
        for (layer in code.layers) {
            if (layer.isEmpty) continue
            val colour = layer.colour.argb
            if (layer.pattern == BannerPattern.FIELD) {
                out.fill(colour)
                continue
            }

            val mask = masks(layer.pattern) ?: continue
            for (i in 0 until BannerMask.SIZE) {
                val a = mask[i].toInt() and CHANNEL
                if (a != 0) out[i] = blend(colour, out[i], a)
            }
        }
    }

    /** Lays the [flag] out on the [WIDTH]×[HEIGHT] [out] with RGB fill colours [top] and [bottom]. */
    fun drawCape(flag: IntArray, valign: BannerVAlign, top: Int, bottom: Int, out: IntArray) {
        out.fill(0)
        val bottomFace = ramp(top, bottom, CAPE_START, CAPE_SPAN, CAPE_LAST_ROW)
        for (y in 0 until FRONT_Y) {
            val topFace = ramp(top, bottom, CAPE_START, CAPE_SPAN, y)
            for (x in FRONT_X until BACK_X) out[y * WIDTH + x] = topFace
            for (x in BACK_X until BACK_END) out[y * WIDTH + x] = bottomFace
        }

        for (y in FRONT_Y..CAPE_LAST_ROW) {
            val fill = ramp(top, bottom, CAPE_START, CAPE_SPAN, y)
            val flagRow = flagRow(y - FRONT_Y, valign) * BannerMask.WIDTH - FRONT_X
            for (x in 0 until CAPE_COLUMNS) {
                out[y * WIDTH + x] = if (x >= FRONT_X && x < FRONT_X + FRONT_WIDTH) flag[flagRow + x] else fill
            }
        }

        val topFill = OPAQUE or top
        cells(out, WING_TOP_X, WING_TOP_END, 0, topFill)
        cells(out, WING_UNDER_X, WING_UNDER_END, 0, bottomFace)
        cells(out, WING_INNER_TOP_X, WING_TOP_END, 1, topFill)
        for (row in WING_FROM.indices) {
            for (y in (WING_FIRST_ROW + row) * 2 until (WING_FIRST_ROW + row + 1) * 2) {
                val fill = ramp(top, bottom, WING_START, WING_SPAN, y)
                for (x in WING_FROM[row] * 2 until (WING_TO[row] + 1) * 2) {
                    out[y * WIDTH + x] = if (x >= WING_FLAG_COLUMN * 2) {
                        flag[(y - WING_FLAG_Y) * BannerMask.WIDTH + x - WING_FLAG_COLUMN * 2]
                    } else {
                        fill
                    }
                }
            }
        }

        for (y in SIDE_FIRST_ROW * 2 until (SIDE_LAST_ROW + 1) * 2) {
            val fill = ramp(top, bottom, SIDE_START, SIDE_SPAN, y)
            out[y * WIDTH + SIDE_COLUMN * 2] = fill
            out[y * WIDTH + SIDE_COLUMN * 2 + 1] = fill
        }
    }

    /** The flag row shown on row [frontRow] of the cape front. */
    fun flagRow(frontRow: Int, valign: BannerVAlign): Int = when (valign) {
        BannerVAlign.SCALE -> (frontRow * BannerMask.HEIGHT + FRONT_HEIGHT / 2) / FRONT_HEIGHT
        BannerVAlign.TOP -> frontRow
        BannerVAlign.MIDDLE -> frontRow + MIDDLE_OFFSET
        BannerVAlign.BOTTOM -> frontRow + FLAG_STEP
    }

    /**
     * Fits the [cape] onto [out], a texture [textureWidth] wide and half as tall. 128 wide is the
     * render's own scale; wider textures repeat pixels, 64 averages each 2×2 block.
     */
    fun scale(cape: IntArray, textureWidth: Int, out: IntArray) {
        require(textureWidth >= NATIVE_TEXTURE_WIDTH || textureWidth == MIN_TEXTURE_WIDTH) { "unsupported width $textureWidth" }
        val textureHeight = textureWidth / 2
        out.fill(0)
        if (textureWidth >= NATIVE_TEXTURE_WIDTH) {
            for (ty in 0 until textureHeight) {
                val sy = ty * NATIVE_TEXTURE_WIDTH / textureWidth
                if (sy >= HEIGHT) break
                for (tx in 0 until textureWidth) {
                    val sx = tx * NATIVE_TEXTURE_WIDTH / textureWidth
                    if (sx >= WIDTH) break
                    out[ty * textureWidth + tx] = cape[sy * WIDTH + sx]
                }
            }
            return
        }

        for (ty in 0 until HEIGHT / 2) {
            for (tx in 0 until WIDTH / 2) {
                val i = ty * 2 * WIDTH + tx * 2
                out[ty * textureWidth + tx] = average(cape[i], cape[i + 1], cape[i + WIDTH], cape[i + WIDTH + 1])
            }
        }
    }

    private fun cells(out: IntArray, from: Int, to: Int, row: Int, colour: Int) {
        for (y in row * 2 until row * 2 + 2) {
            for (x in from * 2 until (to + 1) * 2) out[y * WIDTH + x] = colour
        }
    }

    private fun ramp(top: Int, bottom: Int, start: Float, span: Float, y: Int): Int {
        val t = ((y - start) / span).coerceIn(0f, 1f)
        return OPAQUE or (lerp(top, bottom, t, RED) shl RED) or (lerp(top, bottom, t, GREEN) shl GREEN) or lerp(top, bottom, t, BLUE)
    }

    private fun lerp(from: Int, to: Int, t: Float, shift: Int): Int {
        val a = from shr shift and CHANNEL
        val b = to shr shift and CHANNEL
        return (a + (b - a) * t + HALF).toInt()
    }

    private fun blend(over: Int, under: Int, alpha: Int): Int =
        OPAQUE or (mix(over, under, alpha, RED) shl RED) or (mix(over, under, alpha, GREEN) shl GREEN) or mix(over, under, alpha, BLUE)

    private fun mix(over: Int, under: Int, alpha: Int, shift: Int): Int =
        ((over shr shift and CHANNEL) * alpha + (under shr shift and CHANNEL) * (CHANNEL_MAX - alpha) + ROUND) / CHANNEL_MAX

    private fun average(a: Int, b: Int, c: Int, d: Int): Int {
        if (a ushr ALPHA == 0) return 0
        return OPAQUE or (mean(a, b, c, d, RED) shl RED) or (mean(a, b, c, d, GREEN) shl GREEN) or mean(a, b, c, d, BLUE)
    }

    private fun mean(a: Int, b: Int, c: Int, d: Int, shift: Int): Int =
        ((a shr shift and CHANNEL) + (b shr shift and CHANNEL) + (c shr shift and CHANNEL) + (d shr shift and CHANNEL) + 2) / 4
}
