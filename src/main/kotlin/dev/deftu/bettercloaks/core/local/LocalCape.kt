package dev.deftu.bettercloaks.core.local

import dev.deftu.bettercloaks.core.source.CapeImage

/**
 * ARGB pixels, one array of [width] × [height] per animation frame. [width] is one of [WIDTHS]
 * and [height] is half of it, so the cape lines up with the vanilla 64×32 layout at any scale.
 */
class LocalCape(val width: Int, val height: Int, val frames: List<IntArray>, val frameMillis: Int) {
    init {
        require(width in WIDTHS && height == width / 2) { "Unsupported cape size ${width}x$height" }
        require(frames.size in 1..maxFrames(width)) { "Unsupported frame count ${frames.size}" }
        require(frames.all { it.size == width * height }) { "Frame size does not match ${width}x$height" }
        require(frameMillis >= MIN_FRAME_MILLIS) { "Frame time below $MIN_FRAME_MILLIS ms" }
    }

    fun isBlank(): Boolean = frames.all { frame -> frame.all { it ushr ALPHA_SHIFT == 0 } }

    companion object {
        const val DEFAULT_FRAME_MILLIS = 100
        const val MIN_FRAME_MILLIS = 10
        val WIDTHS = intArrayOf(64, 128, 256, 512, 1024)

        private const val ALPHA_SHIFT = 24

        /** 40 frames at the largest size, so the 1024 × 17920 strips MinecraftCapes has fit without losing detail. */
        const val MAX_PIXELS = 1024 * 512 * 40

        fun maxFrames(width: Int): Int = minOf(CapeImage.MAX_FRAMES, MAX_PIXELS / (width * width / 2))
    }
}
