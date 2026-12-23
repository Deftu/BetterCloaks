package dev.deftu.bettercloaks.mixin;

//? if >=1.21 {
import dev.deftu.bettercloaks.render.PlayerWings;
import dev.deftu.bettercloaks.render.WingModel;
import net.minecraft.client.model.geom.ModelPart;
//? if >=1.21.11 {
import net.minecraft.client.model.object.equipment.ElytraModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
//?} else {
/*import dev.deftu.bettercloaks.render.ImmediateWings;
import net.minecraft.client.model.ElytraModel;
import net.minecraft.world.entity.LivingEntity;
*///?}
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ElytraModel.class)
public class ElytraModelMixin {
    @Shadow @Final private ModelPart leftWing;
    @Shadow @Final private ModelPart rightWing;

    @Unique
    private @Nullable WingModel bettercloaks$model;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void bettercloaks$wrapWings(ModelPart root, CallbackInfo ci) {
        bettercloaks$model = new WingModel(leftWing, rightWing);
    }

    //? if >=1.21.11 {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
    private void bettercloaks$poseWings(HumanoidRenderState state, CallbackInfo ci) {
        PlayerWings wings = state instanceof AvatarRenderState avatar ? avatar.bettercloaks$getWings() : null;
        boolean crouching = state.isCrouching;
    //?} else {
    /*@Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void bettercloaks$poseWings(LivingEntity entity, float walkPos, float walkSpeed, float age, float headYaw, float headPitch, CallbackInfo ci) {
        PlayerWings wings = ImmediateWings.step(entity, leftWing, walkSpeed);
        boolean crouching = entity.isCrouching();
    *///?}
        if (bettercloaks$model != null) bettercloaks$model.show(wings, crouching);
    }
}
//?}
