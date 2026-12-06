package dev.shatter.mixin;

import dev.shatter.render.MenuStyle;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenMixin {
    @Shadow public int width;
    @Shadow public int height;

    /** SHATTER background instead of the panorama / dirt in menus. */
    @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
    private void shatter$background(DrawContext ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (MenuStyle.active()) {
            MenuStyle.background(ctx, width, height);
            ci.cancel();
        }
    }
}
