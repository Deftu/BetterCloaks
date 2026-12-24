package dev.deftu.bettercloaks.core.source

import dev.deftu.bettercloaks.core.source.CapeImage.Companion.MAX_FRAMES
import dev.deftu.bettercloaks.core.source.CapeImage.Companion.MAX_WIDTH
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.IOException
import javax.imageio.ImageIO

object CapeImages {
    /** Other players' animated capes add up, so they get fewer pixels than your own. */
    const val MAX_DOWNLOADED_PIXELS = 1 shl 23
    private const val MAX_SOURCE_WIDTH = 4096
    private const val BASE_WIDTH = 64
    private const val BASE_HEIGHT = 32
    private const val CROP_WIDTH = 22
    private const val CROP_HEIGHT = 17
    private const val WINGED_CROP_WIDTH = 46
    private const val WINGED_CROP_HEIGHT = 22
    private val PNG_SIGNATURE = byteArrayOf(-119, 80, 78, 71, 13, 10, 26, 10)
    private const val IHDR_END = 24

    fun decode(png: ByteArray, cropped: Boolean = false, maxPixels: Int = MAX_DOWNLOADED_PIXELS): CapeImage? {
        // Read the size from the header first so a huge image is rejected before it's decoded.
        if (png.size < IHDR_END || !png.copyOfRange(0, PNG_SIGNATURE.size).contentEquals(PNG_SIGNATURE)) return null
        val width = readInt(png, 16)
        val height = readInt(png, 20)
        if (width !in 1..MAX_SOURCE_WIDTH || height < 1) return null

        // HD animated strips run to 1024x17920. Skipping pixels while decoding keeps them small.
        var step = 1
        // A cropped cape only lines up at whole multiples of its size, so uncrop shrinks it instead.
        if (!cropped) while (width / step > MAX_WIDTH || width / step > BASE_WIDTH && pixels(width, height, step) > maxPixels) step *= 2
        if (pixels(width, height, step) > maxPixels) return null

        val image = read(png, step) ?: return null
        val argb = ImagePixels.argb(image)
        return if (cropped) uncrop(image.width, image.height, argb) else normalize(image.width, image.height, argb)
    }

    /**
     * Places an image of only the cape area (22×17 per scale step) on a full cape texture of the same scale.
     * Some LabyMod capes carry a few extra rows or columns, which are dropped.
     */
    fun uncrop(width: Int, height: Int, argb: IntArray): CapeImage? {
        val scale = minOf(width / CROP_WIDTH, height / CROP_HEIGHT)
        if (scale < 1 || argb.size != width * height) return null

        val canvasWidth = uncroppedWidth(scale)
        return CapeImage(canvasWidth, canvasWidth / 2, listOf(uncrop(width, argb, scale)))
    }

    /** The pixels of the top left [columns] × [rows], each [scale] wide, on a full texture [uncroppedWidth] wide. */
    fun uncrop(width: Int, argb: IntArray, scale: Int, columns: Int = CROP_WIDTH, rows: Int = CROP_HEIGHT): IntArray {
        val canvasWidth = uncroppedWidth(scale)
        val shown = canvasWidth / BASE_WIDTH
        val canvas = IntArray(canvasWidth * BASE_HEIGHT * shown)
        for (y in 0 until rows * shown) {
            for (x in 0 until columns * shown) canvas[y * canvasWidth + x] = argb[y * scale / shown * width + x * scale / shown]
        }

        return canvas
    }

    fun uncroppedWidth(scale: Int): Int = minOf(BASE_WIDTH * scale, MAX_WIDTH)

    /**
     * How many times its smallest size an image is that holds only the cape area (22×17), or that and the elytra (46×22).
     * 0 when it has another shape.
     */
    fun cropScale(width: Int, height: Int): Int =
        maxOf(scaleOf(width, height, CROP_WIDTH, CROP_HEIGHT), scaleOf(width, height, WINGED_CROP_WIDTH, WINGED_CROP_HEIGHT))

    private fun read(png: ByteArray, step: Int): BufferedImage? {
        val reader = ImageIO.getImageReadersByFormatName("png").next()
        return try {
            ImageIO.createImageInputStream(ByteArrayInputStream(png)).use { input ->
                // Without ignoreMetadata Java unpacks every text chunk, and a small file can hold gigabytes of them.
                reader.setInput(input, true, true)
                val param = reader.defaultReadParam
                if (step > 1) param.setSourceSubsampling(step, step, 0, 0)
                reader.read(0, param)
            }
        } catch (_: IOException) {
            null
        } finally {
            reader.dispose()
        }
    }

    /**
     * A strip of 2:1 frames stacked vertically is split into frames. Anything else is placed
     * top-left on the smallest 2:1 canvas of at least 64×32 that fits it, the way OptiFine
     * and MinecraftCapes lay out odd sizes such as 46×22.
     */
    fun normalize(width: Int, height: Int, argb: IntArray): CapeImage? {
        if (width !in 1..MAX_WIDTH || height < 1 || argb.size != width * height) return null

        val frameHeight = width / 2
        if (frameHeight > 0 && height > frameHeight && height % frameHeight == 0) {
            val count = height / frameHeight
            if (count > MAX_FRAMES) return null
            val size = width * frameHeight
            return CapeImage(width, frameHeight, List(count) { argb.copyOfRange(it * size, (it + 1) * size) })
        }

        var canvasWidth = BASE_WIDTH
        var canvasHeight = BASE_HEIGHT
        while (canvasWidth < width || canvasHeight < height) {
            canvasWidth *= 2
            canvasHeight *= 2
        }

        if (canvasWidth > MAX_WIDTH) return null
        if (canvasWidth == width && canvasHeight == height) return CapeImage(width, height, listOf(argb))

        val canvas = IntArray(canvasWidth * canvasHeight)
        for (y in 0 until height) {
            System.arraycopy(argb, y * width, canvas, y * canvasWidth, width)
        }

        return CapeImage(canvasWidth, canvasHeight, listOf(canvas))
    }

    private fun scaleOf(width: Int, height: Int, columns: Int, rows: Int): Int {
        val scale = width / columns
        return if (width == scale * columns && height == scale * rows) scale else 0
    }

    private fun pixels(width: Int, height: Int, step: Int): Long = width.toLong() / step * (height / step)

    private fun readInt(bytes: ByteArray, offset: Int): Int =
        (bytes[offset].toInt() and 0xFF shl 24) or
            (bytes[offset + 1].toInt() and 0xFF shl 16) or
            (bytes[offset + 2].toInt() and 0xFF shl 8) or
            (bytes[offset + 3].toInt() and 0xFF)
}
