package dev.shatter.mixin;

import dev.shatter.modules.misc.NameProtect;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerListHud.class)
public abstract class PlayerListHudMixin {
    @Inject(method = "getPlayerName", at = @At("RETURN"), cancellable = true)
    private void shatter$nameProtect(PlayerListEntry entry, CallbackInfoReturnable<Text> cir) {
        cir.setReturnValue(NameProtect.protect(cir.getReturnValue()));
    }
}
