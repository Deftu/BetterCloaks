package dev.deftu.bettercloaks.core.elytra.mesh

import dev.deftu.bettercloaks.core.mesh.QuadBuilder
import kotlin.math.sqrt

// Draws whole columns of the wing's texture along a path, as a closed shape.
internal class StripMesh(private val quad: QuadBuilder, private val path: StripPath) {
    private var firstColumn = 0
    private var lastColumn = 0
    private var inner = 0f
    private var outer = 0f
    private var half = 0f

    /** Draws from [firstColumn] up to [lastColumn]. The path runs along the edge at [pathColumn]. */
    fun draw(firstColumn: Int, lastColumn: Int, pathColumn: Float, thickness: Float) {
        this.firstColumn = firstColumn
        this.lastColumn = lastColumn
        inner = (firstColumn - pathColumn) * WingTexture.TEXEL_WIDTH
        outer = (lastColumn - pathColumn) * WingTexture.TEXEL_WIDTH
        half = thickness * 0.5f
        for (i in 0 until path.last) {
            face(i, half, WingTexture.OUTSIDE_U + firstColumn, WingTexture.OUTSIDE_U + lastColumn)
            face(i, -half, WingTexture.INSIDE_U - firstColumn, WingTexture.INSIDE_U - lastColumn)
            innerEdge(i)
            outerEdge(i)
        }

        if (path.v[0] == WingTexture.FIRST_V) cap(0, 1, WingTexture.TOP_U)
        if (path.v[path.last] == WingTexture.LAST_V) cap(path.last, path.last - 1, WingTexture.BOTTOM_U) else cut()
    }

    private fun face(i: Int, offset: Float, innerU: Float, outerU: Float) {
        faceCorner(0, i, inner, offset, innerU)
        faceCorner(1, i, outer, offset, outerU)
        faceCorner(2, i + 1, outer, offset, outerU)
        faceCorner(3, i + 1, inner, offset, innerU)
        quad.emit()
    }

    private fun faceCorner(slot: Int, i: Int, across: Float, offset: Float, u: Float) {
        corner(slot, i, across, offset, u, path.v[i])
        val sign = if (offset < 0f) -1f else 1f
        quad.normal(slot, path.normalX[i] * sign, path.normalY[i] * sign, path.normalZ[i] * sign)
    }

    // Vanilla only has texels for the wing's own two edges. An edge inside the wing repeats the column it borders.
    private fun innerEdge(i: Int) {
        val outsideU = WingTexture.OUTSIDE_U + firstColumn
        edge(i, inner, outsideU, if (firstColumn == 0) WingTexture.INSIDE_U else outsideU + 1f, -1f)
    }

    private fun outerEdge(i: Int) {
        if (lastColumn == WingTexture.COLUMNS) {
            edge(i, outer, WingTexture.OUTER_EDGE_U, WingTexture.INSIDE_U - WingTexture.COLUMNS, 1f)
        } else {
            val outsideU = WingTexture.OUTSIDE_U + lastColumn
            edge(i, outer, outsideU, outsideU - 1f, 1f)
        }
    }

    private fun edge(i: Int, across: Float, outsideU: Float, insideU: Float, sign: Float) {
        corner(0, i, across, half, outsideU, path.v[i])
        corner(1, i, across, -half, insideU, path.v[i])
        corner(2, i + 1, across, -half, insideU, path.v[i + 1])
        corner(3, i + 1, across, half, outsideU, path.v[i + 1])
        quad.emit(path.acrossX * sign, path.acrossY * sign, path.acrossZ * sign)
    }

    private fun cap(i: Int, inward: Int, u: Float) {
        end(i, u - firstColumn, u - lastColumn, 0f, WingTexture.FIRST_V)
        val nx = path.x[i] - path.x[inward]
        val ny = path.y[i] - path.y[inward]
        val nz = path.z[i] - path.z[inward]
        val length = sqrt(nx * nx + ny * ny + nz * nz)
        quad.emit(nx / length, ny / length, nz / length)
    }

    // Closes a strip that stops partway down, lit like the outside so the step doesn't draw a dark line across the wing.
    private fun cut() {
        val i = path.last
        end(i, WingTexture.OUTSIDE_U + firstColumn, WingTexture.OUTSIDE_U + lastColumn, path.v[i], path.v[i] - 1f)
        quad.emit(path.normalX[i], path.normalY[i], path.normalZ[i])
    }

    private fun end(i: Int, innerU: Float, outerU: Float, outsideV: Float, insideV: Float) {
        corner(0, i, inner, half, innerU, outsideV)
        corner(1, i, outer, half, outerU, outsideV)
        corner(2, i, outer, -half, outerU, insideV)
        corner(3, i, inner, -half, innerU, insideV)
    }

    private fun corner(slot: Int, i: Int, across: Float, offset: Float, u: Float, v: Float) {
        quad.corner(
            slot,
            path.x[i] + path.acrossX * across + path.normalX[i] * offset,
            path.y[i] + path.acrossY * across + path.normalY[i] * offset,
            path.z[i] + path.acrossZ * across + path.normalZ[i] * offset,
            u,
            v,
        )
    }
}
