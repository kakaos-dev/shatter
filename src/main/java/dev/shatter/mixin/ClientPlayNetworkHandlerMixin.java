package dev.shatter.mixin;

import dev.shatter.Shatter;
import dev.shatter.modules.misc.Notifier;
import dev.shatter.modules.movement.Velocity;
import dev.shatter.util.CombatTracker;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.entity.Entity;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.ExplosionS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;
import java.util.function.Consumer;

@Mixin(ClientPlayNetworkHandler.class)
public abstract class ClientPlayNetworkHandlerMixin {
    private static Velocity shatter$velocity() {
        Velocity v = Shatter.modules() == null ? null : Shatter.modules().get(Velocity.class);
        return v != null && v.isEnabled() ? v : null;
    }

    /** Velocity: ignore knockback sent to us. */
    @Inject(method = "onEntityVelocityUpdate", at = @At("HEAD"), cancellable = true)
    private void shatter$velocity(EntityVelocityUpdateS2CPacket packet, CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!mc.isOnThread() || mc.player == null) return; // vanilla moves the packet to the game thread first
        Velocity v = shatter$velocity();
        if (v != null && v.hits.get() && packet.getEntityId() == mc.player.getId()) ci.cancel();
    }

    /** Velocity: ignore explosion knockback. */
    @Redirect(method = "onExplosion", at = @At(value = "INVOKE", target = "Ljava/util/Optional;ifPresent(Ljava/util/function/Consumer;)V"))
    private void shatter$explosionKnockback(Optional<?> knockback, Consumer<Object> action, ExplosionS2CPacket packet) {
        Velocity v = shatter$velocity();
        if (v != null && v.explosions.get()) return;
        @SuppressWarnings("unchecked") Optional<Object> o = (Optional<Object>) knockback;
        o.ifPresent(action);
    }

    /** Totem pops (status 35) and deaths (status 3). */
    @Inject(method = "onEntityStatus", at = @At("HEAD"))
    private void shatter$status(EntityStatusS2CPacket packet, CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!mc.isOnThread() || mc.world == null) return;
        Entity e = packet.getEntity(mc.world);
        if (e == null) return;
        Notifier n = Notifier.get();
        if (packet.getStatus() == 35) {
            int c = CombatTracker.onPop(e);
            if (n != null) n.onPop(e, c);
        } else if (packet.getStatus() == 3) {
            int c = CombatTracker.onDeath(e);
            if (n != null) n.onDeath(e, c);
        }
    }
}
