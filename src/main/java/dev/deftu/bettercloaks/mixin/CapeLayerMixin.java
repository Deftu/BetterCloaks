package dev.deftu.bettercloaks.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
//? if >=1.21.11 {
import com.mojang.blaze3d.vertex.PoseStack;
import dev.deftu.bettercloaks.render.ModernCapeRenderer;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
//?} else if >=1.21 {
/*import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.deftu.bettercloaks.render.ImmediateCapeRenderer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
*///?} else {
/*import dev.deftu.bettercloaks.render.ImmediateCapeRenderer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.render.entity.layer.CapeLayer;
import net.minecraft.client.render.model.entity.PlayerModel;
*///?}
//? if >=1.21.11 <26.3 {
/*import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
*///?}

@Mixin(CapeLayer.class)
public class CapeLayerMixin {
    @WrapWithCondition(
        //? if >=1.21.11 {
        method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V",
        //?} else if >=1.21 {
        /*method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/player/AbstractClientPlayer;FFFFFF)V",
        *///?} else {
        /*method = "render(Lnet/minecraft/client/player/AbstractClientPlayer;FFFFFFF)V",
        *///?}
        at = @At(
            value = "INVOKE",
            //? if >=26.3 {
            target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;III)V"
            //?} else if >=1.21.11 {
            /*target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IIILnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V"
            *///?} else if >=1.21 {
            /*target = "Lnet/minecraft/client/model/PlayerModel;renderCloak(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;II)V"
            *///?} else {
            /*target = "Lnet/minecraft/client/render/model/entity/PlayerModel;renderCape(F)V"
            *///?}
        )
    )
    private boolean bettercloaks$drawCloth(
        //? if >=1.21.11 {
        SubmitNodeCollector collector, Model<?> model, Object state, PoseStack poseStack, RenderType renderType, int light, int overlay, int outline
        //?} else if >=1.21 {
        /*PlayerModel<?> model, PoseStack poseStack, VertexConsumer buffer, int light, int overlay,
        PoseStack layerPose, MultiBufferSource buffers, int packedLight, AbstractClientPlayer player, float walkPosition, float walkSpeed, float partialTick
        *///?} else {
        /*PlayerModel model, float scale, AbstractClientPlayer player, float walkPosition, float walkSpeed, float partialTick
        *///?}
        //? if >=1.21.11 <26.3 {
        /*, ModelFeatureRenderer.CrumblingOverlay crumbling
        *///?}
    ) {
        //? if >=1.21.11 {
        return !ModernCapeRenderer.submitPosed(collector, (PlayerModel) model, (AvatarRenderState) state, poseStack, renderType, light, outline);
        //?} else if >=1.21 {
        /*return !ImmediateCapeRenderer.draw(player, partialTick, poseStack, buffer, buffers, light);
        *///?} else {
        /*return !ImmediateCapeRenderer.draw(player, partialTick, model);
        *///?}
    }
}
