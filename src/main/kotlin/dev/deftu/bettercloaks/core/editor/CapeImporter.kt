package dev.deftu.bettercloaks.core.editor

import dev.deftu.bettercloaks.core.local.LocalCape
import dev.deftu.bettercloaks.core.source.CapeImage

/**
 * Puts images into a [CapeDocument]. A picture is fitted onto one face and centred; a texture is already laid out like a cape.
 * When an animation has too many frames, some are dropped evenly and the rest show for longer.
 */
class CapeImporter(private val document: CapeDocument) {
    /** Where [image] can go on the cape, the default first. */
    fun framesFor(image: ImportedImage, asTexture: Boolean): List<ImportFrames> {
        val animated = count(image, asTexture) > 1
        val single = document.frameCount == 1
        val choices = ArrayList<ImportFrames>()
        if (!animated && !(asTexture && single)) choices += ImportFrames.CURRENT
        if (document.frameCount < document.maxFrames) choices += ImportFrames.ADD
        if (animated || asTexture) choices.add(if (single) 0 else choices.size, ImportFrames.REPLACE)
        return choices
    }

    /** The resolution where [image] keeps its detail, as far as all the frames fit. Never below the cape's own. */
    fun widthFor(image: ImportedImage, target: ImportTarget, asTexture: Boolean, frames: ImportFrames): Int {
        val own = document.frameCount
        val count = count(image, asTexture)
        val total = when {
            target == ImportTarget.ELYTRA -> if (own == 1) count else own
            frames == ImportFrames.REPLACE -> count
            frames == ImportFrames.ADD -> own + count
            else -> own
        }
        val widths = LocalCape.WIDTHS.filter { it >= document.width && LocalCape.maxFrames(it) >= total }
        return widths.firstOrNull { keepsDetail(image, target, asTexture, it) } ?: widths.lastOrNull() ?: document.width
    }

    /** Whether a picture leaves part of the face uncovered. */
    fun leavesRoom(image: ImportedImage, target: ImportTarget): Boolean {
        val face = face(document.layout, target)
        return PlacedPicture.centred(image, face) != face
    }

    /** Takes over the image's pixels, so don't use it again. False when the image has nothing to import there. */
    fun import(image: ImportedImage, options: ImportOptions): Boolean {
        val source = if (options.asTexture) image.asTexture() else image
        if (options.target == ImportTarget.ELYTRA) {
            if (options.asTexture && !hasElytra(source)) return false
            document.resize(options.width)
            if (options.asTexture) copyElytra(source) else drawElytra(source, options.background)
        } else if (options.asTexture) {
            if (options.frames == ImportFrames.REPLACE) replaceCape(source) else insertTexture(source, options)
        } else {
            document.resize(options.width)
            drawFront(source, options)
        }

        return true
    }

    private fun count(image: ImportedImage, asTexture: Boolean) = if (asTexture) image.textureFrames else image.frames.size

    private fun face(layout: CapeLayout, target: ImportTarget) = if (target == ImportTarget.ELYTRA) layout.wing else layout.rect(CapeFace.FRONT)

    private fun keepsDetail(image: ImportedImage, target: ImportTarget, asTexture: Boolean, width: Int): Boolean {
        if (asTexture) return width >= image.textureWidth
        val face = face(CapeLayout(width), target)
        return face.width >= image.width && face.height >= image.height
    }

    // Changes the resolution to the image's own when it's a supported one, so it can't be undone.
    private fun replaceCape(image: ImportedImage) {
        val width = widthFor(image)
        val count = minOf(image.frames.size, LocalCape.maxFrames(width))
        document.reset(width, List(count) { scaleTexture(image, it.of(count, image), width) }, millis(image, count))
        // Otherwise the next stroke would paint over the edges the image came with.
        if (!document.allEdgesMatchFront()) document.autoEdges = false
    }

    private fun insertTexture(image: ImportedImage, options: ImportOptions) {
        document.resize(options.width)
        val frames = List(countToAdd(image, options)) { source ->
            scaleTexture(image, source, document.width).also(document::prepare)
        }
        if (!frames.all(document::edgesMatchFront)) document.autoEdges = false
        if (options.frames == ImportFrames.CURRENT) {
            document.draw(frames[0], PixelRect(0, 0, document.width, document.height))
        } else {
            add(image, frames)
        }
    }

    private fun drawFront(image: ImportedImage, options: ImportOptions) {
        val picture = PlacedPicture(image, document.layout.rect(CapeFace.FRONT), options.background)
        val base = document.frame()
        when (options.frames) {
            ImportFrames.CURRENT -> document.draw(picture.pixels(0), picture.area)

            ImportFrames.ADD -> add(image, List(countToAdd(image, options)) { document.with(base, picture.pixels(it), picture.area) })

            ImportFrames.REPLACE -> {
                val count = minOf(image.frames.size, document.maxFrames)
                val frames = List(count) { document.with(base, picture.pixels(it.of(count, image)), picture.area) }
                document.replaceAnimation(frames, millis(image, count))
            }
        }
    }

    private fun countToAdd(image: ImportedImage, options: ImportOptions): Int =
        if (options.frames == ImportFrames.CURRENT) 1 else minOf(image.frames.size, document.maxFrames - document.frameCount)

    // The whole cape has one frame time, so only a cape that wasn't animated yet takes the image's.
    private fun add(image: ImportedImage, added: List<IntArray>) {
        val own = List(document.frameCount, document::frame)
        val millis = if (own.size == 1) image.frameMillis ?: document.frameMillis else document.frameMillis
        document.replaceAnimation(own + added, millis, own.size)
    }

    private fun drawElytra(image: ImportedImage, background: Int?) {
        val picture = PlacedPicture(image, document.layout.wing, background)
        replaceElytra(image) { base, source -> document.with(base, picture.pixels(source), picture.area) }
    }

    private fun hasElytra(image: ImportedImage): Boolean =
        image.frames.indices.any { CapeImage(document.width, document.height, listOf(scaleTexture(image, it, document.width))).hasElytra(0) }

    private fun copyElytra(image: ImportedImage) {
        val at = document.layout.rect(CapeFace.ELYTRA)
        val textures = image.frames.indices.map { scaleTexture(image, it, document.width) }
        replaceElytra(image) { base, source ->
            val texture = textures[source]
            base.copyOf().also { frame ->
                for (y in at.y until at.y + at.height) System.arraycopy(texture, y * document.width + at.x, frame, y * document.width + at.x, at.width)
            }
        }
    }

    // An animated cape keeps its frames and timing, and the elytra's own animation is spread over them.
    private fun replaceElytra(image: ImportedImage, change: (base: IntArray, source: Int) -> IntArray) {
        val own = document.frameCount
        val count = if (own == 1) minOf(image.frames.size, document.maxFrames) else own
        val millis = if (own == 1) millis(image, count) else document.frameMillis
        document.replaceAnimation(List(count) { change(document.frame(it % own), it.of(count, image)) }, millis, document.currentFrame)
    }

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

    private fun Int.of(count: Int, image: ImportedImage): Int = this * image.frames.size / count
}
