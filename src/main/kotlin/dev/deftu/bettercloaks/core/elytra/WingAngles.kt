package dev.deftu.bettercloaks.core.elytra

// Radians, with the signs vanilla's ModelPart takes.
class WingAngles {
    var pitch = 0f
        private set
    var yaw = 0f
        private set
    var roll = 0f
        private set

    /** Bend from root to tip, positive away from the wearer's back. */
    var flex = 0f

    internal fun turn(pitch: Float, yaw: Float, roll: Float) {
        this.pitch = pitch
        this.yaw = yaw
        this.roll = roll
    }
}
