package dev.deftu.bettercloaks.core.editor

/**
 * How to import an image. [frames] only matters on the cape: the elytra goes on every frame. The cape is brought to [width]
 * first, unless a texture replaces it. [background] fills the rest of the face around a picture.
 */
class ImportOptions(
    val target: ImportTarget,
    val asTexture: Boolean,
    val frames: ImportFrames = ImportFrames.REPLACE,
    val width: Int,
    val background: Int? = null,
)
