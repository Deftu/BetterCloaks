package dev.deftu.bettercloaks.editor

import dev.deftu.bettercloaks.core.editor.ExifOrientation
import dev.deftu.bettercloaks.core.editor.GifDecoder
import dev.deftu.bettercloaks.core.editor.ImportedImage
import dev.deftu.bettercloaks.core.local.LocalCape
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
    private const val MAX_GIF_PIXELS = 1 shl 24

    // Reading goes through every pixel of the file even when it keeps only some.
    private const val MAX_FILE_PIXELS = 1L shl 28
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
            if (width < 1 || height < 1 || width.toLong() * height > MAX_FILE_PIXELS) return null
            if (format == "gif") return GifDecoder.decode(reader, MAX_GIF_PIXELS)
            val step = step(width, height) ?: return null
            val image = reader.read(index, reader.defaultReadParam.apply { setSourceSubsampling(step, step, 0, 0) })
            val argb = ImagePixels.argb(image)
            val orientation = if (format == "jpeg") orientation(reader) else ExifOrientation.AS_STORED
            if (orientation == ExifOrientation.AS_STORED) return ImportedImage(image.width, image.height, listOf(argb))
            return ExifOrientation.apply(orientation, image.width, image.height, argb)
        } finally {
            reader.dispose()
        }
    }

    /** Reads every how many-th pixel of a huge image. Null for a strip that would lose its frame size that way. */
    private fun step(width: Int, height: Int): Int? {
        var step = 1
        while ((width / step).toLong() * (height / step) > LocalCape.MAX_PIXELS) step *= 2
        return step.takeIf { !ImportedImage.isTexture(width, height) || width / 2 % step == 0 }
    }

    private fun orientation(reader: ImageReader): Int {
        val markers = (reader.getImageMetadata(0).getAsTree("javax_imageio_jpeg_image_1.0") as? IIOMetadataNode)?.getElementsByTagName("unknown") ?: return ExifOrientation.AS_STORED
        return (0 until markers.length).asSequence()
            .mapNotNull { (markers.item(it) as? IIOMetadataNode)?.userObject as? ByteArray }
            .map(ExifOrientation::read)
            .firstOrNull { it != ExifOrientation.AS_STORED } ?: ExifOrientation.AS_STORED
    }
}
