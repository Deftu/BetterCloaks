package dev.deftu.bettercloaks.core.physics

import kotlin.math.cos
import kotlin.math.sin

class ClothInputs {
    var gravityX = 0f
    var gravityY = 1f
    var gravityZ = 0f

    var windX = 0f
    var windY = 0f
    var windZ = 0f

    var backZ = 2f

    // Below legPivotY the collision plane leans back by legSlope (z per y), e.g. legs while crouching.
    var legPivotY = 12f
    var legSlope = 0f

    // Nothing hangs lower than this, e.g. a mount's back under a seated rider.
    var floorY = Float.POSITIVE_INFINITY

    // From 0, dry, to 1, all under water.
    var submersion = 0f

    fun setGravityForPitch(pitch: Float) {
        gravityX = 0f
        gravityY = cos(pitch)
        gravityZ = -sin(pitch)
    }
}
