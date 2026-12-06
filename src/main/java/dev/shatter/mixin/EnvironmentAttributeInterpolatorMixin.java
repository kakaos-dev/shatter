package dev.shatter.mixin;

import dev.shatter.modules.world.Ambience;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeInterpolator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Ambience: replaces sky / fog / cloud colors the camera sees. */
@Mixin(EnvironmentAttributeInterpolator.class)
public abstract class EnvironmentAttributeInterpolatorMixin {
    @Inject(method = "get", at = @At("RETURN"), cancellable = true)
    private void shatter$ambience(EnvironmentAttribute<?> attr, float tickProgress, CallbackInfoReturnable<Object> cir) {
        Ambience a = Ambience.get();
        if (a == null || !a.isEnabled()) return;
        try {
            Object v = a.override(attr, cir.getReturnValue());
            if (v != null) cir.setReturnValue(v);
        } catch (Throwable ignored) {}
    }
}
