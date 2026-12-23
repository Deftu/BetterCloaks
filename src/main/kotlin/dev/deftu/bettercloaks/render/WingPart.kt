package dev.deftu.bettercloaks.render

//? if >=1.21 {
import dev.deftu.bettercloaks.core.elytra.ElytraFit
import dev.deftu.bettercloaks.core.elytra.WingLook
import dev.deftu.bettercloaks.core.elytra.WingSide
import net.minecraft.client.model.geom.ModelPart

class WingPart(private val part: ModelPart, private val side: WingSide) {
    // A wing without cubes of its own is drawn by another mod.
    private val cube = part.cubes.firstOrNull()?.let { WingCube(part.cubes, it, side) }

    init {
        if (cube != null) part.cubes = listOf(cube)
    }

    fun show(wings: PlayerWings?, fitted: Boolean) {
        cube?.wings = wings
        if (wings != null) {
            val angles = wings.pose.of(side)
            part.setRotation(angles.pitch, angles.yaw, angles.roll)
        }

        place(if (fitted) ElytraFit.folded(part.zRot) else 0f, pull(wings))
    }

    private fun place(fit: Float, pull: Float) {
        // 1.21.1 never puts x and z back itself, so they're set even when there's nothing to change.
        part.x = part.initialPose.x - side.outward * fit * ElytraFit.SPREAD
        part.y += fit * ElytraFit.DROP
        part.z = part.initialPose.z - fit * pull
        part.xRot -= fit * ElytraFit.TUCK
    }

    // Thinner wings go in less far: their outside stays where vanilla's is, clear of the back.
    private fun pull(wings: PlayerWings?): Float {
        if (wings == null || wings.style.look == WingLook.VANILLA) return ElytraFit.PULL
        return ElytraFit.PULL - (VANILLA_THICKNESS - wings.style.thickness) / 2
    }

    private companion object {
        // Vanilla's wing box is 2 thick and grown by 1 on both sides.
        const val VANILLA_THICKNESS = 4f
    }
}
//?}
