package dev.deftu.bettercloaks.mixin;

//? if >=1.21 {
import dev.deftu.bettercloaks.render.ElytraPose;
import net.minecraft.client.model.geom.ModelPart;
//? if >=1.21.11 {
import net.minecraft.client.model.object.equipment.ElytraModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
//?} else {
/*import net.minecraft.client.model.ElytraModel;
import net.minecraft.world.entity.LivingEntity;
*///?}
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ElytraModel.class)
public class ElytraModelMixin {
    @Shadow @Final private ModelPart leftWing;
    @Shadow @Final private ModelPart rightWing;

    //? if >=1.21.11 {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
    private void bettercloaks$fitWings(HumanoidRenderState state, CallbackInfo ci) {
        ElytraPose.fit(leftWing, rightWing, state.isCrouching);
    }
    //?} else {
    /*@Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void bettercloaks$fitWings(LivingEntity entity, float walkPos, float walkSpeed, float age, float headYaw, float headPitch, CallbackInfo ci) {
        ElytraPose.lift(leftWing, rightWing, entity, walkSpeed);
        ElytraPose.fit(leftWing, rightWing, entity.isCrouching());
    }
    *///?}
}
//?}
