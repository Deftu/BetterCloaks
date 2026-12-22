package dev.deftu.bettercloaks.optifine.screen

import java.util.Locale

/** Colours as OptiFine's cape form takes them: six hex digits, no `#`. */
object HexColour {
    private const val RGB_MASK = 0xFFFFFF
    private const val OPAQUE = 0xFF000000.toInt()
    private const val HEX_RADIX = 16
    private val DIGITS = Regex("#?[0-9A-Fa-f]{6}")

    /** Upper-case digits without `#`, or null when [text] isn't a colour. */
    fun normalize(text: String): String? {
        val trimmed = text.trim()
        if (!DIGITS.matches(trimmed)) return null
        return trimmed.removePrefix("#").uppercase(Locale.ROOT)
    }

    fun toArgb(hex: String): Int = OPAQUE or (hex.toInt(HEX_RADIX) and RGB_MASK)

    fun of(argb: Int): String = String.format(Locale.ROOT, "%06X", argb and RGB_MASK)
}
