package dev.shatter.mixin;

import dev.shatter.Hooks;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** World-wide events (wither spawn, dragon death, end portal) (used by Premium). */
@Mixin(ClientWorld.class)
public abstract class ClientWorldMixin {
    @Inject(method = "syncGlobalEvent", at = @At("HEAD"))
    private void shatter$globalEvent(int eventId, BlockPos pos, int data, CallbackInfo ci) {
        if (Hooks.globalEvent != null) try { Hooks.globalEvent.accept(eventId, pos); } catch (Throwable ignored) {}
    }
}
