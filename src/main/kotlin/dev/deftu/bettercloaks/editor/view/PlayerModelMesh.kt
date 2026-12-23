package dev.deftu.bettercloaks.editor.view

import kotlin.math.cos

/**
 * Vanilla's player model in body space (model pixels, y down, z out of the back), with the outer
 * skin layer. [walk] poses it like vanilla; a renderer that draws vanilla's posed model copies
 * that model's poses into [parts] instead.
 */
class PlayerModelMesh {
    private val boxes = BoxEmitter()
    private val head = PartPose()
    private val body = PartPose()
    private val rightArm = PartPose(-ARM_X, ARM_Y)
    private val leftArm = PartPose(ARM_X, ARM_Y)
    private val rightLeg = PartPose(-LEG_X, LEG_Y)
    private val leftLeg = PartPose(LEG_X, LEG_Y)

    /** Head, body, right arm, left arm, right leg and left leg, in vanilla's `PlayerModel` order. */
    val parts = arrayOf(head, body, rightArm, leftArm, rightLeg, leftLeg)

    /**
     * Poses the limbs as vanilla's `HumanoidModel` does for a walk at phase [stride] (radians)
     * swinging by [swing], on a model that has just appeared (arm bob at its start). When [flying],
     * the head is up as in a glide. False when nothing moved.
     */
    fun walk(stride: Float, swing: Float, slim: Boolean, flying: Boolean): Boolean {
        val armY = if (slim) SLIM_ARM_Y else ARM_Y
        val step = cos(stride) * swing
        var moved = head.set(0f, 0f, 0f, if (flying) GLIDE_HEAD else 0f, 0f, 0f)
        moved = rightArm.set(-ARM_X, armY, 0f, -step, 0f, ARM_BOB) || moved
        moved = leftArm.set(ARM_X, armY, 0f, step, 0f, -ARM_BOB) || moved
        moved = rightLeg.set(-LEG_X, LEG_Y, 0f, step * LEG_SWING, LEG_TURN, LEG_TURN) || moved
        return leftLeg.set(LEG_X, LEG_Y, 0f, -step * LEG_SWING, -LEG_TURN, -LEG_TURN) || moved
    }

    fun emit(faces: FacePool, slim: Boolean) {
        part(faces, HEAD, HAT, head)
        part(faces, BODY, JACKET, body)
        part(faces, if (slim) SLIM_RIGHT_ARM else RIGHT_ARM, if (slim) SLIM_RIGHT_SLEEVE else RIGHT_SLEEVE, rightArm)
        part(faces, if (slim) SLIM_LEFT_ARM else LEFT_ARM, if (slim) SLIM_LEFT_SLEEVE else LEFT_SLEEVE, leftArm)
        part(faces, RIGHT_LEG, RIGHT_PANTS, rightLeg)
        part(faces, LEFT_LEG, LEFT_PANTS, leftLeg)
    }

    private fun part(faces: FacePool, inner: ModelCube, outer: ModelCube, pose: PartPose) {
        boxes.emit(faces, inner, pose, PreviewPart.BODY, true, 1, 0)
        boxes.emit(faces, outer, pose, PreviewPart.OVERLAY, true, 1, 0)
    }

    @Suppress("MagicNumber") // vanilla's PlayerModel boxes
    private companion object {
        const val ARM_X = 5f
        const val ARM_Y = 2f
        const val LEG_X = 1.9f
        const val LEG_Y = 12f
        const val HAT_GROWTH = 0.5f
        const val LAYER_GROWTH = 0.25f

        // HumanoidModel: legs swing 1.4 times as far as arms, stand turned out a little, and the
        // arms start their idle bob tilted out by 0.1.
        const val LEG_SWING = 1.4f
        const val LEG_TURN = 0.005f
        const val ARM_BOB = 0.1f
        const val GLIDE_HEAD = (-Math.PI / 4).toFloat()

        //? if >=1.21 {
        const val SLIM_ARM_Y = 2f
        //?} else {
        /*const val SLIM_ARM_Y = 2.5f
        *///?}

        val HEAD = ModelCube(0, 0, -4f, -8f, -4f, 8f, 8f, 8f)
        val HAT = ModelCube(32, 0, -4f, -8f, -4f, 8f, 8f, 8f, HAT_GROWTH)
        val BODY = ModelCube(16, 16, -4f, 0f, -2f, 8f, 12f, 4f)
        val JACKET = ModelCube(16, 32, -4f, 0f, -2f, 8f, 12f, 4f, LAYER_GROWTH)
        val RIGHT_ARM = ModelCube(40, 16, -3f, -2f, -2f, 4f, 12f, 4f)
        val RIGHT_SLEEVE = ModelCube(40, 32, -3f, -2f, -2f, 4f, 12f, 4f, LAYER_GROWTH)
        val LEFT_ARM = ModelCube(32, 48, -1f, -2f, -2f, 4f, 12f, 4f)
        val LEFT_SLEEVE = ModelCube(48, 48, -1f, -2f, -2f, 4f, 12f, 4f, LAYER_GROWTH)
        val SLIM_RIGHT_ARM = ModelCube(40, 16, -2f, -2f, -2f, 3f, 12f, 4f)
        val SLIM_RIGHT_SLEEVE = ModelCube(40, 32, -2f, -2f, -2f, 3f, 12f, 4f, LAYER_GROWTH)
        val SLIM_LEFT_ARM = ModelCube(32, 48, -1f, -2f, -2f, 3f, 12f, 4f)
        val SLIM_LEFT_SLEEVE = ModelCube(48, 48, -1f, -2f, -2f, 3f, 12f, 4f, LAYER_GROWTH)
        val RIGHT_LEG = ModelCube(0, 16, -2f, 0f, -2f, 4f, 12f, 4f)
        val RIGHT_PANTS = ModelCube(0, 32, -2f, 0f, -2f, 4f, 12f, 4f, LAYER_GROWTH)
        val LEFT_LEG = ModelCube(16, 48, -2f, 0f, -2f, 4f, 12f, 4f)
        val LEFT_PANTS = ModelCube(0, 48, -2f, 0f, -2f, 4f, 12f, 4f, LAYER_GROWTH)
    }
}
