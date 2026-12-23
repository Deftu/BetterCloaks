package dev.deftu.bettercloaks.config

/** Remembers the last preset that was picked, so that Custom starts from it. */
internal class CustomStart<F : Any>(private var last: F, private val load: (F) -> Unit) {
    /** [preset] is null when Custom was picked. */
    fun pick(preset: F?) {
        if (preset == null) load(last) else last = preset
    }
}
