package dev.deftu.bettercloaks.core.source

/**
 * A downloaded cape plus the effects its owner picked on that service.
 * [cropped] means [png] holds only the 22×17 cape area (or a whole multiple of it), not a full cape texture.
 */
class CapeFetch(
    val png: ByteArray,
    val glint: Boolean = false,
    val upsideDown: Boolean = false,
    val frameMillis: Int = DEFAULT_FRAME_MILLIS,
    val cropped: Boolean = false,
) {
    companion object {
        const val DEFAULT_FRAME_MILLIS = 100
    }
}
