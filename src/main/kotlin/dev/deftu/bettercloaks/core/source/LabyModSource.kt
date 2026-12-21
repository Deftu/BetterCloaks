package dev.deftu.bettercloaks.core.source

import java.io.ByteArrayInputStream
import java.io.IOException
import java.nio.ByteBuffer
import javax.imageio.ImageIO
import kotlin.math.abs

object LabyModSource : CapeSource {
    override val id = "labymod"
    override val label = "LabyMod"

    // Must be the dashed UUID: the undashed form redirects to a path that always 404s.
    private const val CAPES = "https://dl.labymod.net/capes/"

    private const val IHDR_END = 24
    private const val WIDTH_OFFSET = 16
    private const val HEIGHT_OFFSET = 20
    private const val PLACEHOLDER_WIDTH = 352
    private const val PLACEHOLDER_HEIGHT = 272
    private const val TOLERANCE = 8
    private const val CHANNEL_MASK = 0xFF
    private const val CHANNEL_BITS = 8
    private const val ALPHA_SHIFT = 24

    /**
     * From late 2024 to mid 2025 LabyMod answered every UUID, even made-up ones, with its logo cape
     * instead of a 404. Real capes reuse that art, so it's matched on these pixels at its exact size.
     * Pixels survive re-encoding by Cloudflare, which bytes don't. Laid out as x, y, ARGB.
     */
    @Suppress("MagicNumber") // Pixel positions and colours sampled from the placeholder image.
    private val PLACEHOLDER = intArrayOf(
        0, 0, 0xFF305F81.toInt(),
        1, 0, 0xFF305F90.toInt(),
        2, 0, 0xFF305F90.toInt(),
        3, 0, 0xFF305F90.toInt(),
        136, 200, 0xFF00508A.toInt(),
        120, 136, 0xFFA8D7F5.toInt(),
        88, 232, 0xFF2973A9.toInt(),
        56, 200, 0xFF134D7C.toInt(),
        40, 152, 0xFF2A87C4.toInt(),
        344, 264, 0xFF09598A.toInt(),
        344, 40, 0xFF0C5E91.toInt(),
        280, 104, 0xFF258AC9.toInt(),
        264, 152, 0xFF3E9FDB.toInt(),
        248, 216, 0xFF268BC9.toInt(),
        248, 72, 0xFF278DCE.toInt(),
        232, 120, 0xFF41A7E6.toInt(),
    )

    override fun fetch(profile: CapeProfile, http: CapeHttp): CapeFetch? {
        val png = http.get(CAPES + profile.uuid) ?: return null
        return if (isPlaceholder(png)) null else CapeFetch(png, cropped = true)
    }

    internal fun isPlaceholder(png: ByteArray): Boolean {
        if (png.size < IHDR_END) return false
        val header = ByteBuffer.wrap(png)
        if (header.getInt(WIDTH_OFFSET) != PLACEHOLDER_WIDTH || header.getInt(HEIGHT_OFFSET) != PLACEHOLDER_HEIGHT) return false

        val image = try {
            ImageIO.read(ByteArrayInputStream(png))
        } catch (_: IOException) {
            null
        } ?: return false
        if (image.width != PLACEHOLDER_WIDTH || image.height != PLACEHOLDER_HEIGHT) return false

        for (i in PLACEHOLDER.indices step 3) {
            if (!close(image.getRGB(PLACEHOLDER[i], PLACEHOLDER[i + 1]), PLACEHOLDER[i + 2])) return false
        }

        return true
    }

    private fun close(a: Int, b: Int): Boolean {
        for (shift in 0..ALPHA_SHIFT step CHANNEL_BITS) {
            if (abs((a ushr shift and CHANNEL_MASK) - (b ushr shift and CHANNEL_MASK)) > TOLERANCE) return false
        }

        return true
    }
}
