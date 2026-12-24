package dev.deftu.bettercloaks.api

//? if >=1.21.11 {
import net.minecraft.resources.Identifier as TextureId
//?} else {
/*import net.minecraft.resources.ResourceLocation as TextureId
*///?}

public sealed interface CapeAnswer {
    /** [hasElytra] is false when [texture] has nothing drawn on its elytra, which should then keep its usual texture. */
    public class Cape(public val texture: TextureId, public val hasElytra: Boolean) : CapeAnswer

    /** Better Cloaks has no cape for this player, so use whatever you'd show without it. */
    public data object None : CapeAnswer

    /** Better Cloaks has no cape for this player, and the user chose to hide Mojang's. */
    public data object Hidden : CapeAnswer
}
