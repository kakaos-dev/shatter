package dev.shatter.mixin;

import dev.shatter.modules.render.ESP;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityMixin {
    /** ESP outline color. */
    @Inject(method = "getTeamColorValue", at = @At("HEAD"), cancellable = true)
    private void shatter$espColor(CallbackInfoReturnable<Integer> cir) {
        ESP esp = ESP.get();
        Entity self = (Entity) (Object) this;
        if (esp != null && esp.isEnabled() && esp.shouldOutline(self)) cir.setReturnValue(esp.colorFor(self));
    }

    /** Freecam / Freelook: mouse moves the camera, not the player. */
    @Inject(method = "changeLookDirection", at = @At("HEAD"), cancellable = true)
    private void shatter$look(double dx, double dy, CallbackInfo ci) {
        if ((Object) this != net.minecraft.client.MinecraftClient.getInstance().player) return;
        dev.shatter.modules.render.Freecam fc = dev.shatter.modules.render.Freecam.get();
        if (fc != null && fc.active()) { fc.look(dx, dy); ci.cancel(); return; }
        dev.shatter.modules.render.Freelook fl = dev.shatter.modules.render.Freelook.get();
        if (fl != null && fl.active()) { fl.look(dx, dy); ci.cancel(); }
    }
}
