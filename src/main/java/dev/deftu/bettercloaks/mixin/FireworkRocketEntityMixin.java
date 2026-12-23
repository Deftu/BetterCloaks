package dev.deftu.bettercloaks.mixin;

//? if >=1.21 {
import dev.deftu.bettercloaks.render.WingSimulation;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FireworkRocketEntity.class)
public class FireworkRocketEntityMixin {
    @Shadow private @Nullable LivingEntity attachedToEntity;

    @Inject(method = "tick", at = @At("TAIL"))
    private void bettercloaks$pushWings(CallbackInfo ci) {
        // The integrated server's rockets carry a ServerPlayer, so this only passes on the client thread.
        if (attachedToEntity instanceof AbstractClientPlayer player) WingSimulation.rocketPushed(player);
    }
}
//?}
