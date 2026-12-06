package dev.shatter.mixin;

import dev.shatter.gui.menu.ShatterMenuScreen;
import dev.shatter.modules.misc.AutoReconnect;
import net.minecraft.client.gui.screen.DisconnectedScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DisconnectedScreen.class)
public abstract class DisconnectedScreenMixin extends Screen {
    @Unique private ButtonWidget shatter$button;
    @Unique private int shatter$ticks;

    protected DisconnectedScreenMixin(Text title) { super(title); }

    @Inject(method = "init", at = @At("TAIL"))
    private void shatter$addReconnect(CallbackInfo ci) {
        if (AutoReconnect.lastServer == null) return;
        shatter$ticks = 0;
        shatter$button = this.addDrawableChild(ButtonWidget.builder(Text.literal("Reconnect"), b -> shatter$reconnect())
                .dimensions(this.width / 2 - 100, this.height / 2 + 50, 200, 20).build());
        shatter$updateLabel();
    }

    @Override
    public void tick() {
        super.tick();
        if (shatter$button == null) return;
        AutoReconnect ar = AutoReconnect.get();
        if (ar == null || !ar.isEnabled()) return;
        shatter$ticks++;
        shatter$updateLabel();
        if (shatter$ticks >= ar.delay.getInt() * 20) shatter$reconnect();
    }

    @Unique
    private void shatter$updateLabel() {
        AutoReconnect ar = AutoReconnect.get();
        if (ar != null && ar.isEnabled()) {
            int left = Math.max(0, ar.delay.getInt() - shatter$ticks / 20);
            shatter$button.setMessage(Text.literal("Reconnect in " + left + "s  (click = now)"));
        } else {
            shatter$button.setMessage(Text.literal("Reconnect"));
        }
    }

    @Unique
    private void shatter$reconnect() {
        if (AutoReconnect.lastServer == null || AutoReconnect.lastAddress == null) return;
        shatter$button = null;
        ConnectScreen.connect(new MultiplayerScreen(new ShatterMenuScreen()), this.client, AutoReconnect.lastAddress, AutoReconnect.lastServer, false, null);
    }
}
