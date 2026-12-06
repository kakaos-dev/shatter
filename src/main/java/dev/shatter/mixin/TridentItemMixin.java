package dev.shatter.mixin;

import dev.shatter.modules.movement.TridentBoost;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.TridentItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(TridentItem.class)
public abstract class TridentItemMixin {
    private static boolean shatter$anywhere(PlayerEntity p) {
        TridentBoost tb = TridentBoost.get();
        return tb != null && tb.anywhere() && p == MinecraftClient.getInstance().player;
    }

    @Redirect(method = "use", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/PlayerEntity;isTouchingWaterOrRain()Z"))
    private boolean shatter$useWater(PlayerEntity p) {
        return shatter$anywhere(p) || p.isTouchingWaterOrRain();
    }

    @Redirect(method = "onStoppedUsing", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/PlayerEntity;isTouchingWaterOrRain()Z"))
    private boolean shatter$releaseWater(PlayerEntity p) {
        return shatter$anywhere(p) || p.isTouchingWaterOrRain();
    }

    @Redirect(method = "onStoppedUsing", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/PlayerEntity;addVelocity(DDD)V"))
    private void shatter$boost(PlayerEntity p, double x, double y, double z) {
        TridentBoost tb = TridentBoost.get();
        if (tb != null && tb.active() && p == MinecraftClient.getInstance().player) {
            double[] v = tb.scale(x, y, z);
            p.addVelocity(v[0], v[1], v[2]);
        } else p.addVelocity(x, y, z);
    }
}
