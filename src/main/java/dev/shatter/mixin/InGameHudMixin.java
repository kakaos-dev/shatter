package dev.shatter.mixin;

import dev.shatter.Shatter;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public abstract class InGameHudMixin {
    @Shadow @Final private MinecraftClient client;

    /** SHATTER draws its own potion list, so hide the vanilla icons (they'd cover the module list). */
    @Inject(method = "renderStatusEffectOverlay", at = @At("HEAD"), cancellable = true)
    private void shatter$hideVanillaEffects(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        dev.shatter.modules.client.HudModule hud = Shatter.modules() == null ? null : Shatter.modules().get(dev.shatter.modules.client.HudModule.class);
        if (hud != null && hud.isEnabled() && hud.potions.get()) ci.cancel();
    }

    /** Crosshair module draws its own. */
    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void shatter$crosshair(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        dev.shatter.modules.render.Crosshair c = dev.shatter.modules.render.Crosshair.get();
        if (c != null && c.replacesVanilla()) ci.cancel();
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void shatter$renderWorldLayer(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        if (client.options.hudHidden || client.player == null) return;
        Shatter.onRenderWorldLayer(context, tickCounter.getTickProgress(false));
        context.createNewRootLayer();
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void shatter$renderHud(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        if (client.options.hudHidden) return;
        context.createNewRootLayer();
        Shatter.onRender2D(context, tickCounter.getTickProgress(false));
    }
}
