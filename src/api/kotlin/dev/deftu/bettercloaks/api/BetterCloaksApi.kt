package dev.deftu.bettercloaks.api

import java.util.UUID
//? if >=1.21.11 {
import net.minecraft.client.renderer.entity.state.AvatarRenderState
//?}

/** Use it on the render thread. */
public interface BetterCloaksApi {
    /**
     * The cape Better Cloaks shows for a player, who doesn't have to be in the world. Players' own skins already have it,
     * so this is for models that get their skin another way. [hasMojangCape] matters when the user ranks Mojang above
     * other sources.
     *
     * The first call for a player starts the download, and the answer is as if they have no cape until it's done. Ask again
     * for every frame you draw: capes can be animated, and the texture of one that was replaced is gone.
     */
    public fun capeFor(uuid: UUID, name: String, hasMojangCape: Boolean): CapeAnswer

    /** Opens Better Cloaks' settings. */
    public fun openSettings()

    //? if >=1.21 {

    /** Lets [glow] draw on top of capes, following the cloth. */
    public fun registerGlow(glow: CapeGlow)
    //?}

    //? if >=1.21.11 {

    /**
     * Gives a player drawn from [state] cloth and moving elytra. Call it after putting the final skin and equipment on a
     * state of your own; the ones vanilla fills in from a player already have both.
     */
    public fun dress(state: AvatarRenderState, uuid: UUID)
    //?}
}
