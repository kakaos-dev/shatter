package dev.shatter.mixin;

import dev.shatter.render.MenuStyle;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.PressableWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PressableWidget.class)
public abstract class PressableWidgetMixin {
    /** SHATTER buttons in menus. */
    @Inject(method = "drawButton", at = @At("HEAD"), cancellable = true)
    private void shatter$button(DrawContext ctx, CallbackInfo ci) {
        if (!MenuStyle.active()) return;
        ClickableWidget w = (ClickableWidget) (Object) this;
        MenuStyle.button(ctx, w.getX(), w.getY(), w.getWidth(), w.getHeight(), w.active, w.isSelected(), ((ClickableWidgetAccessor) w).shatter$getAlpha());
        ci.cancel();
    }
}
