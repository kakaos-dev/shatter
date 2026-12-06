package dev.shatter.mixin;

import dev.shatter.modules.render.Nametags;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {
    /** Nametags: add health / ping / pops to player names. */
    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
    private void shatter$nametag(Entity entity, CallbackInfoReturnable<Text> cir) {
        if (entity instanceof PlayerEntity p) cir.setReturnValue(Nametags.decorate(p, cir.getReturnValue()));
    }
}
