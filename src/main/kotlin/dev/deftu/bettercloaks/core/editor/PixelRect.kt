package dev.deftu.bettercloaks.core.editor

/** A rectangle in texture pixels; [x] and [y] are inclusive, the far edges exclusive. */
data class PixelRect(val x: Int, val y: Int, val width: Int, val height: Int) {
    fun contains(px: Int, py: Int) = px >= x && py >= y && px < x + width && py < y + height
}
