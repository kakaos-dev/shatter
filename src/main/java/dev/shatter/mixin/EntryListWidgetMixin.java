package dev.shatter.mixin;

import dev.shatter.render.MenuStyle;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.EntryListWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntryListWidget.class)
public abstract class EntryListWidgetMixin {
    @Inject(method = "drawMenuListBackground", at = @At("HEAD"), cancellable = true)
    private void shatter$listBg(DrawContext ctx, CallbackInfo ci) {
        if (!MenuStyle.active()) return;
        EntryListWidget<?> self = (EntryListWidget<?>) (Object) this;
        MenuStyle.listBackground(ctx, self.getX(), self.getY(), self.getWidth(), self.getHeight());
        ci.cancel();
    }

    @Inject(method = "drawHeaderAndFooterSeparators", at = @At("HEAD"), cancellable = true)
    private void shatter$separators(DrawContext ctx, CallbackInfo ci) {
        if (!MenuStyle.active()) return;
        EntryListWidget<?> self = (EntryListWidget<?>) (Object) this;
        MenuStyle.separators(ctx, self.getX(), self.getY(), self.getBottom(), self.getWidth());
        ci.cancel();
    }

    /** Selection box: replace vanilla's white border + black fill. */
    @org.spongepowered.asm.mixin.injection.Redirect(method = "drawSelectionHighlight", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/DrawContext;fill(IIIII)V", ordinal = 0))
    private void shatter$selectionOuter(DrawContext ctx, int x1, int y1, int x2, int y2, int color) {
        if (MenuStyle.active()) MenuStyle.selection(ctx, x1, y1, x2 - x1, y2 - y1, color == -1);
        else ctx.fill(x1, y1, x2, y2, color);
    }

    @org.spongepowered.asm.mixin.injection.Redirect(method = "drawSelectionHighlight", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/DrawContext;fill(IIIII)V", ordinal = 1))
    private void shatter$selectionInner(DrawContext ctx, int x1, int y1, int x2, int y2, int color) {
        if (!MenuStyle.active()) ctx.fill(x1, y1, x2, y2, color);
    }
}
