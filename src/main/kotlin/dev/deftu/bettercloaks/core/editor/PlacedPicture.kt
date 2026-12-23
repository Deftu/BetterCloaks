package dev.deftu.bettercloaks.core.editor

import kotlin.math.roundToInt

/** An image fitted into the middle of [face], with [background] around it unless that's null. */
internal class PlacedPicture(private val image: ImportedImage, face: PixelRect, private val background: Int?) {
    private val fitted = centred(image, face)

    /** The pixels it covers. */
    val area = if (background == null) fitted else face

    /** The pixels of [area] for one frame of the image. */
    fun pixels(frame: Int): IntArray {
        val picture = PixelScaling.fit(image.frames[frame], image.width, image.height, fitted.width, fitted.height)
        if (background == null) return picture
        val filled = IntArray(area.width * area.height) { background }
        for (y in 0 until fitted.height) {
            val row = (fitted.y - area.y + y) * area.width + fitted.x - area.x
            for (x in 0 until fitted.width) {
                val colour = picture[y * fitted.width + x]
                if (colour ushr ALPHA_SHIFT != 0) filled[row + x] = colour
            }
        }

        return filled
    }

    companion object {
        private const val ALPHA_SHIFT = 24

        fun centred(image: ImportedImage, face: PixelRect): PixelRect {
            val scale = minOf(face.width.toDouble() / image.width, face.height.toDouble() / image.height)
            val width = (image.width * scale).roundToInt().coerceIn(1, face.width)
            val height = (image.height * scale).roundToInt().coerceIn(1, face.height)
            return PixelRect(face.x + (face.width - width) / 2, face.y + (face.height - height) / 2, width, height)
        }
    }
}
