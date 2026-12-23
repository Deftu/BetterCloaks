package dev.deftu.bettercloaks.core.elytra.mesh

import dev.deftu.bettercloaks.core.elytra.WingSide
import dev.deftu.bettercloaks.core.mesh.QuadBuilder
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round

/** Every texel as a cube. Which ones are see-through is only known when drawing, so all of them get walls, cut out along with them. */
internal class VoxelWing(private val quad: QuadBuilder) {
    private val curve = WingCurve()

    // The top of every texel row, and the depth of its middle.
    private val edges = FloatArray(WingTexture.ROWS + 1)
    private val depths = FloatArray(WingTexture.ROWS)
    private var outward = 1f
    private var inner = 0f
    private var outer = 0f
    private var half = 0f

    fun emit(side: WingSide, flex: Float, thickness: Float) {
        outward = side.outward
        inner = -outward * WingCurve.INNER_X
        outer = outward * WingCurve.OUTER_X
        half = thickness * 0.5f
        placeRows(flex)

        var row = 0
        while (row < WingTexture.ROWS) {
            var end = row + 1
            while (end < WingTexture.ROWS && depths[end] == depths[row]) end++
            level(row, end)
            faces(row, end)
            for (column in 0 until WingTexture.COLUMNS) columnWalls(column, row, end)
            for (i in row until end) rowWalls(i)
            row = end
        }
    }

    private fun placeRows(flex: Float) {
        curve.bend(flex)
        for (row in 0..WingTexture.ROWS) edges[row] = curve.at(curve.y, WingTexture.FIRST_V + row)
        for (row in 0 until WingTexture.ROWS) {
            depths[row] = round(curve.at(curve.z, WingTexture.FIRST_V + row + 0.5f) / DEPTH_STEP) * DEPTH_STEP
        }
    }

    // A merged face spreads its texels evenly, so the walls between them have to be spaced evenly too.
    private fun level(from: Int, to: Int) {
        val top = edges[from]
        val height = (edges[to] - top) / (to - from)
        for (row in from + 1 until to) edges[row] = top + (row - from) * height
    }

    private fun faces(from: Int, to: Int) {
        val outside = depths[from] + half
        val inside = depths[from] - half
        face(from, to, outside, WingTexture.OUTSIDE_U, WingTexture.OUTSIDE_U + WingTexture.COLUMNS, 1f)
        // Vanilla's inside texture is mostly see-through, so the outside's texels close the cubes underneath it.
        face(from, to, inside, WingTexture.OUTSIDE_U, WingTexture.OUTSIDE_U + WingTexture.COLUMNS, -1f)
        face(from, to, inside - INSIDE_LIFT, WingTexture.INSIDE_U, WingTexture.INSIDE_U - WingTexture.COLUMNS, -1f)
    }

    private fun face(from: Int, to: Int, z: Float, innerU: Float, outerU: Float, normal: Float) {
        quad.corner(0, inner, edges[from], z, innerU, WingTexture.FIRST_V + from)
        quad.corner(1, outer, edges[from], z, outerU, WingTexture.FIRST_V + from)
        quad.corner(2, outer, edges[to], z, outerU, WingTexture.FIRST_V + to)
        quad.corner(3, inner, edges[to], z, innerU, WingTexture.FIRST_V + to)
        quad.emit(0f, 0f, normal)
    }

    private fun columnWalls(column: Int, from: Int, to: Int) {
        val u = WingTexture.OUTSIDE_U + column + 0.5f
        columnWall(column, from, to, u, -outward)
        columnWall(column + 1, from, to, u, outward)
    }

    private fun columnWall(edge: Int, from: Int, to: Int, u: Float, normal: Float) {
        val x = outward * (edge * WingTexture.TEXEL_WIDTH - WingCurve.INNER_X)
        val outside = depths[from] + half
        val inside = depths[from] - half
        quad.corner(0, x, edges[from], outside, u, WingTexture.FIRST_V + from)
        quad.corner(1, x, edges[to], outside, u, WingTexture.FIRST_V + to)
        quad.corner(2, x, edges[to], inside, u, WingTexture.FIRST_V + to)
        quad.corner(3, x, edges[from], inside, u, WingTexture.FIRST_V + from)
        quad.emit(normal, 0f, 0f)
    }

    private fun rowWalls(row: Int) {
        rowWall(row, max(row - 1, 0), edges[row], -1f)
        rowWall(row, min(row + 1, WingTexture.ROWS - 1), edges[row + 1], 1f)
    }

    // Steps can be deeper than the wing is thick. Both rows then reach halfway across to keep the step closed.
    private fun rowWall(row: Int, neighbour: Int, y: Float, normal: Float) {
        val halfway = (depths[row] + depths[neighbour]) * 0.5f
        val outside = max(depths[row] + half, halfway)
        val inside = min(depths[row] - half, halfway)
        val v = WingTexture.FIRST_V + row + 0.5f
        quad.corner(0, inner, y, outside, WingTexture.OUTSIDE_U, v)
        quad.corner(1, outer, y, outside, WingTexture.OUTSIDE_U + WingTexture.COLUMNS, v)
        quad.corner(2, outer, y, inside, WingTexture.OUTSIDE_U + WingTexture.COLUMNS, v)
        quad.corner(3, inner, y, inside, WingTexture.OUTSIDE_U, v)
        quad.emit(0f, normal, 0f)
    }

    private companion object {
        const val DEPTH_STEP = 0.25f

        // Just enough to keep the inside face from flickering against the one underneath it.
        const val INSIDE_LIFT = 0.03f
    }
}
