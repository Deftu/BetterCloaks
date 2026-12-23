package dev.deftu.bettercloaks.mixin;

//? if >=1.21.11 {
import dev.deftu.bettercloaks.render.CapeSubmission;
import dev.deftu.bettercloaks.render.CapeStateAccess;
import dev.deftu.bettercloaks.render.PlayerWings;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(AvatarRenderState.class)
public class AvatarRenderStateMixin implements CapeStateAccess {
    @Unique
    private @Nullable CapeSubmission bettercloaks$cape;

    @Unique
    private @Nullable PlayerWings bettercloaks$wings;

    @Override
    public @Nullable CapeSubmission bettercloaks$getCape() {
        return bettercloaks$cape;
    }

    @Override
    public void bettercloaks$setCape(@Nullable CapeSubmission cape) {
        bettercloaks$cape = cape;
    }

    @Override
    public @Nullable PlayerWings bettercloaks$getWings() {
        return bettercloaks$wings;
    }

    @Override
    public void bettercloaks$setWings(@Nullable PlayerWings wings) {
        bettercloaks$wings = wings;
    }
}
//?}
