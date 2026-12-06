package dev.shatter.mixin;

import dev.shatter.modules.render.Freecam;
import dev.shatter.modules.render.Freelook;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow private boolean thirdPerson;
    @Shadow protected abstract void setRotation(float yaw, float pitch);
    @Shadow protected abstract void setPos(Vec3d pos);

    /** Freelook: the camera uses its own yaw/pitch instead of the player's. */
    @Redirect(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;getYaw(F)F"))
    private float shatter$yaw(Entity e, float tickProgress) {
        Freelook fl = Freelook.get();
        if (fl != null && fl.active() && e == MinecraftClient.getInstance().player) return fl.yaw();
        return e.getYaw(tickProgress);
    }

    @Redirect(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;getPitch(F)F"))
    private float shatter$pitch(Entity e, float tickProgress) {
        Freelook fl = Freelook.get();
        if (fl != null && fl.active() && e == MinecraftClient.getInstance().player) return fl.pitch();
        return e.getPitch(tickProgress);
    }

    /** Freecam: move the camera to the free position. */
    @Inject(method = "update", at = @At("TAIL"))
    private void shatter$freecam(World area, Entity focused, boolean third, boolean inverse, float tickProgress, CallbackInfo ci) {
        Freecam fc = Freecam.get();
        if (fc == null || !fc.active()) return;
        setRotation(fc.yaw(), fc.pitch());
        setPos(fc.pos(tickProgress));
        thirdPerson = true;
    }

    @Inject(method = "isThirdPerson", at = @At("HEAD"), cancellable = true)
    private void shatter$third(CallbackInfoReturnable<Boolean> cir) {
        Freecam fc = Freecam.get();
        if (fc != null && fc.active()) cir.setReturnValue(true);
    }
}
