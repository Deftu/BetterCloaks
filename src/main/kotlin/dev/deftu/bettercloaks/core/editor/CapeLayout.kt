package dev.deftu.bettercloaks.core.editor

/**
 * Where each cape face sits on a texture [width] pixels wide: the vanilla 64×32 layout scaled
 * by `width / 64`. Left and right are as seen from the front.
 */
class CapeLayout(val width: Int) {
    init {
        require(width >= BASE_WIDTH && width % BASE_WIDTH == 0) { "Unsupported cape width $width" }
    }

    val scale = width / BASE_WIDTH
    private val rects = Array(BASE.size) {
        val r = BASE[it]
        PixelRect(r.x * scale, r.y * scale, r.width * scale, r.height * scale)
    }

    /** Every face of the cape, without the elytra. */
    val cape = PixelRect(0, 0, CAPE_WIDTH * scale, CAPE_HEIGHT * scale)

    /** The outside of a wing, within the elytra. Both wings share it, and the right one is mirrored. */
    val wing = PixelRect(WING_OUTSIDE_X * scale, WING_DEPTH * scale, WING_WIDTH * scale, WING_HEIGHT * scale)

    fun rect(face: CapeFace): PixelRect = rects[face.ordinal]

    fun faceAt(x: Int, y: Int): CapeFace? {
        for (face in FACES) {
            if (rects[face.ordinal].contains(x, y)) return face
        }

        return null
    }

    /** Like [faceAt], but tells the elytra's own sides apart. -1 outside every face. */
    fun surfaceAt(x: Int, y: Int): Int {
        val face = faceAt(x, y) ?: return -1
        if (face != CapeFace.ELYTRA) return face.ordinal
        val rect = rects[face.ordinal]
        val across = (x - rect.x) / scale
        val side = if ((y - rect.y) / scale < WING_DEPTH) {
            if (across < WING_DEPTH + WING_WIDTH) 0 else 1
        } else {
            2 + WING_COLUMNS.count { across >= it }
        }
        return FACES.size + side
    }

    /** The pixel at the same row on the other side of [face], flipped left to right. */
    fun mirrorX(face: CapeFace, x: Int): Int {
        val r = rects[face.ordinal]
        return r.x + r.x + r.width - 1 - x
    }

    /**
     * The back pixel under a front pixel, or the reverse: the same spot on the cloth seen from the
     * other side. -1 for the edge faces.
     */
    fun oppositeX(face: CapeFace, x: Int): Int {
        val other = when (face) {
            CapeFace.FRONT -> rects[CapeFace.BACK.ordinal]
            CapeFace.BACK -> rects[CapeFace.FRONT.ordinal]
            else -> return -1
        }

        return other.x + other.width - 1 - (x - rects[face.ordinal].x)
    }

    fun opposite(face: CapeFace): CapeFace? = when (face) {
        CapeFace.FRONT -> CapeFace.BACK
        CapeFace.BACK -> CapeFace.FRONT
        else -> null
    }

    /** Pairs of texture indices: each edge pixel, then the front pixel it meets on the cape box. */
    internal fun edgeSources(): IntArray {
        val front = rects[CapeFace.FRONT.ordinal]
        var size = 0
        for (face in EDGES) size += rects[face.ordinal].width * rects[face.ordinal].height
        val pairs = IntArray(size * 2)
        var k = 0
        for (face in EDGES) {
            val r = rects[face.ordinal]
            for (y in r.y until r.y + r.height) {
                for (x in r.x until r.x + r.width) {
                    val sx = when (face) {
                        CapeFace.LEFT -> front.x
                        CapeFace.RIGHT -> front.x + front.width - 1
                        else -> front.x + x - r.x
                    }
                    val sy = when (face) {
                        CapeFace.TOP -> front.y
                        CapeFace.BOTTOM -> front.y + front.height - 1
                        else -> y
                    }
                    pairs[k++] = y * width + x
                    pairs[k++] = sy * width + sx
                }
            }
        }

        return pairs
    }

    private companion object {
        const val BASE_WIDTH = 64
        const val CAPE_WIDTH = 22
        const val CAPE_HEIGHT = 17
        const val WING_OUTSIDE_X = 36
        const val WING_WIDTH = 10
        const val WING_HEIGHT = 20
        const val WING_DEPTH = 2
        val WING_COLUMNS = intArrayOf(WING_DEPTH, WING_DEPTH + WING_WIDTH, WING_DEPTH * 2 + WING_WIDTH)
        val FACES = CapeFace.entries.toTypedArray()
        val EDGES = arrayOf(CapeFace.LEFT, CapeFace.RIGHT, CapeFace.TOP, CapeFace.BOTTOM)

        // The back is drawn right to left, so its pixel at x sits behind front pixel 22 - x.
        // The last rect is the elytra wing net (texOffs 22, 0; box 10 × 20 × 2).
        val BASE = arrayOf(
            PixelRect(1, 1, 10, 16),
            PixelRect(12, 1, 10, 16),
            PixelRect(0, 1, 1, 16),
            PixelRect(11, 1, 1, 16),
            PixelRect(1, 0, 10, 1),
            PixelRect(11, 0, 10, 1),
            PixelRect(22, 0, 24, 22),
        )
    }
}
