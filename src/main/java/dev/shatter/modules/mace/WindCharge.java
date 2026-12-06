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
 * Wind charges on keys:
 *  - Throw Key: throws one where you look.
 *  - Boost Key: throws one at your feet (silently looks down) to launch you, optionally with a jump first.
 */
public class WindCharge extends Module {
    private final KeySetting throwKey = key("Throw Key", "Throw a wind charge where you look");
    private final KeySetting boostKey = key("Boost Key", "Throw one at your feet to launch yourself");
    private final BoolSetting jumpFirst = bool("Jump First", "Jump before the boost throw (goes higher)", true);
    private final NumberSetting jumpDelay = number("Jump Delay", "Ticks between the jump and the throw (1 tick = 50ms)", 1, 0, 10, 1).visibleWhen(jumpFirst::get);
    private final NumberSetting cooldown = number("Cooldown", "Ticks before you can throw again", 2, 0, 20, 1);
    private final BoolSetting swapBack = bool("Swap Back", "Go back to your old slot after throwing", true);

    private int cool, boostTimer = -1;

    public WindCharge() { super("WindCharge", "Wind charge throw / self boost on a key", Category.MACE); }

    private int slot() {
        int s = InvUtil.findHotbar(Items.WIND_CHARGE);
        if (s == -1) Shatter.notify("No wind charge in hotbar");
        return s;
    }

    @Override
    public void onKeyPressed(int key) {
        if (!inGame() || key < 0 || cool > 0 || mc.currentScreen != null) return;
        if (key == throwKey.get()) {
            int s = slot();
            if (s != -1) { ItemUse.use(s, null, null, swapBack.get()); cool = cooldown.getInt(); }
        } else if (key == boostKey.get() && boostTimer < 0) {
            if (slot() == -1) return;
            if (jumpFirst.get() && mc.player.isOnGround()) {
                mc.player.jump();
                boostTimer = jumpDelay.getInt();
                if (boostTimer == 0) boostNow();
            } else boostNow();
        }
    }

    private void boostNow() {
        boostTimer = -1;
        int s = slot();
        if (s == -1) return;
        ItemUse.use(s, mc.player.getYaw(), 90f, swapBack.get());
        cool = cooldown.getInt();
    }

    @Override
    public void onTick() {
        if (cool > 0) cool--;
        if (boostTimer > 0 && --boostTimer == 0 && inGame()) boostNow();
    }
}
