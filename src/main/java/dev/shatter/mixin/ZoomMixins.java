package dev.shatter.mixin;

import dev.shatter.modules.render.Zoom;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public abstract class ZoomMixins {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void shatter$zoom(Camera camera, float tickProgress, boolean changingFov, CallbackInfoReturnable<Float> cir) {
        Zoom z = Zoom.get();
        if (z != null && z.isEnabled()) cir.setReturnValue(z.apply(cir.getReturnValueF()));
    }
}
