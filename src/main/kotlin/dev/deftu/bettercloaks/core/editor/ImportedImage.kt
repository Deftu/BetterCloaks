package dev.deftu.bettercloaks.core.editor

/** A decoded image as row-major ARGB, one array per animation frame. [frameMillis] is null when the file has no timing of its own. */
class ImportedImage(val width: Int, val height: Int, val frames: List<IntArray>, val frameMillis: Int? = null) {
    init {
        require(width > 0 && height > 0 && frames.isNotEmpty() && frames.all { it.size == width * height }) { "Not an image: ${width}x$height" }
    }

    val animated get() = frames.size > 1

    /** Whether this has the shape of a cape texture, or of a strip of them. */
    val canBeTexture get() = if (animated) height * 2 == width else isTexture(width, height)

    /** Plenty of pictures have that shape too, but only a texture leaves its unused corner empty. */
    val looksLikeTexture get() = canBeTexture && frames.first()[width * (width / 2) - 1] ushr ALPHA_SHIFT == 0

    /** How many frames [asTexture] has. */
    val textureFrames get() = if (animated) frames.size else height / (width / 2)

    /** This image as cape textures, with a vertical strip split into its frames. */
    fun asTexture(): ImportedImage {
        val frameHeight = width / 2
        if (height == frameHeight) return this
        val size = width * frameHeight
        val strip = frames.first()
        return ImportedImage(width, frameHeight, List(height / frameHeight) { strip.copyOfRange(it * size, (it + 1) * size) }, frameMillis)
    }

    companion object {
        private const val ALPHA_SHIFT = 24

        /** Whether an image of this size can be a cape texture: 2:1, or a vertical strip of 2:1 frames. */
        fun isTexture(width: Int, height: Int): Boolean =
            width >= 2 && width % 2 == 0 && height >= width / 2 && height % (width / 2) == 0
    }
}
