package dev.deftu.bettercloaks.mixin;

import dev.deftu.bettercloaks.render.CapeSimulation;
//? if >=26.2 {
import net.minecraft.client.renderer.extract.LevelExtractor;
//?} else {
/*import net.minecraft.client.renderer.LevelRenderer;
*///?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Players drawn outside this are previews, such as the one in the inventory.
//? if >=26.2 {
@Mixin(LevelExtractor.class)
//?} else {
/*@Mixin(LevelRenderer.class)
*///?}
public class LevelEntitiesMixin {
    //? if >=26.2 {
    @Inject(method = "extract", at = @At("HEAD"))
    //?} else if >=26.1 {
    /*@Inject(method = "extractLevel", at = @At("HEAD"))
    *///?} else if >=1.21 {
    /*@Inject(method = "renderLevel", at = @At("HEAD"))
    *///?} else {
    /*@Inject(method = "renderEntities", at = @At("HEAD"))
    *///?}
    private void bettercloaks$startLevel(CallbackInfo ci) {
        CapeSimulation.setInLevel(true);
    }

    //? if >=26.2 {
    @Inject(method = "extract", at = @At("RETURN"))
    //?} else if >=26.1 {
    /*@Inject(method = "extractLevel", at = @At("RETURN"))
    *///?} else if >=1.21 {
    /*@Inject(method = "renderLevel", at = @At("RETURN"))
    *///?} else {
    /*@Inject(method = "renderEntities", at = @At("RETURN"))
    *///?}
    private void bettercloaks$endLevel(CallbackInfo ci) {
        CapeSimulation.setInLevel(false);
    }
}
