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

    // The head's turn from the body and its nod, in radians as the game's head model has them.
    var headYaw = 0f
    var headPitch = 0f

    // From 0, dry, to 1, all under water.
    var submersion = 0f

    // Turned over like vanilla's Dinnerbone. Gravity turns with the wearer, so the cape still hangs towards the
    // feet; only motion and wind, which come from the world, are mapped through the flip.
    var upsideDown = false

    fun setGravityForPitch(pitch: Float) {
        gravityX = 0f
        gravityY = cos(pitch)
        gravityZ = -sin(pitch)
    }
}
