package dev.deftu.bettercloaks.core.physics

import kotlin.math.cos
import kotlin.math.sin

// Lengths in model pixels, angles in degrees, accelerations in px/s², times in seconds.
data class CapeStyle(
    val look: CapeLook,
    val model: MotionModel,
    val cols: Int,
    val rows: Int,
    val thickness: Float,
    val gap: Float,
    val restTilt: Float,
    /** Pixel and voxel looks snap to a grid this many pixels wide; 0 is continuous. */
    val snapStep: Float,
    val feel: Feel,
) {
    internal val tiltCos = cos(restTilt * DEG_TO_RAD)
    internal val tiltSin = sin(restTilt * DEG_TO_RAD)
}

/** Resolves shape options into a style; a null [model] picks the one that suits [look]. */
@Suppress("LongParameterList") // mirrors the shape options one-to-one
fun capeStyle(
    look: CapeLook,
    model: MotionModel?,
    detail: Detail,
    thickness: Float,
    gap: Float,
    restTilt: Float,
    snapStep: Float,
    feel: Feel,
): CapeStyle {
    val resolved = when {
        model != null -> model
        look == CapeLook.BLOCKY || look == CapeLook.PIXEL -> MotionModel.CHAIN
        else -> MotionModel.CLOTH
    }

    // A chain is cheap, so it always gets one joint per texture row; that is what makes rows read as pixels.
    val chain = resolved == MotionModel.CHAIN
    return CapeStyle(
        look = look,
        model = resolved,
        cols = if (chain) 2 else detail.cols,
        rows = if (chain) CHAIN_ROWS else detail.rows,
        thickness = thickness,
        gap = gap,
        restTilt = restTilt,
        snapStep = if (look == CapeLook.PIXEL || look == CapeLook.VOXEL) snapStep else 0f,
        feel = feel,
    )
}

private const val CHAIN_ROWS = 17

internal const val DEG_TO_RAD = (Math.PI / 180.0).toFloat()
