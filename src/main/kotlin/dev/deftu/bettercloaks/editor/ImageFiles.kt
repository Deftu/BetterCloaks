package dev.deftu.bettercloaks.editor

import dev.deftu.bettercloaks.core.editor.CapeDocument
import dev.deftu.bettercloaks.core.editor.ExifOrientation
import dev.deftu.bettercloaks.core.editor.GifDecoder
import dev.deftu.bettercloaks.core.editor.ImportedImage
import dev.deftu.bettercloaks.core.source.ImagePixels
import org.polyfrost.compose.render.PolyBitmap
import org.polyfrost.oneconfig.api.ui.v1.api.TinyFdApi
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.util.Locale
import javax.imageio.ImageIO
import javax.imageio.ImageReader
import javax.imageio.metadata.IIOMetadataNode
import javax.imageio.stream.ImageInputStream

/** File dialogs and image reading. Every call blocks: use a worker thread. */
object ImageFiles {
    private const val MAX_SIDE = 4096
    private const val MAX_PIXELS = 1 shl 24
    private const val DEFAULT_NAME = "cape.png"
    private const val EXTENSION = ".png"
    private val PNG = arrayOf("*.png")
    private val IMAGES = arrayOf("*.png", "*.jpg", "*.jpeg", "*.gif", "*.webp", "*.bmp", "*.tif", "*.tiff", "*.ico")

    init {
        // Java reads the rest by itself.
        PolyBitmap.registerImageReaders()
    }

    fun chooseOpen(title: String, filter: String): Path? =
        TinyFdApi.getInstance().openFileSelector(title, null, IMAGES, filter)

    fun chooseSave(title: String, filter: String): Path? {
        val path = TinyFdApi.getInstance().openSaveSelector(title, DEFAULT_NAME, PNG, filter) ?: return null
        val name = path.fileName?.toString() ?: return path
        if (name.endsWith(EXTENSION, ignoreCase = true)) return path
        // The dialog only asked about replacing the name as typed.
        var target = path.resolveSibling(name + EXTENSION)
        var number = 1
        while (Files.exists(target)) target = path.resolveSibling("$name (${number++})$EXTENSION")
        return target
    }

    /** Null when the file can't be read as an image, or is too big to edit. */
    fun read(path: Path): ImportedImage? = try {
        Files.newInputStream(path).use { stream -> ImageIO.createImageInputStream(stream)?.use(::decode) }
    } catch (_: IOException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    } catch (_: IndexOutOfBoundsException) {
        null // Java's GIF reader runs off the end of some damaged files.
    }

    private fun decode(input: ImageInputStream): ImportedImage? {
        val readers = ImageIO.getImageReaders(input)
        if (!readers.hasNext()) return null
        val reader = readers.next()
        try {
            reader.input = input
            val format = reader.formatName.lowercase(Locale.ROOT)
            // An icon file holds the same picture at several sizes.
            val index = if (format == "ico") (0 until reader.getNumImages(true)).maxBy(reader::getWidth) else 0
            val width = reader.getWidth(index)
            val height = reader.getHeight(index)
            // An exported animation is a strip of frames, far taller than any picture.
            if (height > MAX_SIDE && !CapeDocument.isCapeLayout(width, height)) return null
            if (width !in 1..MAX_SIDE || height < 1 || width.toLong() * height > MAX_PIXELS) return null
            if (format == "gif") return GifDecoder.decode(reader, MAX_PIXELS)
            val argb = ImagePixels.argb(reader.read(index))
            val orientation = if (format == "jpeg") orientation(reader) else ExifOrientation.AS_STORED
            return if (orientation == ExifOrientation.AS_STORED) ImportedImage(width, height, listOf(argb)) else ExifOrientation.apply(orientation, width, height, argb)
        } finally {
            reader.dispose()
        }
    }

    private fun orientation(reader: ImageReader): Int {
        val markers = (reader.getImageMetadata(0).getAsTree("javax_imageio_jpeg_image_1.0") as? IIOMetadataNode)?.getElementsByTagName("unknown") ?: return ExifOrientation.AS_STORED
        return (0 until markers.length).asSequence()
            .mapNotNull { (markers.item(it) as? IIOMetadataNode)?.userObject as? ByteArray }
            .map(ExifOrientation::read)
            .firstOrNull { it != ExifOrientation.AS_STORED } ?: ExifOrientation.AS_STORED
    }
}
