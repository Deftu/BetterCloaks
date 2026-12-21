package dev.deftu.bettercloaks.source

import dev.deftu.bettercloaks.core.source.CapeImage
import dev.deftu.bettercloaks.core.source.CapeResult

/** Uploads one cape a frame at a time, so a long animation doesn't stall a tick. */
class CapeUpload(val capes: PlayerCapes, private val result: CapeResult, private val image: CapeImage, private val path: String) {
    val source get() = result.source
    val done get() = uploaded == textures.size
    private val textures = arrayOfNulls<TextureId>(image.frames.size)
    private var uploaded = 0

    /** Uploads the next frame and returns how many pixels it had. */
    fun step(): Int {
        val pixels = image.frames[uploaded]
        // The path is new for every upload, as the cape this replaces is still on screen under its own.
        textures[uploaded] = CapeTextures.upload("$path/$uploaded", image.width, image.height, pixels)
        uploaded++
        return pixels.size
    }

    fun finish(): SourcedCape =
        SourcedCape(textures.requireNoNulls(), result.elytra, result.glint, result.upsideDown, result.translucent, result.frameMillis)

    fun release() {
        for (texture in textures) if (texture != null) CapeTextures.release(texture)
    }
}
