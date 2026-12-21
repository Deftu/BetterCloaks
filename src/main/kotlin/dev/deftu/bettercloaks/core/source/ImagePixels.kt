package dev.deftu.bettercloaks.core.source

import java.awt.color.ColorSpace
import java.awt.image.BufferedImage
import java.awt.image.IndexColorModel

object ImagePixels {
    private const val OPAQUE = 0xFF
    private const val ALPHA_SHIFT = 24
    private const val GREY = 0x010101

    /** The image as row-major ARGB. Java's own `getRGB` takes grey images for linear light and brightens them. */
    fun argb(image: BufferedImage): IntArray {
        val width = image.width
        val height = image.height
        val model = image.colorModel
        if (model is IndexColorModel || model.colorSpace.type != ColorSpace.TYPE_GRAY) return image.getRGB(0, 0, width, height, null, 0, width)

        val raster = image.raster
        val grey = raster.getSamples(0, 0, width, height, 0, null as IntArray?)
        val alpha = if (model.hasAlpha()) raster.getSamples(0, 0, width, height, 1, null as IntArray?) else null
        val max = (1L shl model.getComponentSize(0)) - 1
        return IntArray(grey.size) { i ->
            val a = if (alpha == null) OPAQUE else (alpha[i] * OPAQUE.toLong() / max).toInt()
            (a shl ALPHA_SHIFT) or (grey[i] * OPAQUE.toLong() / max).toInt() * GREY
        }
    }
}
