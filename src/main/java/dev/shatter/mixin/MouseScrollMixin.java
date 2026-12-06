package dev.shatter.mixin;

import dev.shatter.modules.render.Zoom;
import net.minecraft.client.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mouse.class)
public abstract class MouseScrollMixin {
    @Inject(method = "onMouseScroll", at = @At("HEAD"), cancellable = true)
    private void shatter$zoomScroll(long window, double h, double v, CallbackInfo ci) {
        Zoom z = Zoom.get();
        if (z != null && v != 0 && z.onScroll(v)) ci.cancel();
    }
}
