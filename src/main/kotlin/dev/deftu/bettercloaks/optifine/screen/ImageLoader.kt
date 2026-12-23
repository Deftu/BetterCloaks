package dev.deftu.bettercloaks.optifine.screen

import androidx.compose.runtime.mutableStateMapOf
import dev.deftu.bettercloaks.optifine.OptiFineEditor

/**
 * Loads images the first time they're asked for, and keeps them for the game session. They load one at a time, so a
 * preview asked for meanwhile waits behind at most one. Client thread only.
 */
class ImageLoader<K : Any, V : Any>(private val load: (K) -> V?) {
    private val loaded = mutableStateMapOf<K, V>()
    private val asked = HashSet<K>()
    private val queue = ArrayDeque<K>()
    private var busy = false

    /** Null until [request] has loaded it. Reading it in composition recomposes once it arrives. */
    operator fun get(key: K): V? = loaded[key]

    fun request(key: K) {
        if (key in loaded || !asked.add(key)) return
        queue.addLast(key)
        pump()
    }

    /** Lets images that failed to load be asked for again. */
    fun retryFailed() {
        asked.retainAll(loaded.keys)
        asked.addAll(queue)
    }

    private fun pump() {
        if (busy) return
        val key = queue.removeFirstOrNull() ?: return
        busy = true
        OptiFineEditor.submit({ load(key) }) { image ->
            busy = false
            if (image != null) loaded[key] = image
            pump()
        }
    }
}
