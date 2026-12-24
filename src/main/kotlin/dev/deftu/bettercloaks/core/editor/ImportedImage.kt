package dev.deftu.bettercloaks.core.editor

import dev.deftu.bettercloaks.core.source.CapeImages
import kotlin.math.abs

/** A decoded image as row-major ARGB, one array per animation frame. [frameMillis] is null when the file has no timing of its own. */
class ImportedImage(val width: Int, val height: Int, val frames: List<IntArray>, val frameMillis: Int? = null) {
    init {
        require(width > 0 && height > 0 && frames.isNotEmpty() && frames.all { it.size == width * height }) { "Not an image: ${width}x$height" }
    }

    val animated get() = frames.size > 1

    // LabyMod and older OptiFine capes leave out the part of the texture that nothing uses. 0 for any other shape.
    private val cropScale = CapeImages.cropScale(width, height)

    /** Whether this has the shape of a cape texture, of a strip of them, or of only the used part of one. */
    val canBeTexture get() = cropScale > 0 || if (animated) height * 2 == width else isTexture(width, height)

    /**
     * Plenty of pictures have those shapes too, but only a texture leaves its unused corner empty. The used part has no such
     * corner, but its size is a power of two times the smallest one, unlike a scanned page.
     */
    val looksLikeTexture get() = if (cropScale > 0) {
        cropScale.countOneBits() == 1
    } else {
        canBeTexture && frames.first()[width * (width / 2) - 1] ushr ALPHA_SHIFT == 0
    }

    /** How many frames [asTexture] has. */
    val textureFrames get() = if (animated || cropScale > 0) frames.size else height / (width / 2)

    /** How wide [asTexture] is. */
    val textureWidth get() = if (cropScale > 0) CapeImages.uncroppedWidth(cropScale) else width

    /** The colour all round the edge of the first frame, or null when there's more than one, or none. */
    val borderColour: Int? by lazy(LazyThreadSafetyMode.NONE) {
        val pixels = frames.first()
        val ring = (0 until width).flatMap { listOf(pixels[it], pixels[(height - 1) * width + it]) } +
            (0 until height).flatMap { listOf(pixels[it * width], pixels[it * width + width - 1]) }
        // The second round leaves out what the first found to stand out, such as something reaching over the edge.
        val rough = average(ring)
        val alike = ring.filter { similar(it, rough) }
        if (alike.size < ring.size * ALIKE) null else average(alike)
    }

    /** This image as cape textures, with a vertical strip split into its frames. */
    fun asTexture(): ImportedImage {
        if (cropScale > 0) {
            val full = frames.map { CapeImages.uncrop(width, it, cropScale, width / cropScale, height / cropScale) }
            return ImportedImage(textureWidth, textureWidth / 2, full, frameMillis)
        }

        val frameHeight = width / 2
        if (height == frameHeight) return this
        val size = width * frameHeight
        val strip = frames.first()
        return ImportedImage(width, frameHeight, List(height / frameHeight) { strip.copyOfRange(it * size, (it + 1) * size) }, frameMillis)
    }

    companion object {
        private const val ALPHA_SHIFT = 24
        private const val OPAQUE = 0xFF
        private const val CHANNEL = 0xFF

        /** The share of the edge that has to have the same colour, and how far a channel may be off. */
        private const val ALIKE = 0.8f
        private const val TOLERANCE = 48
        private val COLOUR_SHIFTS = intArrayOf(16, 8, 0)

        private fun average(pixels: List<Int>): Int =
            COLOUR_SHIFTS.fold(OPAQUE shl ALPHA_SHIFT) { colour, shift -> colour or (pixels.sumOf { it ushr shift and CHANNEL } / pixels.size.coerceAtLeast(1) shl shift) }

        private fun similar(pixel: Int, colour: Int): Boolean =
            pixel ushr ALPHA_SHIFT == OPAQUE && COLOUR_SHIFTS.all { abs((pixel ushr it and CHANNEL) - (colour ushr it and CHANNEL)) <= TOLERANCE }

        /** Whether an image of this size can be a cape texture: 2:1, or a vertical strip of 2:1 frames. */
        fun isTexture(width: Int, height: Int): Boolean =
            width >= 2 && width % 2 == 0 && height >= width / 2 && height % (width / 2) == 0
    }
}
