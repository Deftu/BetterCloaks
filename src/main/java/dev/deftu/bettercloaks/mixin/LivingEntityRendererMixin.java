package dev.deftu.bettercloaks.mixin;

//? if <1.21.11 {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.deftu.bettercloaks.source.SourcedCapes;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;
//? if >=1.21 {
/^import com.llamalad7.mixinextras.injector.ModifyReturnValue;
^///?}

@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererMixin {
    // Vanilla only flips a Dinnerbone whose cape part is shown. Ours ignores that, as MinecraftCapes does.
    //? if >=1.21 {
    /^@ModifyReturnValue(method = "isEntityUpsideDown", at = @At("RETURN"))
    private static boolean bettercloaks$sourcedUpsideDown(boolean original, LivingEntity entity) {
        if (original || !(entity instanceof AbstractClientPlayer)) return original;
        return SourcedCapes.upsideDown(entity.getUUID());
    }
    ^///?} else {
    @ModifyExpressionValue(
        method = "applyRotation",
        at = @At(value = "INVOKE", target = "Ljava/lang/String;equals(Ljava/lang/Object;)Z", ordinal = 0),
        slice = @Slice(from = @At(value = "CONSTANT", args = "stringValue=Dinnerbone"))
    )
    private boolean bettercloaks$sourcedUpsideDown(boolean original, LivingEntity entity) {
        if (original || !(entity instanceof AbstractClientPlayer)) return original;
        return SourcedCapes.upsideDown(entity.getUuid());
    }

    @ModifyExpressionValue(
        method = "applyRotation",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;isModelPartVisible(Lnet/minecraft/client/render/model/PlayerModelPart;)Z")
    )
    private boolean bettercloaks$ignoreCapePart(boolean original, LivingEntity entity) {
        if (original || !(entity instanceof AbstractClientPlayer)) return original;
        return SourcedCapes.upsideDown(entity.getUuid());
    }
    //?}
}
*///?}
