package dev.deftu.bettercloaks.optifine.screen

/**
 * Keeps one preview render in flight at a time. A request made while one is running replaces any
 * other waiting request, and the running one's image is dropped when a newer request is waiting.
 * Call everything from one thread.
 */
class PreviewQueue(private val start: (PreviewKey) -> Unit) {
    private var asked: PreviewKey? = null
    private var running: PreviewKey? = null
    private var waiting: PreviewKey? = null

    /** The key of the last image handed out by [finished]. */
    var shown: PreviewKey? = null
        private set

    /** How long to wait before [request]ing [key]; a newer key asked for while waiting replaces it. */
    fun delayFor(key: PreviewKey): Long {
        val wait = key.waitsAfter(asked)
        asked = key
        return if (wait) DEBOUNCE_MILLIS else 0
    }

    fun request(key: PreviewKey) {
        val current = running
        if (current != null) {
            waiting = if (key == current) null else key
            return
        }
        if (key == shown) return
        running = key
        start(key)
    }

    /**
     * Call when the render of [key] is back, [rendered] false when it failed. True when the image
     * is still the newest and should be shown.
     */
    fun finished(key: PreviewKey, rendered: Boolean): Boolean {
        running = null
        val next = waiting
        waiting = null
        if (next != null && next != key) {
            request(next)
            return false
        }
        if (!rendered) return false
        shown = key
        return true
    }

    companion object {
        const val DEBOUNCE_MILLIS = 500L
    }
}
