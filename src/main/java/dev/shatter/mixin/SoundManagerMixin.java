package dev.shatter.mixin;

import dev.shatter.Hooks;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundManager;
import net.minecraft.client.sound.SoundSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SoundManager.class)
public abstract class SoundManagerMixin {
    @Inject(method = "play(Lnet/minecraft/client/sound/SoundInstance;)Lnet/minecraft/client/sound/SoundSystem$PlayResult;", at = @At("HEAD"))
    private void shatter$sound(SoundInstance sound, CallbackInfoReturnable<SoundSystem.PlayResult> cir) {
        if (Hooks.sound != null) try { Hooks.sound.accept(sound); } catch (Throwable ignored) {}
    }

    @Inject(method = "play(Lnet/minecraft/client/sound/SoundInstance;I)V", at = @At("HEAD"))
    private void shatter$soundDelayed(SoundInstance sound, int delay, CallbackInfo ci) {
        if (Hooks.sound != null) try { Hooks.sound.accept(sound); } catch (Throwable ignored) {}
    }
}
