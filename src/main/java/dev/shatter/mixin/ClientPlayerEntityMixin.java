package dev.shatter.mixin;

import dev.shatter.Shatter;
import dev.shatter.modules.movement.NoSlow;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ClientPlayerEntity.class)
public abstract class ClientPlayerEntityMixin {
    /** NoSlow: pretend we're not using an item when movement speed is calculated. */
    @Redirect(method = "applyMovementSpeedFactors", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/ClientPlayerEntity;isUsingItem()Z"))
    private boolean shatter$noSlow(ClientPlayerEntity self) {
        NoSlow n = Shatter.modules() == null ? null : Shatter.modules().get(NoSlow.class);
        if (n != null && n.isEnabled()) return false;
        return self.isUsingItem();
    }
}
