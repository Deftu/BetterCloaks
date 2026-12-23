package dev.deftu.bettercloaks.core.elytra

class WingInputs {
    // Position in blocks, yaw in degrees (Minecraft's bodyRot), age in ticks.
    var x = 0.0
    var y = 0.0
    var z = 0.0
    var bodyYaw = 0f
    var age = 0

    // The left wing as vanilla poses it, in radians. The right one mirrors yaw and roll.
    var pitch = 0f
    var yaw = 0f
    var roll = 0f

    // Vanilla's limb swing speed: 0 still, about 1 at a sprint.
    var walkSpeed = 0f

    // How far into the gliding and swimming poses the wearer is, from 0 to 1.
    var glide = 0f
    var swim = 0f

    var gliding = false
    var boosting = false
    var onGround = true
    var crouching = false
    var riding = false

    /** For previews, which show a player standing still whatever the real one is doing. */
    fun standStill() {
        x = 0.0
        y = 0.0
        z = 0.0
        bodyYaw = 0f
        walkSpeed = 0f
        gliding = false
        onGround = true
    }
}
