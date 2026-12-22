package dev.deftu.bettercloaks.optifine

import java.io.IOException
import java.net.URI
import java.util.Locale

object LinkOpener {
    /**
     * Opens [uri] in the system browser with the commands vanilla uses. False when that failed.
     * Vanilla's own opener logs the whole address when it fails, and this one carries a live server id.
     */
    fun open(uri: URI): Boolean = try {
        ProcessBuilder(command(System.getProperty("os.name"), uri))
            .redirectOutput(ProcessBuilder.Redirect.DISCARD)
            .redirectError(ProcessBuilder.Redirect.DISCARD)
            .start()
        true
    } catch (_: IOException) {
        false
    }

    internal fun command(os: String, uri: URI): List<String> {
        val name = os.lowercase(Locale.ROOT)
        return when {
            "win" in name && "darwin" !in name -> listOf("rundll32", "url.dll,FileProtocolHandler", uri.toString())
            "mac" in name || "darwin" in name -> listOf("open", uri.toString())
            else -> listOf("xdg-open", uri.toString())
        }
    }
}
