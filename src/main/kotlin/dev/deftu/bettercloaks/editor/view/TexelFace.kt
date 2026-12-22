package dev.deftu.bettercloaks.editor.view

import kotlin.math.abs

/** One textured quad laid out as texels. The texture must be axis-aligned on it: one side along u, the other along v. */
class TexelFace {
    var kind = PreviewPart.BODY
    var skinTexture = true

    /** Texels per side of the patches that are culled as one; 0 for a single patch. */
    var block = 0

    /** True when corners 0 to 3 wind the other way round the normal. */
    var flip = false

    private val p = FloatArray(12)
    private val uv = FloatArray(8)

    private val a = TexelAxis()
    private val b = TexelAxis()
    private var aIsU = true
    private var grid = FloatArray(INITIAL_CORNERS * 3)

    // Cells cut by obstacles; only static faces have them.
    private var states: ByteArray? = null
    private var firstPiece = IntArray(0)
    private var lastPiece = IntArray(0)
    private var pieceStart = IntArray(1)
    private var pieceData = FloatArray(0)

    @Suppress("LongParameterList") // one corner, all plain values
    fun corner(c: Int, x: Float, y: Float, z: Float, u: Float, v: Float) {
        p[c * 3] = x
        p[c * 3 + 1] = y
        p[c * 3 + 2] = z
        uv[c * 2] = u
        uv[c * 2 + 1] = v
    }

    /** Places the texel corners. Allocates only when the face has more texels than ever before. */
    fun build() {
        states = null
        val dua = abs(uv[2] - uv[0])
        val dva = abs(uv[3] - uv[1])
        val dub = abs(uv[6] - uv[0])
        val dvb = abs(uv[7] - uv[1])
        aIsU = dua + dvb >= dva + dub
        if (aIsU) {
            a.set(uv[0], uv[2])
            b.set(uv[1], uv[7])
        } else {
            a.set(uv[1], uv[3])
            b.set(uv[0], uv[6])
        }

        val corners = (a.cells + 1) * (b.cells + 1)
        if (grid.size < corners * 3) grid = FloatArray(maxOf(corners * 3, grid.size * 2))
        val aw0 = a.w0
        val aw1 = a.w1
        val bw0 = b.w0
        val bw1 = b.w1
        var g = 0
        for (j in 0..b.cells) {
            for (i in 0..a.cells) {
                for (k in 0 until 3) {
                    grid[g + k] = (p[k] * aw0[i] + p[3 + k] * aw1[i]) * bw0[j] + (p[9 + k] * aw0[i] + p[6 + k] * aw1[i]) * bw1[j]
                }

                g += 3
            }
        }
    }

    /** Drops the parts of the face inside [solids]; call after [build], for faces built once. */
    fun cut(solids: SolidCut) {
        if (solids.isEmpty) return
        val cells = a.cells * b.cells
        val cellStates = ByteArray(cells)
        val first = IntArray(cells)
        val last = IntArray(cells)
        val pieces = ArrayList<FloatArray>()
        val found = ArrayList<FloatArray>()
        val poly = FloatArray(4 * SolidCut.STRIDE)
        for (r in 0 until b.cells) {
            for (c in 0 until a.cells) {
                cellCorner(poly, 0, c, r)
                cellCorner(poly, 1, c + 1, r)
                cellCorner(poly, 2, c + 1, r + 1)
                cellCorner(poly, 3, c, r + 1)
                val cell = r * a.cells + c
                var state = solids.classify(poly)
                if (state == SolidCut.PARTIAL) {
                    found.clear()
                    solids.cut(poly.copyOf(), found)
                    if (found.isEmpty()) state = SolidCut.INSIDE
                    first[cell] = pieces.size
                    pieces += found
                    last[cell] = pieces.size
                }

                cellStates[cell] = state.toByte()
            }
        }

        pieceStart = IntArray(pieces.size + 1)
        for (i in pieces.indices) pieceStart[i + 1] = pieceStart[i] + pieces[i].size / SolidCut.STRIDE
        pieceData = FloatArray(pieceStart[pieces.size] * SolidCut.STRIDE)
        for (i in pieces.indices) pieces[i].copyInto(pieceData, pieceStart[i] * SolidCut.STRIDE)
        firstPiece = first
        lastPiece = last
        states = cellStates
    }

    private fun cellCorner(poly: FloatArray, slot: Int, i: Int, j: Int) {
        val g = (j * (a.cells + 1) + i) * 3
        val o = slot * SolidCut.STRIDE
        poly[o] = grid[g]
        poly[o + 1] = grid[g + 1]
        poly[o + 2] = grid[g + 2]
        poly[o + 3] = u(i, j)
        poly[o + 4] = v(i, j)
    }

    private fun u(i: Int, j: Int) = if (aIsU) a.coord[i] else b.coord[j]

    private fun v(i: Int, j: Int) = if (aIsU) b.coord[j] else a.coord[i]

    fun emit(draw: DrawList, view: ViewProjection, source: TexelSource, scratch: FaceScratch) {
        val stride = a.cells + 1
        val corners = stride * (b.cells + 1)
        scratch.ensureCorners(corners)
        val sx = scratch.x
        val sy = scratch.y
        val sd = scratch.depth
        for (g in 0 until corners) {
            val x = grid[g * 3]
            val y = grid[g * 3 + 1]
            val z = grid[g * 3 + 2]
            sx[g] = view.x(x, z)
            sy[g] = view.y(x, y, z)
            sd[g] = view.depth(x, y, z)
        }

        val bw = if (block > 0) block else a.cells
        val bh = if (block > 0) block else b.cells
        scratch.ensureCells(bw * bh, bw)
        var r0 = 0
        while (r0 < b.cells) {
            val r1 = minOf(r0 + bh, b.cells)
            var c0 = 0
            while (c0 < a.cells) {
                val c1 = minOf(c0 + bw, a.cells)
                patch(draw, view, source, scratch, c0, c1, r0, r1)
                c0 = c1
            }

            r0 = r1
        }
    }

    @Suppress("LongParameterList") // one block of one face
    private fun patch(draw: DrawList, view: ViewProjection, source: TexelSource, scratch: FaceScratch, c0: Int, c1: Int, r0: Int, r1: Int) {
        val width = c1 - c0
        val keys = scratch.keys
        val cellStates = states
        for (r in r0 until r1) {
            for (c in c0 until c1) {
                val state = if (cellStates == null) SolidCut.OUTSIDE else cellStates[r * a.cells + c].toInt()
                keys[(r - r0) * width + (c - c0)] = when (state) {
                    SolidCut.INSIDE -> TexelSource.SKIP
                    SolidCut.PARTIAL -> TexelSource.PARTIAL
                    else -> colourKey(source, c, r)
                }
            }
        }

        draw.beginPatch()
        for (r in r0 until r1) {
            var c = c0
            while (c < c1) {
                val key = keys[(r - r0) * width + (c - c0)]
                if (key == TexelSource.SKIP) {
                    c++
                    continue
                }

                if (key == TexelSource.PARTIAL) {
                    pieces(draw, view, r * a.cells + c)
                    c++
                    continue
                }

                var end = c + 1
                while (end < c1 && keys[(r - r0) * width + (end - c0)] == key) end++
                strip(draw, scratch, c, end, r, r0, r1, c0, width)
                c = end
            }
        }

        val stride = a.cells + 1
        val ga = r0 * stride + c0
        val gb = r0 * stride + c1
        val gc = r1 * stride + c1
        val gd = r1 * stride + c0
        val sx = scratch.x
        val sy = scratch.y
        val cross = (sx[gc] - sx[ga]) * (sy[gd] - sy[gb]) - (sy[gc] - sy[ga]) * (sx[gd] - sx[gb])
        draw.endPatch(if (flip) cross > 0f else cross < 0f)
    }

    private fun colourKey(source: TexelSource, c: Int, r: Int): Int {
        val ac = a.texel[c]
        val br = b.texel[r]
        return if (aIsU) source.key(skinTexture, ac, br) else source.key(skinTexture, br, ac)
    }

    // A run of cells c0 until c1 on row r, with every corner a neighbouring row or block edge uses.
    @Suppress("LongParameterList") // one run inside one patch
    private fun strip(
        draw: DrawList,
        scratch: FaceScratch,
        start: Int,
        end: Int,
        r: Int,
        r0: Int,
        r1: Int,
        c0: Int,
        width: Int,
    ) {
        val topV = scratch.topVertex
        val topC = scratch.topColumn
        val botV = scratch.bottomVertex
        val botC = scratch.bottomColumn
        var t = 0
        var bCount = 0
        for (k in start..end) {
            if (k == start || k == end || r == r0 || breaks(scratch.keys, r - 1 - r0, k - c0, width)) {
                topV[t] = vertex(draw, scratch, k, r)
                topC[t++] = k
            }

            if (k == start || k == end || r == r1 - 1 || breaks(scratch.keys, r + 1 - r0, k - c0, width)) {
                botV[bCount] = vertex(draw, scratch, k, r + 1)
                botC[bCount++] = k
            }
        }

        var i = 0
        var j = 0
        while (i < t - 1 || j < bCount - 1) {
            if (j == bCount - 1 || (i < t - 1 && topC[i + 1] <= botC[j + 1])) {
                draw.triangle(topV[i], topV[i + 1], botV[j])
                i++
            } else {
                draw.triangle(topV[i], botV[j + 1], botV[j])
                j++
            }
        }
    }

    // Whether row `row` of the patch changes texel at column boundary k (0 and width are patch edges).
    private fun breaks(keys: IntArray, row: Int, k: Int, width: Int): Boolean {
        if (k == 0 || k == width) return true
        val left = keys[row * width + k - 1]
        val right = keys[row * width + k]
        return left != right || left == TexelSource.PARTIAL
    }

    private fun vertex(draw: DrawList, scratch: FaceScratch, i: Int, j: Int): Int {
        val g = j * (a.cells + 1) + i
        return draw.vertex(scratch.x[g], scratch.y[g], scratch.depth[g], u(i, j), v(i, j), kind)
    }

    private fun pieces(draw: DrawList, view: ViewProjection, cell: Int) {
        for (piece in firstPiece[cell] until lastPiece[cell]) {
            val from = pieceStart[piece]
            val to = pieceStart[piece + 1]
            var first = -1
            var previous = -1
            for (k in from until to) {
                val o = k * SolidCut.STRIDE
                val x = pieceData[o]
                val y = pieceData[o + 1]
                val z = pieceData[o + 2]
                val vertex = draw.vertex(view.x(x, z), view.y(x, y, z), view.depth(x, y, z), pieceData[o + 3], pieceData[o + 4], kind)
                if (first < 0) {
                    first = vertex
                } else if (previous != first) {
                    draw.triangle(first, previous, vertex)
                }

                previous = vertex
            }
        }
    }

    private companion object {
        const val INITIAL_CORNERS = 64
    }
}
