package dev.deftu.bettercloaks.core.elytra.mesh

import dev.deftu.bettercloaks.core.elytra.WingEase
import dev.deftu.bettercloaks.core.elytra.WingSide
import dev.deftu.bettercloaks.core.mesh.QuadBuilder
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min

/** Wings made of bent strips: a single one when smooth, or a shorter one with feathers hinged on its lower edge. */
internal class StripWing(quad: QuadBuilder) {
    private val curve = WingCurve()
    private val path = StripPath()
    private val mesh = StripMesh(quad, path)

    fun smooth(side: WingSide, flex: Float, thickness: Float) {
        curve.bend(flex)
        path.start(side.outward)
        val rows = if (abs(flex) < FLAT_FLEX) FLAT_ROWS else BENT_ROWS
        for (row in rows) {
            val v = WingTexture.FIRST_V + row * WingTexture.ROWS / WingCurve.LAST_ROW.toFloat()
            path.add(-side.outward * WingCurve.INNER_X, curve.y[row], curve.z[row], curve.angle[row], v)
        }

        mesh.draw(0, WingTexture.COLUMNS, 0f, thickness)
    }

    fun feathered(side: WingSide, flex: Float, open: Float, thickness: Float) {
        curve.bend(flex)
        sheet(side, thickness)
        for (i in 0 until FEATHERS) feather(i, side, flex, open, thickness)
    }

    private fun sheet(side: WingSide, thickness: Float) {
        path.start(side.outward)
        for (i in 0..SHEET_SEGMENTS) {
            val v = WingEase.mix(WingTexture.FIRST_V, HINGE_V, i / SHEET_SEGMENTS.toFloat())
            path.add(-side.outward * WingCurve.INNER_X, curve.at(curve.y, v), curve.at(curve.z, v), curve.at(curve.angle, v), v)
        }

        mesh.draw(0, WingTexture.COLUMNS, 0f, thickness)
    }

    private fun feather(i: Int, side: WingSide, flex: Float, open: Float, thickness: Float) {
        val outerness = i / (FEATHERS - 1f)
        val firstColumn = i * FEATHER_COLUMNS
        val middleColumn = firstColumn + FEATHER_COLUMNS * 0.5f
        // Under a thin sheet the feathers move closer together, or their roots would stick out of it.
        val depth = (i - (FEATHERS - 1) * 0.5f) * STAGGER * min(thickness, 1f)
        val stretch = open * WingEase.mix(INNER_STRETCH, OUTER_STRETCH, outerness)
        val trail = flex * WingEase.mix(INNER_TRAIL, OUTER_TRAIL, outerness)

        hinge(side, middleColumn, depth, open * FAN * outerness)
        blade(1f + stretch, trail)
        // Each feather runs on under its outer neighbour by a column, so fanning shows more feather before it shows a gap.
        val lastColumn = min(firstColumn + FEATHER_COLUMNS + 1, WingTexture.COLUMNS)
        mesh.draw(firstColumn, lastColumn, middleColumn, thickness * FEATHER_THICKNESS)
    }

    private fun hinge(side: WingSide, column: Float, depth: Float, fan: Float) {
        val lean = curve.at(curve.angle, HINGE_V)
        path.start(side.outward, lean, fan)
        val x = side.outward * (column * WingTexture.TEXEL_WIDTH - WingCurve.INNER_X)
        val y = curve.at(curve.y, HINGE_V) + path.outY * depth
        val z = curve.at(curve.z, HINGE_V) + path.outZ * depth
        // The sheet bends less along a line that crosses it at an angle.
        val rootLean = (curve.at(curve.angle, ROOT_V) - lean) * cos(fan)
        path.addBefore(x, y, z, (HINGE_V - ROOT_V) * WingTexture.TEXEL_HEIGHT, rootLean, ROOT_V)
        path.add(x, y, z, 0f, HINGE_V)
    }

    private fun blade(stretch: Float, trail: Float) {
        val hingeLean = curve.at(curve.angle, HINGE_V)
        val length = (WingTexture.LAST_V - HINGE_V) * WingTexture.TEXEL_HEIGHT * stretch
        for (segment in 1..BLADE_SEGMENTS) {
            val along = segment / BLADE_SEGMENTS.toFloat()
            val v = WingEase.mix(HINGE_V, WingTexture.LAST_V, along)
            path.extend(length / BLADE_SEGMENTS, curve.at(curve.angle, v) - hingeLean + trail * along * along, v)
        }
    }

    private companion object {
        // Below this the curve strays from a straight line by under 1/60 of a model pixel, too little to see it switch.
        const val FLAT_FLEX = 0.005f
        val FLAT_ROWS = intArrayOf(0, WingCurve.LAST_ROW)

        // Closer together towards the tip, where the curve bends more, so every segment is about as far off it.
        val BENT_ROWS = intArrayOf(0, 6, 10, 13, 15, 18, 20, WingCurve.LAST_ROW)

        // Vanilla's texture steps from its dark shoulder to the lighter lower half here. The roots reach up under the sheet.
        const val HINGE_V = 11f
        const val ROOT_V = 9.5f

        const val FEATHERS = 5
        const val FEATHER_COLUMNS = 2
        const val SHEET_SEGMENTS = 3
        const val BLADE_SEGMENTS = 4
        const val FEATHER_THICKNESS = 0.25f
        const val STAGGER = 0.11f

        // Radians on a wide open wing.
        const val FAN = 0.87f
        const val INNER_STRETCH = 0.3f
        const val OUTER_STRETCH = 0.1f

        // Extra bend at the feather tips, as fractions of the wing's flex.
        const val INNER_TRAIL = 0.15f
        const val OUTER_TRAIL = 0.6f
    }
}
