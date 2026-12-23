package dev.deftu.bettercloaks.core.editor

import dev.deftu.bettercloaks.core.local.LocalCape
import dev.deftu.bettercloaks.core.source.CapeImage
import kotlin.math.roundToInt

/**
 * Puts images into a [CapeDocument]. A picture is fitted onto one face and centred, over what is already there; a texture is
 * already laid out like a cape. When an animation has too many frames, some are dropped evenly and the rest show for longer.
 */
class CapeImporter(private val document: CapeDocument) {
    /** Takes over the image's pixels, so don't use it again. False when the image has nothing to import there. */
    fun import(image: ImportedImage, target: ImportTarget, asTexture: Boolean): Boolean {
        when (target) {
            ImportTarget.CAPE -> if (asTexture) replaceCape(image.asTexture()) else drawFront(image)
            ImportTarget.ELYTRA -> return if (asTexture) copyElytra(image.asTexture()) else drawElytra(image)
        }

        return true
    }

    // Changes the resolution to the image's own when it's a supported one, so it can't be undone.
    private fun replaceCape(image: ImportedImage) {
        val width = widthFor(image)
        val count = minOf(image.frames.size, LocalCape.maxFrames(width))
        document.reset(width, List(count) { scaleTexture(image, it.of(count, image), width) }, millis(image, count))
    }

    private fun drawFront(image: ImportedImage) {
        val at = centred(image, document.layout.rect(CapeFace.FRONT))
        if (!image.animated) {
            document.draw(PixelScaling.fit(image.frames[0], image.width, image.height, at.width, at.height), at)
            return
        }

        val base = document.frame()
        val count = minOf(image.frames.size, document.maxFrames)
        document.replaceAnimation(List(count) { drawn(base, image, it.of(count, image), at) }, millis(image, count))
    }

    private fun drawElytra(image: ImportedImage): Boolean {
        val at = centred(image, document.layout.wing)
        replaceElytra(image) { base, source -> drawn(base, image, source, at) }
        return true
    }

    private fun copyElytra(image: ImportedImage): Boolean {
        val at = document.layout.rect(CapeFace.ELYTRA)
        val textures = image.frames.indices.map { scaleTexture(image, it, document.width) }
        if (textures.none { CapeImage(document.width, document.height, listOf(it)).hasElytra(0) }) return false
        replaceElytra(image) { base, source ->
            val texture = textures[source]
            base.copyOf().also { frame ->
                for (y in at.y until at.y + at.height) System.arraycopy(texture, y * document.width + at.x, frame, y * document.width + at.x, at.width)
            }
        }
        return true
    }

    // An animated cape keeps its frames and timing, and the elytra's own animation is spread over them.
    private fun replaceElytra(image: ImportedImage, change: (base: IntArray, source: Int) -> IntArray) {
        val own = document.frameCount
        val count = if (own == 1) minOf(image.frames.size, document.maxFrames) else own
        val millis = if (own == 1) millis(image, count) else document.frameMillis
        document.replaceAnimation(List(count) { change(document.frame(it % own), it.of(count, image)) }, millis, document.currentFrame)
    }

    private fun drawn(base: IntArray, image: ImportedImage, source: Int, at: PixelRect): IntArray =
        document.with(base, PixelScaling.fit(image.frames[source], image.width, image.height, at.width, at.height), at)

    private fun scaleTexture(image: ImportedImage, source: Int, width: Int): IntArray {
        val frame = image.frames[source]
        if (width == image.width) return frame
        return IntArray(width * width / 2).also { PixelScaling.nearest(frame, image.width, image.height, it, width, width / 2) }
    }

    // A long animation gets a lower resolution before it loses frames.
    private fun widthFor(image: ImportedImage): Int {
        val widest = LocalCape.WIDTHS.last()
        val own = if (image.width in LocalCape.WIDTHS) image.width else if (image.width > widest) widest else document.width
        val frames = minOf(image.frames.size, CapeImage.MAX_FRAMES)
        return LocalCape.WIDTHS.last { it <= own && LocalCape.maxFrames(it) >= frames }
    }

    private fun millis(image: ImportedImage, count: Int): Int {
        val each = image.frameMillis ?: document.frameMillis
        return (each.toLong() * image.frames.size / count).toInt().coerceAtLeast(LocalCape.MIN_FRAME_MILLIS)
    }

    private fun centred(image: ImportedImage, face: PixelRect): PixelRect {
        val scale = minOf(face.width.toDouble() / image.width, face.height.toDouble() / image.height)
        val width = (image.width * scale).roundToInt().coerceIn(1, face.width)
        val height = (image.height * scale).roundToInt().coerceIn(1, face.height)
        return PixelRect(face.x + (face.width - width) / 2, face.y + (face.height - height) / 2, width, height)
    }

    private fun Int.of(count: Int, image: ImportedImage): Int = this * image.frames.size / count
}
