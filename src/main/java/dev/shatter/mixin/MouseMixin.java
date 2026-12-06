package dev.shatter.mixin;

import dev.shatter.hud.Keystrokes;
import net.minecraft.client.Mouse;
import net.minecraft.client.input.MouseInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mouse.class)
public abstract class MouseMixin {
    /** Counts clicks for the CPS display. */
    @Inject(method = "onMouseButton", at = @At("HEAD"))
    private void shatter$click(long window, MouseInput input, int action, CallbackInfo ci) {
        if (action == 1) Keystrokes.onClick(input.button());
    }
}
