package dev.shatter.modules.misc;

import dev.shatter.Shatter;
import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.BoolSetting;
import dev.shatter.setting.KeySetting;
import dev.shatter.util.InvUtil;
import dev.shatter.util.RotationUtil;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;

/**
 * PvP macros: one key for a pearl, a gapple or a wind charge.
 * Everything uses your hotbar/inventory and switches back afterwards.
 */
public class Macros extends Module {
    private final KeySetting pearl = key("Pearl", "Throw an ender pearl where you look");
    private final KeySetting gapple = key("Gapple", "Eat a golden apple");
    private final KeySetting wind = key("Wind Charge", "Throw a wind charge where you look");
    private final BoolSetting swapBack = bool("Swap Back", "Go back to your old hotbar slot", true);

    private int eatSlotBack = -1;
    private int eatTicks;

    public Macros() { super("Macros", "PvP keys: pearl, gapple, wind charge", Category.MISC); }

    @Override
    public void onKeyPressed(int key) {
        if (!inGame() || key < 0) return;
        if (key == pearl.get()) throwItem(Items.ENDER_PEARL);
        else if (key == wind.get()) throwItem(Items.WIND_CHARGE);
        else if (key == gapple.get()) startGapple();
    }

    private void throwItem(Item item) {
        int slot = InvUtil.findHotbar(item);
        if (slot == -1) { Shatter.notify("No " + item.getName().getString() + " in hotbar"); return; }
        var inv = mc.player.getInventory();
        int prev = inv.getSelectedSlot();
        inv.setSelectedSlot(slot);
        mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
        mc.player.swingHand(Hand.MAIN_HAND);
        if (swapBack.get()) inv.setSelectedSlot(prev);
    }

    private void startGapple() {
        int slot = InvUtil.findHotbar(Items.ENCHANTED_GOLDEN_APPLE);
        if (slot == -1) slot = InvUtil.findHotbar(Items.GOLDEN_APPLE);
        if (slot == -1) { Shatter.notify("No golden apple in hotbar"); return; }
        eatSlotBack = mc.player.getInventory().getSelectedSlot();
        mc.player.getInventory().setSelectedSlot(slot);
        eatTicks = 0;
        mc.options.useKey.setPressed(true);
    }

    @Override
    public void onTick() {
        if (eatSlotBack == -1 || !inGame()) return;
        eatTicks++;
        var held = mc.player.getMainHandStack();
        boolean isGap = held.isOf(Items.GOLDEN_APPLE) || held.isOf(Items.ENCHANTED_GOLDEN_APPLE);
        if (!isGap || eatTicks > 40) {
            mc.options.useKey.setPressed(false);
            if (swapBack.get()) mc.player.getInventory().setSelectedSlot(eatSlotBack);
            eatSlotBack = -1;
        } else {
            mc.options.useKey.setPressed(true);
        }
    }

    @Override public boolean showInArrayList() { return false; }
}
