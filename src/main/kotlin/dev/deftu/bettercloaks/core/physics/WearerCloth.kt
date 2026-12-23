package dev.deftu.bettercloaks.core.physics

class WearerCloth : Wearer {
    var cloth: Cloth? = null
        private set

    // The grid for the other level of detail, kept so walking back and forth across the border doesn't rebuild it.
    private var spare: Cloth? = null

    override var lastSeenNanos = 0L
        private set

    var attachment: Any? = null

    private var lastX = 0.0
    private var lastY = 0.0
    private var lastZ = 0.0
    private var lastYaw = 0f
    private var lastUpsideDown = false
    private val scratch = FloatArray(3)

    // Position in blocks, yaw in degrees (Minecraft's bodyRot), pitch in radians.
    fun update(
        nowNanos: Long,
        x: Double,
        y: Double,
        z: Double,
        bodyYawDeg: Float,
        pitch: Float,
        lod: ClothLod,
        style: CapeStyle,
        inputs: ClothInputs,
    ): Cloth {
        val cols = if (lod == ClothLod.FULL || style.model == MotionModel.CHAIN) style.cols else ClothLod.reducedCols(style.cols)
        val rows = if (lod == ClothLod.FULL || style.model == MotionModel.CHAIN) style.rows else ClothLod.reducedRows(style.rows)
        val previous = cloth
        val current = resized(previous, cols, rows)
        val elapsed = (nowNanos - lastSeenNanos) / NANOS_PER_SECOND
        val dx = ((x - lastX) * PX_PER_BLOCK).toFloat()
        val dy = ((y - lastY) * PX_PER_BLOCK).toFloat()
        val dz = ((z - lastZ) * PX_PER_BLOCK).toFloat()
        if (previous == null || elapsed > STALE_SECONDS || inputs.upsideDown != lastUpsideDown) {
            current.reset(inputs, style)
        } else if (lod != ClothLod.FROZEN) {
            var yawDelta = (bodyYawDeg - lastYaw) % FULL_TURN
            if (yawDelta > HALF_TURN) yawDelta -= FULL_TURN
            if (yawDelta < -HALF_TURN) yawDelta += FULL_TURN
            BodySpace.worldToBody(bodyYawDeg, pitch, inputs.upsideDown, dx, dy, dz, scratch)
            // Flipped, the body's y axis points up the world's, so the turn reverses too.
            if (inputs.upsideDown) yawDelta = -yawDelta
            // A jump this long is a teleport or a slow frame at speed. Either way the last frame's motion fits better.
            if (dx * dx + dy * dy + dz * dz <= JUMP_PX * JUMP_PX) {
                current.applyMotion(yawDelta * DEG_TO_RAD, scratch[0], scratch[1], scratch[2], elapsed, style)
            }

            current.advance(elapsed, style, inputs)
        }

        lastSeenNanos = nowNanos
        lastX = x
        lastY = y
        lastZ = z
        lastYaw = bodyYawDeg
        lastUpsideDown = inputs.upsideDown
        return current
    }

    private fun resized(current: Cloth?, cols: Int, rows: Int): Cloth {
        if (current != null && current.cols == cols && current.rows == rows) return current
        val other = spare
        val next = if (other != null && other.cols == cols && other.rows == rows) other else Cloth(cols, rows)
        if (current != null) next.copyFrom(current)
        spare = current
        cloth = next
        return next
    }

    companion object {
        const val JUMP_PX = 64f

        // Unseen for this long (culled, off screen) restarts from rest instead of whipping.
        const val STALE_SECONDS = 0.5f

        private const val NANOS_PER_SECOND = 1e9f
        private const val PX_PER_BLOCK = 16.0
        private const val FULL_TURN = 360f
        private const val HALF_TURN = 180f
    }
}
