package dev.deftu.bettercloaks.editor

import dev.deftu.bettercloaks.editor.view.SkinPixels

/** What the previewed player wears. */
interface PreviewSource {
    /** A cape texture as row-major ARGB, twice as wide as it is high, or null while there is none to show. */
    val shown: IntArray?

    /** Moves whenever [shown] changes or its pixels may have. */
    val shownVersion: Int

    /** The local player's skin, once it has loaded. */
    val skin: SkinPixels?
}
