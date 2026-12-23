package dev.deftu.bettercloaks.source

import dev.deftu.bettercloaks.api.CapeAnswer

/** [elytra] says for each of the [textures] whether anything is drawn on its elytra. */
class SourcedCape(
    private val textures: Array<TextureId>,
    elytra: BooleanArray,
    val glint: Boolean,
    val upsideDown: Boolean,
    val translucent: Boolean,
    frameMillis: Int,
) {
    private val frameNanos = frameMillis.coerceAtLeast(MIN_FRAME_MILLIS) * NANOS_PER_MILLI

    private val answers = Array(textures.size) { CapeAnswer.Cape(textures[it], elytra[it]) }
    private val skins = Array(textures.size) { CapeSkinCache(textures[it], elytra[it]) }

    fun skin(original: CapeSkin): CapeSkin = skins[frame()].get(original)

    fun answer(): CapeAnswer = answers[frame()]

    fun owns(texture: TextureId): Boolean = textures.any { it === texture }

    private fun frame(): Int = if (textures.size == 1) 0 else (System.nanoTime() / frameNanos % textures.size).toInt()

    fun release() {
        for (texture in textures) CapeTextures.release(texture)
    }

    private companion object {
        const val MIN_FRAME_MILLIS = 10
        const val NANOS_PER_MILLI = 1_000_000L
    }
}
