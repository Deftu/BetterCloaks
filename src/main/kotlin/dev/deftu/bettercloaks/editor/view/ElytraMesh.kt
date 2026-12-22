package dev.deftu.bettercloaks.editor.view

/**
 * Vanilla's elytra folded at rest on a standing player, in body space, textured from the cape
 * layout. At rest each wing reaches past the spine and into the torso, so what another part hides is
 * cut away to keep the hover outline off it.
 */
class ElytraMesh {
    private val left = PartPose(WING_X, 0f, LAYER_Z).apply { rotate(TILT, 0f, -TILT) }
    private val right = PartPose(-WING_X, 0f, LAYER_Z).apply { rotate(TILT, 0f, TILT) }
    private var scale = 0
    private var solidBody = true
    private var faces: FacePool? = null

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
    private companion object {
        const val WING_X = 5f

        // WingsLayer pushes the wings 0.125 blocks back before drawing.
        const val LAYER_Z = 2f
        const val TILT = (Math.PI / 12).toFloat()
        const val GROWTH = 1f

        val LEFT_WING = ModelCube(22, 0, -10f, 0f, 0f, 10f, 20f, 2f, GROWTH)
        val RIGHT_WING = ModelCube(22, 0, 0f, 0f, 0f, 10f, 20f, 2f, GROWTH, mirror = true)
        val TORSO = ModelCube(16, 16, -4f, 0f, -2f, 8f, 12f, 4f)
    }
}
