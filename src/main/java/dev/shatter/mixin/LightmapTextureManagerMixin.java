package dev.shatter.mixin;

import dev.shatter.modules.render.FullBright;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.SimpleOption;
import net.minecraft.client.render.LightmapTextureManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LightmapTextureManager.class)
public abstract class LightmapTextureManagerMixin {
    /** FullBright: feed the lightmap a fake, very high gamma option (the real option / options.txt is never touched). */
    @Redirect(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/option/GameOptions;getGamma()Lnet/minecraft/client/option/SimpleOption;"))
    private SimpleOption<Double> shatter$gamma(GameOptions options) {
        return FullBright.gammaFor(options);
    }
}
