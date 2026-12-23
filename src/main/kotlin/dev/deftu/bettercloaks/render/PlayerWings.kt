package dev.deftu.bettercloaks.render

//? if >=1.21 {
import dev.deftu.bettercloaks.core.elytra.WingAnimator
import dev.deftu.bettercloaks.core.elytra.WingFeelPreset
import dev.deftu.bettercloaks.core.elytra.WingInputs
import dev.deftu.bettercloaks.core.elytra.WingPose
import dev.deftu.bettercloaks.core.elytra.WingStyle
import dev.deftu.bettercloaks.core.physics.ClothLod
import dev.deftu.bettercloaks.core.physics.Wearer

class PlayerWings : Wearer {
    private val animator = WingAnimator()
    private var boostedAt = NEVER

    val pose: WingPose get() = animator.pose
    override val lastSeenNanos: Long get() = animator.lastSeenNanos

    var style = WingStyle.VANILLA
        private set
    var fine = true
        private set

    fun boost(age: Int) {
        boostedAt = age
    }

    fun update(nowNanos: Long, inputs: WingInputs, style: WingStyle, lod: ClothLod) {
        this.style = style
        fine = lod == ClothLod.FULL
        // The rocket may tick before or after its player.
        inputs.boosting = inputs.gliding && inputs.age - boostedAt in 0..1
        animator.update(nowNanos, inputs, if (lod == ClothLod.FROZEN) WingFeelPreset.VANILLA.feel else style.feel)
    }

    private companion object {
        const val NEVER = -2
    }
}
//?}
