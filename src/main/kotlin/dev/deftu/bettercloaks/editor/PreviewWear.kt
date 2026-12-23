package dev.deftu.bettercloaks.editor

enum class PreviewWear(val motions: List<PreviewMotion>) {
    CAPE(PreviewMotion.entries - PreviewMotion.FLY),
    ELYTRA(PreviewMotion.entries),
    ;

    /** [motion], or standing still when this can't move that way. */
    fun orStill(motion: PreviewMotion): PreviewMotion = if (motion in motions) motion else PreviewMotion.STILL
}
