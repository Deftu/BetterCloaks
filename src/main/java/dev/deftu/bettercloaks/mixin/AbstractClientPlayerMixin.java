package dev.deftu.bettercloaks.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.deftu.bettercloaks.source.SourcedCapes;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
//? if >=1.21.11 {
import net.minecraft.world.entity.player.PlayerSkin;
//?} else if >=1.21 {
/*import net.minecraft.client.resources.PlayerSkin;
*///?} else {
/*import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
*///?}

@Mixin(AbstractClientPlayer.class)
public class AbstractClientPlayerMixin {
    //? if >=1.21 {
    @ModifyReturnValue(method = "getSkin", at = @At("RETURN"))
    private PlayerSkin bettercloaks$sourcedCape(PlayerSkin original) {
    //?} else {
    /*@ModifyReturnValue(method = "getCapeTextureLocation", at = @At("RETURN"))
    private @Nullable ResourceLocation bettercloaks$sourcedCape(@Nullable ResourceLocation original) {
    *///?}
        return SourcedCapes.apply((AbstractClientPlayer) (Object) this, original);
    }
}
