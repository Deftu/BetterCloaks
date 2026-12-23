package dev.deftu.bettercloaks.editor.view

import dev.deftu.bettercloaks.core.elytra.ElytraFit

/**
 * Vanilla's elytra folded at rest on a standing player or spread to glide, in body space, textured
 * from the cape layout. At rest each wing reaches past the spine and into the torso, so what another part hides is
 * cut away to keep the hover outline off it.
 */
class ElytraMesh {
    internal val left = PartPose()
    internal val right = PartPose()
    private var scale = 0
    private var solidBody = true
    private var faces: FacePool? = null

    init {
        pose(fitted = false, flying = false)
    }

    /** Seats the wings as the game does with [ElytraFit] on or off, which spread wings never use; false when nothing changed. */
    fun pose(fitted: Boolean, flying: Boolean): Boolean {
        if (flying) return place(WING_X, 0f, LAYER_Z, GLIDE_PITCH, GLIDE_ROLL)
        val x = if (fitted) WING_X + ElytraFit.SPREAD else WING_X
        val y = if (fitted) ElytraFit.DROP else 0f
        val z = if (fitted) LAYER_Z - ElytraFit.PULL else LAYER_Z
        val tilt = if (fitted) TILT - ElytraFit.TUCK else TILT
        return place(x, y, z, tilt, TILT)
    }

    private fun place(x: Float, y: Float, z: Float, pitch: Float, roll: Float): Boolean {
        if (!left.set(x, y, z, pitch, 0f, -roll)) return false
        right.set(-x, y, z, pitch, 0f, roll)
        faces = null
        return true
    }

    /** The wings, without the body, which only hides them when it's [solidBody]. [scale] is cape texels per vanilla pixel. */
    @Suppress("LongParameterList") // the preview's shared scratch objects
    fun emit(draw: DrawList, view: ViewProjection, source: TexelSource, scratch: FaceScratch, scale: Int, solidBody: Boolean) {
        if (scale != this.scale || solidBody != this.solidBody) {
            this.scale = scale
            this.solidBody = solidBody
            faces = null
        }

        val current = faces ?: wings(FacePool()) { if (solidBody) it.add(TORSO, PartPose()) }.also { faces = it }
        for (i in 0 until current.count) current[i].emit(draw, view, source, scratch)
    }

    // Each wing loses what lies inside the other wing and whatever [obstacles] adds.
    private fun wings(into: FacePool, obstacles: (SolidCut) -> Unit): FacePool {
        val boxes = BoxEmitter()
        val start = into.count
        boxes.emit(into, LEFT_WING, left, PreviewPart.ELYTRA, false, scale, scale)
        val middle = into.count
        boxes.emit(into, RIGHT_WING, right, PreviewPart.ELYTRA, false, scale, scale)
        val forLeft = SolidCut().apply { add(RIGHT_WING, right) }
        obstacles(forLeft)
        val forRight = SolidCut().apply { add(LEFT_WING, left) }
        obstacles(forRight)
        for (i in start until middle) into[i].cut(forLeft)
        for (i in middle until into.count) into[i].cut(forRight)
        return into
    }

    @Suppress("MagicNumber") // vanilla's ElytraModel boxes
    internal companion object {
        /** How vanilla holds each wing in a level glide. */
        const val GLIDE_PITCH = (Math.PI / 9).toFloat()
        const val GLIDE_ROLL = (Math.PI / 2).toFloat()

        /** The same on a player who stands. */
        const val TILT = (Math.PI / 12).toFloat()

        private const val WING_X = 5f

        // WingsLayer pushes the wings 0.125 blocks back before drawing.
        private const val LAYER_Z = 2f
        private const val GROWTH = 1f

        private val LEFT_WING = ModelCube(22, 0, -10f, 0f, 0f, 10f, 20f, 2f, GROWTH)
        private val RIGHT_WING = ModelCube(22, 0, 0f, 0f, 0f, 10f, 20f, 2f, GROWTH, mirror = true)
        private val TORSO = ModelCube(16, 16, -4f, 0f, -2f, 8f, 12f, 4f)
    }
}
