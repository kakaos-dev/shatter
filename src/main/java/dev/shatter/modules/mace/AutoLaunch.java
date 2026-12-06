package dev.shatter.modules.mace;

import dev.shatter.Shatter;
import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.BoolSetting;
import dev.shatter.setting.KeySetting;
import dev.shatter.setting.NumberSetting;
import dev.shatter.util.InvUtil;
import dev.shatter.util.ItemUse;
import net.minecraft.item.Items;

/**
 * Mace launch combo on one key: jump -> wind charge at your feet (x1-3) -> you fly up high,
 * then AutoMace (if on) smashes whoever you land on.
 */
public class AutoLaunch extends Module {
    private final KeySetting launchKey = key("Launch Key", "Start the launch combo");
    private final NumberSetting charges = number("Charges", "How many wind charges to use (more = higher)", 1, 1, 3, 1);
    private final NumberSetting jumpDelay = number("Jump Delay", "Ticks after the jump before the first charge (1 tick = 50ms)", 1, 0, 10, 1);
    private final NumberSetting chargeDelay = number("Charge Delay", "Ticks between charges", 6, 2, 20, 1);
    private final BoolSetting enableMace = bool("Enable AutoMace", "Turn AutoMace on for the landing", true);
    private final BoolSetting swapBack = bool("Swap Back", "Go back to your old slot after throwing", true);

    private int timer = -1, left;

    public AutoLaunch() { super("AutoLaunch", "Jump + wind charges = mace launch on one key", Category.MACE); }

    @Override
    public void onKeyPressed(int key) {
        if (!inGame() || key < 0 || key != launchKey.get() || timer >= 0 || mc.currentScreen != null) return;
        if (InvUtil.findHotbar(Items.WIND_CHARGE) == -1) { Shatter.notify("No wind charge in hotbar"); return; }
        if (enableMace.get()) { AutoMace m = AutoMace.get(); if (m != null && !m.isEnabled()) m.setEnabled(true); }
        left = charges.getInt();
        if (mc.player.isOnGround()) mc.player.jump();
        timer = jumpDelay.getInt();
        if (timer == 0) fire();
    }

    private void fire() {
        int s = InvUtil.findHotbar(Items.WIND_CHARGE);
        if (s == -1) { timer = -1; return; }
        ItemUse.use(s, mc.player.getYaw(), 90f, swapBack.get());
        left--;
        timer = left > 0 ? chargeDelay.getInt() : -1;
    }

    @Override
    public void onTick() {
        if (!inGame()) { timer = -1; return; }
        if (timer > 0 && --timer == 0) fire();
    }
}
