package dev.deftu.bettercloaks.editor.view

import java.nio.charset.StandardCharsets
import java.nio.file.Path
import java.security.MessageDigest

/** Where vanilla's skin manager keeps a downloaded skin on disk. */
object SkinFiles {
    private const val PREFIX = 2
    private const val SHORT = "xx"
    private const val HEX = 16

    /**
     * The cache file for the texture at [url] under [skins]. Newer versions name it by the SHA-1
     * of the texture hash read as UTF-16LE chars, as Guava's `hashUnencodedChars` does ([hashed]);
     * 1.8.9 uses the texture hash itself.
     */
    fun cacheFile(skins: Path, url: String, hashed: Boolean): Path {
        val hash = textureHash(url)
        val name = if (hashed) sha1(hash) else hash
        return skins.resolve(if (name.length > PREFIX) name.substring(0, PREFIX) else SHORT).resolve(name)
    }

    /** authlib's texture hash: the URL's file name without its extension. */
    fun textureHash(url: String): String = url.substringAfterLast('/').substringBeforeLast('.')

    private fun sha1(text: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(text.toByteArray(StandardCharsets.UTF_16LE))
        val out = StringBuilder(digest.size * 2)
        for (b in digest) {
            val v = b.toInt() and 0xFF
            out.append(Character.forDigit(v ushr 4, HEX)).append(Character.forDigit(v and 0xF, HEX))
        }

        return out.toString()
    }
}
