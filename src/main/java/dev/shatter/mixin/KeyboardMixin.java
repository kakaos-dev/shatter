package dev.shatter.mixin;

import dev.shatter.Shatter;
import net.minecraft.client.Keyboard;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.KeyInput;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Keyboard.class)
public abstract class KeyboardMixin {
    @Shadow @Final private MinecraftClient client;

    @Inject(method = "onKey", at = @At("HEAD"))
    private void shatter$onKey(long window, int action, KeyInput input, CallbackInfo ci) {
        // action 1 = press. Only when no screen (chat, inventory...) is open.
        if (action == 1 && window == client.getWindow().getHandle() && client.currentScreen == null) {
            Shatter.onKey(input.key());
        }
    }
}
