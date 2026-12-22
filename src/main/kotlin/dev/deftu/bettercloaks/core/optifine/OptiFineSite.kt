package dev.deftu.bettercloaks.core.optifine

import dev.deftu.bettercloaks.core.banner.BannerCode
import dev.deftu.bettercloaks.core.source.HttpFetch
import java.io.IOException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.nio.ByteBuffer
import java.time.Duration
import java.util.UUID

/**
 * The parts of OptiFine's site a game client can use: the login link for its cape page and its
 * public cape renders. The cape page itself sits behind a browser check, so only a browser can open it.
 *
 * Previews block, so fetch them from a worker thread. Nothing here logs.
 */
class OptiFineSite(private val userAgent: String, baseUrl: String = "https://optifine.net") {
    private val base = baseUrl.trimEnd('/')

    private val client = HttpClient.newBuilder()
        .followRedirects(HttpClient.Redirect.NEVER)
        .connectTimeout(CONNECT_TIMEOUT)
        .build()

    /**
     * Opens the cape page logged in, for a server id the game has just passed to `joinServer`. It
     * works like a password for that login: open it, and never log or show it.
     */
    fun loginUri(uuid: UUID, name: String, serverId: String): URI {
        require(NAME.matches(name)) { "Invalid player name" }
        require(SERVER_ID.matches(serverId)) { "Invalid server id" }
        val undashed = uuid.toString().replace("-", "")
        return URI.create("$base/capeChange?u=$undashed&n=$name&s=$serverId")
    }

    /** PNG bytes, or null on any failure. */
    fun presetPreview(preset: CapePreset): ByteArray? = image("capes/base/${preset.id}.png")

    /** PNG bytes, or null on bad input or any failure. */
    fun capePreview(top: String, bottom: String, text: String, shadow: String): ByteArray? {
        if (!COLOUR.matches(top) || !COLOUR.matches(bottom) || !COLOUR.matches(text) || !COLOUR.matches(shadow)) return null
        return image("showCape?colTop=$top&colBottom=$bottom&colText=$text&colShadow=$shadow")
    }

    /** PNG bytes, or null on bad input or any failure. [valign] is `s` scale, `t` top, `m` middle or `b` bottom. */
    fun bannerPreview(code: String, top: String, bottom: String, valign: Char): ByteArray? {
        if (!BANNER_CODE.matches(code) || !COLOUR.matches(top) || !COLOUR.matches(bottom) || valign !in VALIGNS) return null
        return image("showBanner?format=$code&colTop=$top&colBottom=$bottom&valign=$valign")
    }

    private fun image(path: String): ByteArray? {
        val request = HttpRequest.newBuilder(URI.create("$base/$path")).header("User-Agent", userAgent).build()
        val response = try {
            HttpFetch.send(client, request, MAX_PREVIEW_BYTES, REQUEST_TIMEOUT)
        } catch (_: IOException) {
            return null
        }

        val body = response.body()
        if (response.statusCode() != OK || body.size < HEADER_SIZE) return null
        for (i in PNG_MAGIC.indices) if (body[i] != PNG_MAGIC[i]) return null
        // A tiny file can unpack into an enormous picture.
        val header = ByteBuffer.wrap(body)
        return body.takeIf { header.getInt(WIDTH_OFFSET) in 1..MAX_PREVIEW_SIDE && header.getInt(HEIGHT_OFFSET) in 1..MAX_PREVIEW_SIDE }
    }

    companion object {
        const val MAX_PREVIEW_BYTES = 256 * 1024

        private const val OK = 200
        private const val HEADER_SIZE = 24
        private const val WIDTH_OFFSET = 16
        private const val HEIGHT_OFFSET = 20
        private const val MAX_PREVIEW_SIDE = 2048
        private const val VALIGNS = "stmb"
        private val CONNECT_TIMEOUT: Duration = Duration.ofSeconds(10)
        private val REQUEST_TIMEOUT: Duration = Duration.ofSeconds(20)
        private val NAME = Regex("[A-Za-z0-9_]{1,16}")
        private val SERVER_ID = Regex("[0-9a-f]{32}")
        private val COLOUR = Regex("[0-9A-Fa-f]{6}")
        private val BANNER_CODE = Regex("[A-Za-z0-9]{1,${BannerCode.MAX_PAIRS * 2}}")
        private val PNG_MAGIC = byteArrayOf(0x89.toByte(), 'P'.code.toByte(), 'N'.code.toByte(), 'G'.code.toByte(), 13, 10, 26, 10)
    }
}
