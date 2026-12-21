package dev.deftu.bettercloaks.mixin;

//? if >=1.21.11 {
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.deftu.bettercloaks.source.SourcedCapes;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AvatarRenderer.class)
public class AvatarRendererUpsideDownMixin {
    // The tab list asks this directly.
    @ModifyReturnValue(method = "isPlayerUpsideDown", at = @At("RETURN"))
    private static boolean bettercloaks$sourcedUpsideDown(boolean original, Player player) {
        if (original || !(player instanceof AbstractClientPlayer)) return original;
        return SourcedCapes.upsideDown(player.getUUID());
    }

    // The world asks this, which hides vanilla's flip when the cape part is off. Ours ignores that, as MinecraftCapes does.
    @ModifyReturnValue(method = "isEntityUpsideDown(Lnet/minecraft/world/entity/Avatar;)Z", at = @At("RETURN"))
    private boolean bettercloaks$sourcedUpsideDownInWorld(boolean original, Avatar avatar) {
        if (original || !(avatar instanceof AbstractClientPlayer)) return original;
        return SourcedCapes.upsideDown(avatar.getUUID());
    }
}
//?}
