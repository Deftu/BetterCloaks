package dev.deftu.bettercloaks.core.editor

import dev.deftu.bettercloaks.core.source.CapeImage
import org.w3c.dom.Node
import java.awt.AlphaComposite
import java.awt.image.BufferedImage
import javax.imageio.ImageReader
import kotlin.math.abs

/** Plays a GIF through and keeps evenly timed frames, as every frame of a cape shows for the same time. */
object GifDecoder {
    private const val MAX_SIDE = 1024
    private const val MAX_TOTAL_PIXELS = 1L shl 25
    private const val MAX_TIMING_ERROR = 0.34f
    private const val MILLIS_PER_DELAY = 10

    // Browsers show frames that ask for less than this for 100 ms.
    private const val MIN_DELAY = 2
    private const val DEFAULT_DELAY = 10
    private const val STREAM_FORMAT = "javax_imageio_gif_stream_1.0"
    private const val FRAME_FORMAT = "javax_imageio_gif_image_1.0"

    /** Null when the canvas has more than [maxPixels]. */
    fun decode(reader: ImageReader, maxPixels: Int): ImportedImage? {
        val screen = reader.streamMetadata?.getAsTree(STREAM_FORMAT)?.child("LogicalScreenDescriptor")
        val width = screen?.int("logicalScreenWidth")?.takeIf { it > 0 } ?: reader.getWidth(0)
        val height = screen?.int("logicalScreenHeight")?.takeIf { it > 0 } ?: reader.getHeight(0)
        if (width.toLong() * height > maxPixels) return null

        val frames = List(reader.getNumImages(true)) { reader.getImageMetadata(it).getAsTree(FRAME_FORMAT) }
        val delays = IntArray(frames.size) { index ->
            val delay = frames[index].child("GraphicControlExtension")?.int("delayTime") ?: 0
            if (delay < MIN_DELAY) DEFAULT_DELAY else delay
        }
        val wanted = evenly(delays, CapeImage.MAX_FRAMES)
        var shrink = maxOf(1.0, maxOf(width, height).toDouble() / MAX_SIDE)
        while (width / shrink * (height / shrink) * wanted.size > MAX_TOTAL_PIXELS) shrink *= 2
        val outWidth = maxOf(1, (width / shrink).toInt())
        val outHeight = maxOf(1, (height / shrink).toInt())
        val kept = arrayOfNulls<IntArray>(frames.size)
        val canvas = BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB)
        val graphics = canvas.createGraphics()
        for ((index, frame) in frames.withIndex()) {
            val image = reader.read(index)
            val at = frame.child("ImageDescriptor")
            val x = at?.int("imageLeftPosition") ?: 0
            val y = at?.int("imageTopPosition") ?: 0
            val disposal = frame.child("GraphicControlExtension")?.text("disposalMethod")
            val before = if (disposal == "restoreToPrevious") canvas.getRGB(0, 0, width, height, null, 0, width) else null
            graphics.drawImage(image, x, y, null)
            if (index in wanted) kept[index] = scaled(canvas, outWidth, outHeight)
            if (before != null) canvas.setRGB(0, 0, width, height, before, 0, width)
            if (disposal == "restoreToBackgroundColor") {
                graphics.composite = AlphaComposite.Clear
                graphics.fillRect(x, y, image.width, image.height)
                graphics.composite = AlphaComposite.SrcOver
            }
        }

        graphics.dispose()
        val millis = delays.sum().toLong() * MILLIS_PER_DELAY / wanted.size
        return ImportedImage(outWidth, outHeight, wanted.map { requireNotNull(kept[it]) }, millis.toInt())
    }

    /**
     * The frame to show in each of up to [limit] equal slices of the animation. Frames that stay longer take more
     * slices, and none is lost while there are no more frames than slices.
     */
    internal fun evenly(delays: IntArray, limit: Int): IntArray {
        if (delays.size > limit) return sampled(delays, limit)
        // The longest slice that keeps the timing close, so a GIF with near-equal delays keeps its own frames.
        val shortest = delays.min()
        var slice = (shortest downTo 1).first { length -> delays.all { abs(slices(it, length) * length - it) <= it * MAX_TIMING_ERROR } }
        while (delays.sumOf { slices(it, slice) } > limit) slice++
        return delays.indices.flatMap { frame -> List(slices(delays[frame], slice)) { frame } }.toIntArray()
    }

    private fun slices(delay: Int, slice: Int) = maxOf(1, (delay + slice / 2) / slice)

    private fun sampled(delays: IntArray, count: Int): IntArray {
        val total = delays.sum().toLong()
        var frame = 0
        var end = delays[0].toLong()
        return IntArray(count) { slice ->
            val time = (2L * slice + 1) * total
            while (end * 2 * count <= time && frame < delays.size - 1) end += delays[++frame]
            frame
        }
    }

    private fun scaled(canvas: BufferedImage, width: Int, height: Int): IntArray {
        val pixels = canvas.getRGB(0, 0, canvas.width, canvas.height, null, 0, canvas.width)
        if (width == canvas.width) return pixels
        return IntArray(width * height).also { PixelScaling.box(pixels, canvas.width, canvas.height, it, width, height) }
    }

    private fun Node.child(name: String): Node? {
        var node = firstChild
        while (node != null && node.nodeName != name) node = node.nextSibling
        return node
    }

    private fun Node.text(name: String): String? = attributes?.getNamedItem(name)?.nodeValue

    private fun Node.int(name: String): Int? = text(name)?.toIntOrNull()
}
