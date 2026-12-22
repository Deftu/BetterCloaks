package dev.deftu.bettercloaks.core.editor

import dev.deftu.bettercloaks.core.local.LocalCape

/** A decoded image waiting to go into the document, as row-major ARGB with one array per animation frame. */
class ImportedImage(val width: Int, val height: Int, val frames: List<IntArray>, val frameMillis: Int = LocalCape.DEFAULT_FRAME_MILLIS)
