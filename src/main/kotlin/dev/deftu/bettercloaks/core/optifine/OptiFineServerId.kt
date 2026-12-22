package dev.deftu.bettercloaks.core.optifine

import java.security.SecureRandom
import java.util.Random

/** Server ids for the `joinServer` handshake: 16 random bytes as 32 lowercase hex chars. Never log one. */
object OptiFineServerId {
    private const val BYTES = 16
    private const val HEX = "0123456789abcdef"
    private val secureRandom = SecureRandom()

    fun next(random: Random = secureRandom): String {
        val bytes = ByteArray(BYTES).also(random::nextBytes)
        val out = StringBuilder(BYTES * 2)
        for (b in bytes) {
            val v = b.toInt() and 0xFF
            out.append(HEX[v ushr 4]).append(HEX[v and 0xF])
        }
        return out.toString()
    }
}
