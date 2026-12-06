package dev.shatter.modules.player;

import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.NumberSetting;
import net.minecraft.client.gui.screen.DeathScreen;

public class AutoRespawn extends Module {
    private final NumberSetting delay = number("Delay", "Ticks to wait on the death screen", 5, 0, 60, 1);
    private int timer;

    public AutoRespawn() { super("AutoRespawn", "Respawns instantly when you die", Category.PLAYER); }

    @Override
    public void onTick() {
        if (!(mc.currentScreen instanceof DeathScreen) || mc.player == null) { timer = 0; return; }
        if (timer++ < delay.getInt()) return;
        mc.player.requestRespawn();
        mc.setScreen(null);
        timer = 0;
    }
}
