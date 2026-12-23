package dev.deftu.bettercloaks.render

//? if >=1.21 {
import dev.deftu.bettercloaks.config.BetterCloaksConfig
import dev.deftu.bettercloaks.core.elytra.WingInputs
import dev.deftu.bettercloaks.core.elytra.WingLook
import dev.deftu.bettercloaks.core.physics.ClothLod
import dev.deftu.bettercloaks.core.physics.WearerPools
import net.minecraft.client.player.AbstractClientPlayer
import java.util.UUID

object WingSimulation {
    private val pools = WearerPools<UUID, PlayerWings>(::PlayerWings)

    val active: Boolean get() = BetterCloaksConfig.settings.wings.active

    @JvmStatic
    fun rocketPushed(player: AbstractClientPlayer) {
        if (active) pools.get(player.uuid, true).boost(player.tickCount)
    }

    /** Returns null when vanilla should pose and draw the wings. */
    fun step(id: UUID, inputs: WingInputs, distanceSq: Double): PlayerWings? {
        val style = BetterCloaksConfig.settings.wings
        val lod = CapeSimulation.lod(distanceSq)
        if (lod == ClothLod.FROZEN && style.look == WingLook.VANILLA) return null

        val inLevel = CapeSimulation.inLevel
        if (!inLevel) inputs.standStill()
        val now = System.nanoTime()
        pools.sweep(now)
        return pools.get(id, inLevel).also { it.update(now, inputs, style, lod) }
    }
}
//?}
