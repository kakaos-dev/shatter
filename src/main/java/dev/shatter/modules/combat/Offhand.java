package dev.shatter.modules.combat;

import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.BoolSetting;
import dev.shatter.setting.ModeSetting;
import dev.shatter.setting.NumberSetting;
import dev.shatter.util.InvUtil;
import net.minecraft.item.Item;
import net.minecraft.item.Items;

/**
 * Keeps crystals or gapples in your offhand, and switches to a totem when you are low.
 * While Offhand is on, AutoTotem lets Offhand decide.
 */
public class Offhand extends Module {
    private final ModeSetting item = mode("Item", "What to hold when you are safe", "Crystal", "Crystal", "Gapple", "Totem");
    private final NumberSetting health = number("Totem Health", "Switch to a totem at or below this health", 14, 1, 36, 1);
    private final BoolSetting elytraTotem = bool("Elytra Totem", "Always totem while flying", true);
    private final BoolSetting fallTotem = bool("Fall Totem", "Totem when falling far", true);
    private int cooldown;

    public Offhand() { super("Offhand", "Crystal / gapple offhand with totem safety", Category.COMBAT); }

    @Override
    public void onTick() {
        if (!inGame() || mc.player.isDead()) return;
        if (cooldown-- > 0) return;
        if (mc.player.currentScreenHandler != mc.player.playerScreenHandler) return;
        if (!mc.player.currentScreenHandler.getCursorStack().isEmpty()) return;
        var p = mc.player;
        float hp = p.getHealth() + p.getAbsorptionAmount();
        boolean danger = hp <= health.get() || elytraTotem.get() && p.isGliding() || fallTotem.get() && p.fallDistance > 8;
        Item want = danger || item.is("Totem") ? Items.TOTEM_OF_UNDYING
                : item.is("Crystal") ? Items.END_CRYSTAL : Items.ENCHANTED_GOLDEN_APPLE;
        if (want == Items.ENCHANTED_GOLDEN_APPLE && InvUtil.find(want, false) == -1 && !p.getOffHandStack().isOf(want)) want = Items.GOLDEN_APPLE;
        if (p.getOffHandStack().isOf(want)) return;
        int slot = InvUtil.find(want, false);
        if (slot == -1 && want != Items.TOTEM_OF_UNDYING) {
            // out of crystals/gapples -> at least keep a totem
            want = Items.TOTEM_OF_UNDYING;
            if (p.getOffHandStack().isOf(want)) return;
            slot = InvUtil.find(want, false);
        }
        if (slot == -1) return;
        InvUtil.swapWithOffhand(slot);
        cooldown = 1;
    }

    @Override public String getInfo() { return item.get(); }
}
