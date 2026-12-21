package dev.deftu.bettercloaks.mixin;

//? if <1.21 {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.deftu.bettercloaks.source.SourcedCapes;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;

@Mixin(PlayerTabOverlay.class)
public class PlayerTabOverlayMixin {
    @ModifyExpressionValue(
        method = "render",
        at = @At(value = "INVOKE", target = "Ljava/lang/String;equals(Ljava/lang/Object;)Z", ordinal = 0),
        slice = @Slice(from = @At(value = "CONSTANT", args = "stringValue=Dinnerbone"))
    )
    private boolean bettercloaks$sourcedUpsideDown(boolean original, @Local Player player) {
        if (original || !(player instanceof AbstractClientPlayer)) return original;
        return SourcedCapes.upsideDown(player.getUuid());
    }

    // Vanilla only flips a Dinnerbone whose cape part is shown. Ours ignores that, as MinecraftCapes does.
    @ModifyExpressionValue(
        method = "render",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;isModelPartVisible(Lnet/minecraft/client/render/model/PlayerModelPart;)Z", ordinal = 0)
    )
    private boolean bettercloaks$ignoreCapePart(boolean original, @Local Player player) {
        if (original || !(player instanceof AbstractClientPlayer)) return original;
        return SourcedCapes.upsideDown(player.getUuid());
    }
}
*///?}
