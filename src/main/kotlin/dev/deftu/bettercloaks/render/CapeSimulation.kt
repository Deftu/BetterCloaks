package dev.deftu.bettercloaks.render

import dev.deftu.bettercloaks.config.BetterCloaksConfig
import dev.deftu.bettercloaks.core.physics.BodySpace
import dev.deftu.bettercloaks.core.physics.ClothInputs
import dev.deftu.bettercloaks.core.physics.ClothLod
import dev.deftu.bettercloaks.core.physics.ClothPool
import dev.deftu.bettercloaks.core.physics.WindField
import dev.deftu.bettercloaks.source.SourcedCapes
import java.util.UUID
import kotlin.math.tan

object CapeSimulation {
    // Matches the body tilt every supported version gives a crouching humanoid.
    private const val CROUCH_PITCH = 0.5f
    // The legs stay upright while the body leans, so in body space their backs slope towards the front.
    private val CROUCH_LEG_SLOPE = -tan(CROUCH_PITCH)
    private const val SWEEP_INTERVAL_NANOS = 1_000_000_000L
    private const val FORGET_AFTER_NANOS = 30_000_000_000L
    private const val NANOS_PER_SECOND = 1e9f
    private const val DEG_TO_RAD = (Math.PI / 180.0).toFloat()
    private const val PRONE = 90f

    // A seated rider's hips; below this the cape rests on the mount.
    private const val SEAT_Y = 12f

    private const val MAX_PREVIEWS = 16

    private val pool = ClothPool<UUID>()

    // Previews turn a player to face the mouse, so they need a cloth the world's movement doesn't pull on.
    private val previews = ClothPool<UUID>(MAX_PREVIEWS)
    private val inputs = ClothInputs()
    private val wind = FloatArray(2)
    private val scratch = FloatArray(3)
    private val startNanos = System.nanoTime()
    private var lastSweep = 0L

    /** True while the level's own entities are drawn. Any other time, a drawn player is a preview. */
    @JvmStatic
    var inLevel = false

    // Model-space pitch, in radians, that the renderer's setupRotations gives a gliding or swimming player.
    fun glidePitch(flyScale: Float, viewPitch: Float) = flyScale * (PRONE + viewPitch) * DEG_TO_RAD

    fun swimPitch(swimAmount: Float, inWater: Boolean, viewPitch: Float) =
        swimAmount * (if (inWater) PRONE + viewPitch else PRONE) * DEG_TO_RAD

    // Position in blocks, yaw in degrees, bodyPitch in radians on top of any crouch. upsideDown is true only
    // when the renderer really turns the model over. Returns null when the mod is off and vanilla should draw.
    @Suppress("LongParameterList") // one wearer's pose, read straight from the game each frame
    fun step(
        id: UUID,
        x: Double,
        y: Double,
        z: Double,
        bodyYaw: Float,
        bodyPitch: Float,
        crouching: Boolean,
        upsideDown: Boolean,
        submersion: Float,
        riding: Boolean,
        distanceSq: Double,
    ): CapeGeometry? {
        val settings = BetterCloaksConfig.settings
        if (!settings.enabled) return null

        val now = System.nanoTime()
        if (now - lastSweep > SWEEP_INTERVAL_NANOS) {
            lastSweep = now
            pool.sweep(now - FORGET_AFTER_NANOS)
            previews.sweep(now - FORGET_AFTER_NANOS)
        }

        val style = settings.style
        val pitch = bodyPitch + if (crouching) CROUCH_PITCH else 0f
        inputs.setGravityForPitch(pitch)
        inputs.upsideDown = upsideDown
        inputs.legSlope = if (crouching) CROUCH_LEG_SLOPE else 0f
        inputs.floorY = if (riding) SEAT_Y else Float.POSITIVE_INFINITY
        inputs.submersion = submersion
        WindField.sample((now - startNanos) / NANOS_PER_SECOND, settings.windStrength * (1f - submersion), wind)
        val yaw = if (inLevel) bodyYaw else 0f
        BodySpace.worldToBody(yaw, pitch, upsideDown, wind[0], 0f, wind[1], scratch)
        inputs.windX = scratch[0]
        inputs.windY = scratch[1]
        inputs.windZ = scratch[2]

        val lod = if (inLevel) ClothLod.of(distanceSq, settings.fullDetailDistance, settings.motionDistance) else ClothLod.FULL
        val wearer = if (inLevel) pool.get(id) else previews.get(id)
        val cloth = if (inLevel) {
            wearer.update(now, x, y, z, yaw, pitch, lod, style, inputs)
        } else {
            wearer.update(now, 0.0, 0.0, 0.0, yaw, pitch, lod, style, inputs)
        }

        val geometry = wearer.attachment as? CapeGeometry ?: CapeGeometry(cloth, style).also { wearer.attachment = it }
        geometry.cloth = cloth
        geometry.style = style
        geometry.fine = lod == ClothLod.FULL
        geometry.glint = SourcedCapes.glint(id)
        geometry.translucent = SourcedCapes.translucent(id)
        return geometry
    }
}
