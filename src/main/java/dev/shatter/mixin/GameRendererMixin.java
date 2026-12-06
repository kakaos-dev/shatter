package dev.shatter.mixin;

import dev.shatter.modules.render.NoRender;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true)
    private void shatter$noHurtCam(MatrixStack matrices, float tickProgress, CallbackInfo ci) {
        if (NoRender.on(n -> n.hurtCam)) ci.cancel();
    }

    @Inject(method = "showFloatingItem", at = @At("HEAD"), cancellable = true)
    private void shatter$noTotemAnim(ItemStack stack, CallbackInfo ci) {
        if (NoRender.on(n -> n.totem)) ci.cancel();
    }

    /** Freecam: no floating hand in front of the free camera. */
    @Inject(method = "renderHand", at = @At("HEAD"), cancellable = true)
    private void shatter$freecamHand(float tickProgress, boolean sleeping, org.joml.Matrix4f matrix, CallbackInfo ci) {
        dev.shatter.modules.render.Freecam fc = dev.shatter.modules.render.Freecam.get();
        if (fc != null && fc.active()) ci.cancel();
    }
}
