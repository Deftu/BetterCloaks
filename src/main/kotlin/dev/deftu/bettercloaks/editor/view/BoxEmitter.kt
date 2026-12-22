package dev.deftu.bettercloaks.editor.view

/**
 * Turns vanilla model boxes into [TexelFace]s with vanilla's box UVs. The eight box corners are
 * placed once and copied into every face that uses them, so faces meet on identical edges.
 */
class BoxEmitter {
    private val box = FloatArray(BOX_CORNERS * 3)
    private val normal = FloatArray(3)
    private val columns = FloatArray(COLUMNS)

    /**
     * Adds the six faces of [cube] placed by [pose]. [scale] is texels per vanilla texture pixel;
     * [block] is the size in texels of the patches culled as one (0 for the whole face).
     */
    @Suppress("LongParameterList") // one box with its pose and texture, all plain values
    fun emit(faces: FacePool, cube: ModelCube, pose: PartPose, kind: Byte, skinTexture: Boolean, scale: Int, block: Int) {
        var x0 = cube.x - cube.inflate
        var x1 = cube.x + cube.width + cube.inflate
        val y0 = cube.y - cube.inflate
        val y1 = cube.y + cube.height + cube.inflate
        val z0 = cube.z - cube.inflate
        val z1 = cube.z + cube.depth + cube.inflate
        if (cube.mirror) {
            val t = x1
            x1 = x0
            x0 = t
        }

        for (i in 0 until BOX_CORNERS) {
            val bits = CORNER_BITS[i]
            pose.point(
                if (bits and 1 != 0) x1 else x0,
                if (bits and 2 != 0) y1 else y0,
                if (bits and 4 != 0) z1 else z0,
                box,
                i * 3,
            )
        }

        val us = fillColumns(cube.u.toFloat(), cube.depth, cube.width)
        val v = cube.v.toFloat()
        val flip = if (cube.mirror) -1f else 1f
        for (f in 0 until FACES) {
            val u1 = us[FACE_U[f * 2]] * scale
            val u2 = us[FACE_U[f * 2 + 1]] * scale
            val v1 = row(FACE_V[f * 2], v, cube) * scale
            val v2 = row(FACE_V[f * 2 + 1], v, cube) * scale
            pose.direction(FACE_NORMALS[f * 3] * flip, FACE_NORMALS[f * 3 + 1], FACE_NORMALS[f * 3 + 2], normal, 0)
            val face = faces.next()
            face.kind = kind
            face.skinTexture = skinTexture
            face.block = block
            corner(face, 0, FACE_VERTS[f * 4], u2, v1)
            corner(face, 1, FACE_VERTS[f * 4 + 1], u1, v1)
            corner(face, 2, FACE_VERTS[f * 4 + 2], u1, v2)
            corner(face, 3, FACE_VERTS[f * 4 + 3], u2, v2)
            face.flip = !outward(FACE_VERTS[f * 4], FACE_VERTS[f * 4 + 1], FACE_VERTS[f * 4 + 3])
            face.build()
        }
    }

    private fun corner(face: TexelFace, slot: Int, k: Int, u: Float, v: Float) {
        face.corner(slot, box[k * 3], box[k * 3 + 1], box[k * 3 + 2], u, v)
    }

    // Whether corners c0 → c1 and c0 → c3 turn round the normal the right way.
    private fun outward(c0: Int, c1: Int, c3: Int): Boolean {
        val ax = box[c1 * 3] - box[c0 * 3]
        val ay = box[c1 * 3 + 1] - box[c0 * 3 + 1]
        val az = box[c1 * 3 + 2] - box[c0 * 3 + 2]
        val bx = box[c3 * 3] - box[c0 * 3]
        val by = box[c3 * 3 + 1] - box[c0 * 3 + 1]
        val bz = box[c3 * 3 + 2] - box[c0 * 3 + 2]
        return (ay * bz - az * by) * normal[0] + (az * bx - ax * bz) * normal[1] + (ax * by - ay * bx) * normal[2] >= 0f
    }

    // Vanilla's u columns: u, u + d, u + d + w, u + d + 2w, u + 2d + w, u + 2d + 2w.
    private fun fillColumns(u: Float, d: Float, w: Float): FloatArray {
        columns[0] = u
        columns[1] = u + d
        columns[2] = u + d + w
        columns[3] = u + d + w + w
        columns[4] = u + d + w + d
        columns[5] = u + d + w + d + w
        return columns
    }

    private fun row(i: Int, v: Float, cube: ModelCube) = when (i) {
        0 -> v
        1 -> v + cube.depth
        else -> v + cube.depth + cube.height
    }

    private companion object {
        const val BOX_CORNERS = 8
        const val FACES = 6
        const val COLUMNS = 6

        // Vanilla's eight cube corners: bit 0 picks max x, bit 1 max y, bit 2 max z.
        val CORNER_BITS = intArrayOf(0, 1, 3, 2, 4, 5, 7, 6)

        // Vanilla's polygons in order: down (min y), up, west (min x), north (min z), east, south.
        val FACE_VERTS = intArrayOf(
            5, 4, 0, 1,
            2, 3, 7, 6,
            0, 4, 7, 3,
            1, 0, 3, 2,
            5, 1, 2, 6,
            4, 5, 6, 7,
        )
        val FACE_U = intArrayOf(1, 2, 2, 3, 0, 1, 1, 2, 2, 4, 4, 5)
        val FACE_V = intArrayOf(0, 1, 1, 0, 1, 2, 1, 2, 1, 2, 1, 2)
        val FACE_NORMALS = floatArrayOf(
            0f, -1f, 0f,
            0f, 1f, 0f,
            -1f, 0f, 0f,
            0f, 0f, -1f,
            1f, 0f, 0f,
            0f, 0f, 1f,
        )
    }
}
