package dev.deftu.bettercloaks.core.local

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParseException
import dev.deftu.bettercloaks.core.source.CapeFetch
import dev.deftu.bettercloaks.core.source.CapeImage
import dev.deftu.bettercloaks.core.source.CapeImages
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.NoSuchFileException
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import javax.imageio.ImageIO

/**
 * Keeps your local cape in [dir] as `cape.png` (frames stacked vertically) and `cape.json`.
 * Every method that takes or returns pixels does file I/O or image coding: call them from a
 * worker thread, never the render thread. Calls are serialized, so any thread may use one store.
 */
class LocalCapeStore(private val dir: Path) {
    private val lock = Any()

    /** Moves on every [save] and [delete], so readers can tell when to load again. */
    @Volatile
    var revision = 0
        private set

    /** Null when there is no saved cape. Throws when there is one that can't be read. */
    @Throws(IOException::class)
    fun load(): LocalCape? {
        val fetch = read() ?: return null
        return toCape(fetch.png, fetch.frameMillis) ?: throw IOException("Not a cape")
    }

    /** Renames the saved cape so the next [save] can't replace it. */
    @Throws(IOException::class)
    fun setAside() {
        synchronized(lock) {
            val png = dir.resolve(PNG)
            if (!Files.exists(png)) return
            var number = 1
            while (Files.exists(dir.resolve("cape-old-$number.png"))) number++
            Files.move(png, dir.resolve("cape-old-$number.png"))
            revision++
        }
    }

    /** A cape with nothing visible on it is deleted instead, so it can't hide a cape from another source. */
    @Throws(IOException::class)
    fun save(cape: LocalCape) {
        if (cape.isBlank()) {
            delete()
            return
        }

        val png = encode(cape)
        val json = GSON.toJson(JsonObject().apply { addProperty(FRAME_MILLIS, cape.frameMillis) }).toByteArray(Charsets.UTF_8)
        synchronized(lock) {
            replace(dir.resolve(JSON), json)
            replace(dir.resolve(PNG), png)
            revision++
        }
    }

    @Throws(IOException::class)
    fun delete() {
        synchronized(lock) {
            Files.deleteIfExists(dir.resolve(PNG))
            Files.deleteIfExists(dir.resolve(JSON))
            revision++
        }
    }

    @Throws(IOException::class)
    fun exportPng(cape: LocalCape, target: Path) {
        replace(target.toAbsolutePath(), encode(cape))
    }

    @Throws(IOException::class)
    internal fun read(): CapeFetch? = synchronized(lock) {
        val png = try {
            Files.readAllBytes(dir.resolve(PNG))
        } catch (_: NoSuchFileException) {
            return null
        }

        CapeFetch(png, frameMillis = readFrameMillis(), maxPixels = LocalCape.MAX_PIXELS)
    }

    private fun readFrameMillis(): Int {
        val millis = try {
            val json = GSON.fromJson(String(Files.readAllBytes(dir.resolve(JSON)), Charsets.UTF_8), JsonObject::class.java)
            json?.get(FRAME_MILLIS)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }?.asInt
        } catch (_: IOException) {
            null
        } catch (_: JsonParseException) {
            null
        }

        return (millis ?: LocalCape.DEFAULT_FRAME_MILLIS).coerceAtLeast(LocalCape.MIN_FRAME_MILLIS)
    }

    private fun toCape(png: ByteArray, frameMillis: Int): LocalCape? {
        val image = CapeImages.decode(png, maxPixels = LocalCape.MAX_PIXELS) ?: return null
        return fit(image, frameMillis)
    }

    // The decoder keeps strip frames at their own width (a 100×100 image is two 100×50 frames);
    // each frame goes onto the canvas size a cape of that width would use.
    private fun fit(image: CapeImage, frameMillis: Int): LocalCape? {
        val frames = image.frames.map { CapeImages.normalize(image.width, image.height, it) ?: return null }
        val first = frames.first()
        if (first.height * 2 != first.width || first.width !in LocalCape.WIDTHS) return null
        val count = minOf(frames.size, LocalCape.maxFrames(first.width))
        return LocalCape(first.width, first.height, List(count) { frames[it].frames[0] }, frameMillis)
    }

    private fun encode(cape: LocalCape): ByteArray {
        val image = BufferedImage(cape.width, cape.height * cape.frames.size, BufferedImage.TYPE_INT_ARGB)
        for ((index, frame) in cape.frames.withIndex()) {
            image.setRGB(0, index * cape.height, cape.width, cape.height, frame, 0, cape.width)
        }

        return ByteArrayOutputStream().also { ImageIO.write(image, "png", it) }.toByteArray()
    }

    private fun replace(file: Path, bytes: ByteArray) {
        val parent = file.parent
        Files.createDirectories(parent)
        val temp = Files.createTempFile(parent, file.fileName.toString(), ".tmp")
        try {
            Files.write(temp, bytes)
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        } finally {
            Files.deleteIfExists(temp)
        }
    }

    private companion object {
        const val PNG = "cape.png"
        const val JSON = "cape.json"
        const val FRAME_MILLIS = "frameMillis"
        val GSON = Gson()
    }
}
