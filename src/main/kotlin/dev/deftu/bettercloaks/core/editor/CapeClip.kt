package dev.deftu.bettercloaks.core.editor

/** Pixels copied from a cape, which paste back at the same place on any frame. */
class CapeClip private constructor(private val textureWidth: Int, private val from: PixelRect, private val pixels: IntArray) {
    /** Pastes onto the current frame as one undo step. */
    fun paste(document: CapeDocument) {
        val at = at(document)
        document.draw(fitted(at), at)
    }

    /** Pastes onto every frame as one undo step. */
    fun pasteOnAll(document: CapeDocument) {
        val at = at(document)
        val fitted = fitted(at)
        document.replaceAnimation(List(document.frameCount) { document.with(document.frame(it), fitted, at) }, document.frameMillis, document.currentFrame)
    }

    // The cape's resolution may have changed since.
    private fun at(document: CapeDocument): PixelRect {
        fun scaled(value: Int) = value * document.width / textureWidth
        return PixelRect(scaled(from.x), scaled(from.y), maxOf(1, scaled(from.width)), maxOf(1, scaled(from.height)))
    }

    private fun fitted(at: PixelRect): IntArray = PixelScaling.fit(pixels, from.width, from.height, at.width, at.height)

    companion object {
        /** Copies [area] of the current frame. */
        fun copy(document: CapeDocument, area: PixelRect): CapeClip {
            val pixels = IntArray(area.width * area.height)
            val frame = document.frame()
            for (y in 0 until area.height) System.arraycopy(frame, (area.y + y) * document.width + area.x, pixels, y * area.width, area.width)
            return CapeClip(document.width, area, pixels)
        }
    }
}
