package dev.shatter.mixin;

import dev.shatter.Shatter;
import dev.shatter.gui.menu.ShatterMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin extends Screen {
    protected TitleScreenMixin(Text title) { super(title); }

    /** Adds a small button on the vanilla menu to go back to the SHATTER menu. */
    @Inject(method = "init", at = @At("TAIL"))
    private void shatter$addMenuButton(CallbackInfo ci) {
        this.addDrawableChild(ButtonWidget.builder(Text.literal("◆ SHATTER"), b -> {
            Shatter.config().setCustomMainMenu(true);
            this.client.setScreen(new ShatterMenuScreen());
        }).dimensions(this.width - 86, 6, 80, 20).build());
    }
}
