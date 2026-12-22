package dev.deftu.bettercloaks.core.editor

import java.nio.BufferUnderflowException
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** How a camera says a photo has to be turned: 1 for as stored, up to 8. */
object ExifOrientation {
    const val AS_STORED = 1
    private const val LAST = 8
    private const val FIRST_TURNED = 5
    private const val HEADER = "Exif\u0000\u0000"
    private const val LITTLE_ENDIAN: Short = 0x4949
    private const val TAG = 0x0112
    private const val ENTRY_SIZE = 12
    private const val VALUE_OFFSET = 8

    /** Reads it out of a JPEG's APP1 segment. */
    fun read(segment: ByteArray): Int {
        if (segment.size < HEADER.length || String(segment, 0, HEADER.length, Charsets.ISO_8859_1) != HEADER) return AS_STORED
        val tiff = ByteBuffer.wrap(segment, HEADER.length, segment.size - HEADER.length).slice()
        return try {
            if (tiff.getShort() == LITTLE_ENDIAN) tiff.order(ByteOrder.LITTLE_ENDIAN)
            val entries = tiff.getInt(4)
            val found = (0 until tiff.getShort(entries).toInt()).map { entries + 2 + it * ENTRY_SIZE }.firstOrNull { tiff.getShort(it).toInt() == TAG }
            found?.let { tiff.getShort(it + VALUE_OFFSET).toInt() }?.takeIf { it in AS_STORED..LAST } ?: AS_STORED
        } catch (_: IndexOutOfBoundsException) {
            AS_STORED
        } catch (_: BufferUnderflowException) {
            AS_STORED
        }
    }

    fun apply(orientation: Int, width: Int, height: Int, argb: IntArray): ImportedImage {
        val turned = orientation >= FIRST_TURNED
        val outWidth = if (turned) height else width
        val outHeight = if (turned) width else height
        val out = IntArray(argb.size)
        for (y in 0 until outHeight) {
            for (x in 0 until outWidth) {
                val across = if (turned) y else x
                val down = if (turned) x else y
                val sx = if (orientation in FLIPPED_X) width - 1 - across else across
                val sy = if (orientation in FLIPPED_Y) height - 1 - down else down
                out[y * outWidth + x] = argb[sy * width + sx]
            }
        }

        return ImportedImage(outWidth, outHeight, listOf(out))
    }

    private val FLIPPED_X = setOf(2, 3, 7, 8)
    private val FLIPPED_Y = setOf(3, 4, 6, 7)
}
