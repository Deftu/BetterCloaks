package dev.deftu.bettercloaks.core.source

import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.UUID

class CapeDiskCache(private val root: Path, private val maxAgeMillis: Long) {
    // Deleting files takes a while; until then anything older than this counts as gone.
    @Volatile
    private var clearedAt = 0L

    fun markCleared() {
        clearedAt = System.currentTimeMillis()
    }

    fun read(source: String, uuid: UUID): CapeFetch? {
        val png = file(source, uuid, PNG)
        return try {
            if (isStale(png)) return null
            val flags = file(source, uuid, FLAGS)
            val words = if (Files.isRegularFile(flags)) String(Files.readAllBytes(flags), Charsets.UTF_8).split(' ') else emptyList()
            val frameMillis = words.firstOrNull { it.startsWith(FRAME) }?.removePrefix(FRAME)?.toIntOrNull()
            CapeFetch(
                Files.readAllBytes(png),
                glint = GLINT in words,
                upsideDown = UPSIDE_DOWN in words,
                frameMillis = frameMillis ?: CapeFetch.DEFAULT_FRAME_MILLIS,
                cropped = CROPPED in words,
            )
        } catch (_: IOException) {
            null
        }
    }

    fun write(source: String, uuid: UUID, fetch: CapeFetch) {
        try {
            val flags = listOfNotNull(
                GLINT.takeIf { fetch.glint },
                UPSIDE_DOWN.takeIf { fetch.upsideDown },
                CROPPED.takeIf { fetch.cropped },
                (FRAME + fetch.frameMillis).takeIf { fetch.frameMillis != CapeFetch.DEFAULT_FRAME_MILLIS },
            ).joinToString(" ")
            if (flags.isEmpty()) {
                Files.deleteIfExists(file(source, uuid, FLAGS))
            } else {
                replace(file(source, uuid, FLAGS), flags.toByteArray(Charsets.UTF_8))
            }

            replace(file(source, uuid, PNG), fetch.png)
        } catch (_: IOException) {
        }
    }

    fun delete(source: String, uuid: UUID) {
        try {
            Files.deleteIfExists(file(source, uuid, PNG))
            Files.deleteIfExists(file(source, uuid, FLAGS))
        } catch (_: IOException) {
        }
    }

    fun prune() {
        if (!Files.isDirectory(root)) return
        try {
            Files.walk(root).use { paths ->
                paths.filter { Files.isRegularFile(it) && isStale(it) }.forEach { Files.deleteIfExists(it) }
            }
        } catch (_: IOException) {
        }
    }

    private fun replace(file: Path, bytes: ByteArray) {
        Files.createDirectories(file.parent)
        val temp = Files.createTempFile(file.parent, file.fileName.toString(), ".tmp")
        Files.write(temp, bytes)
        Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    }

    private fun isStale(file: Path): Boolean {
        val modified = Files.getLastModifiedTime(file).toMillis()
        return modified <= clearedAt || System.currentTimeMillis() - modified > maxAgeMillis
    }

    private fun file(source: String, uuid: UUID, extension: String): Path = root.resolve(source).resolve("$uuid.$extension")

    private companion object {
        const val PNG = "png"
        const val FLAGS = "flags"
        const val GLINT = "glint"
        const val UPSIDE_DOWN = "upside_down"
        const val CROPPED = "cropped"
        const val FRAME = "frame="
    }
}
