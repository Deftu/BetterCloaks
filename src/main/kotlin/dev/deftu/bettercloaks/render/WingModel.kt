package dev.deftu.bettercloaks.render

//? if >=1.21 {
import dev.deftu.bettercloaks.config.BetterCloaksConfig
import dev.deftu.bettercloaks.core.elytra.WingSide
import net.minecraft.client.model.geom.ModelPart

class WingModel(leftWing: ModelPart, rightWing: ModelPart) {
    private val left = WingPart(leftWing, WingSide.LEFT)
    private val right = WingPart(rightWing, WingSide.RIGHT)

    /** Call after vanilla has posed the model, which every wearer shares. */
    fun show(wings: PlayerWings?, crouching: Boolean) {
        // The back leans before crouching wings open, and would swallow wings this close.
        val fitted = BetterCloaksConfig.settings.wings.fitted && !crouching
        left.show(wings, fitted)
        right.show(wings, fitted)
    }
}
//?}
