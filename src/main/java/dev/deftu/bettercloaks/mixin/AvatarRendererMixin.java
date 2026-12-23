package dev.deftu.bettercloaks.mixin;

//? if >=1.21.11 {
import dev.deftu.bettercloaks.render.ModernCapeRenderer;
import dev.deftu.bettercloaks.render.ModernWings;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public class AvatarRendererMixin {
    @Inject(
        method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
        at = @At("TAIL")
    )
    private void bettercloaks$extractWorn(Avatar entity, AvatarRenderState state, float partialTicks, CallbackInfo ci) {
        ModernCapeRenderer.extract(entity, state);
        ModernWings.extract(entity, state);
    }
}
//?}
