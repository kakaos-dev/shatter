package dev.shatter.mixin;

import dev.shatter.Shatter;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
    @Shadow public ClientWorld world;
    @Shadow private volatile boolean disconnecting;

    @Inject(method = "tick", at = @At("HEAD"))
    private void shatter$onTick(CallbackInfo ci) {
        Shatter.onTick();
    }

    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
    private Screen shatter$replaceTitleScreen(Screen screen) {
        return Shatter.replaceScreen(screen, this.world == null && !this.disconnecting);
    }

    /** ESP: give chosen entities the glowing outline. */
    @Inject(method = "hasOutline", at = @At("HEAD"), cancellable = true)
    private void shatter$esp(net.minecraft.entity.Entity entity, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        dev.shatter.modules.render.ESP esp = dev.shatter.modules.render.ESP.get();
        if (esp != null && esp.isEnabled() && esp.shouldOutline(entity)) cir.setReturnValue(true);
    }

    /** CrystalMacro takes over right click while holding crystals / anchors. */
    @Inject(method = "doItemUse", at = @At("HEAD"), cancellable = true)
    private void shatter$use(CallbackInfo ci) {
        dev.shatter.modules.combat.CrystalMacro m = dev.shatter.modules.combat.CrystalMacro.get();
        if (m != null && m.handlesUse()) { ci.cancel(); return; }
        dev.shatter.modules.combat.AnchorMacro a = dev.shatter.modules.combat.AnchorMacro.get();
        if (a != null && a.handlesUse()) ci.cancel();
    }

    /** CrystalMacro: no accidental obsidian mining while spamming crystals. */
    @Inject(method = "handleBlockBreaking", at = @At("HEAD"), cancellable = true)
    private void shatter$noObbyBreak(boolean breaking, CallbackInfo ci) {
        dev.shatter.modules.combat.CrystalMacro m = dev.shatter.modules.combat.CrystalMacro.get();
        if (m != null && m.blocksBreaking()) ci.cancel();
    }

    @Inject(method = "stop", at = @At("HEAD"))
    private void shatter$onStop(CallbackInfo ci) {
        Shatter.onStop();
    }
}
