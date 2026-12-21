package dev.deftu.bettercloaks.core.source

import java.util.UUID

/** [image] is null when the player has no cape there, or when [failed] and the source should be asked again later. */
class CapeResult(
    val uuid: UUID,
    val source: Int,
    val image: CapeImage?,
    val failed: Boolean,
    val glint: Boolean = false,
    val upsideDown: Boolean = false,
    val frameMillis: Int = CapeFetch.DEFAULT_FRAME_MILLIS,
) {
    // Scanned here, on the loader's thread.
    val translucent = image?.isTranslucent() == true
    val elytra = BooleanArray(image?.frames?.size ?: 0) { image?.hasElytra(it) == true }
}
