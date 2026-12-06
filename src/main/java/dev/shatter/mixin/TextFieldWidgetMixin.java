package dev.shatter.mixin;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import dev.shatter.render.MenuStyle;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(TextFieldWidget.class)
public abstract class TextFieldWidgetMixin {
    @Redirect(method = "renderWidget", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/util/Identifier;IIII)V"))
    private void shatter$field(DrawContext ctx, RenderPipeline pipeline, Identifier sprite, int x, int y, int w, int h) {
        if (MenuStyle.active()) MenuStyle.textField(ctx, x, y, w, h, ((TextFieldWidget) (Object) this).isFocused());
        else ctx.drawGuiTexture(pipeline, sprite, x, y, w, h);
    }
}
