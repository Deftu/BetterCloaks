package dev.deftu.bettercloaks.source

import dev.deftu.bettercloaks.core.source.CapeProfile

class PlayerCapes(val profile: CapeProfile, sources: Int) {
    val capes = arrayOfNulls<SourcedCape>(sources)
    val status = ByteArray(sources)
    val retryAt = LongArray(sources)
    var lastSeen = 0L

    /** The sourced cape [SourcedCapes.apply] picked last, or null when vanilla's or none is shown. */
    var shown: SourcedCape? = null

    private val hidden = CapeSkinCache(null, false)

    fun hidden(original: CapeSkin): CapeSkin = hidden.get(original)

    fun release() {
        for (i in capes.indices) {
            capes[i]?.release()
            capes[i] = null
        }

        shown = null
    }

    companion object {
        const val UNKNOWN: Byte = 0
        const val LOADING: Byte = 1
        const val MISSING: Byte = 2
        const val FAILED: Byte = 3
        const val READY: Byte = 4
    }
}
