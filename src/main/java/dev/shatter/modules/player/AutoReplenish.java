package dev.shatter.modules.player;

import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.BoolSetting;
import dev.shatter.setting.NumberSetting;
import dev.shatter.util.InvUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.SlotActionType;

/** Refills your hotbar stacks from your inventory when they get low (crystals, obsidian, gapples...). */
public class AutoReplenish extends Module {
    private final NumberSetting threshold = number("Threshold", "Refill when a stack has this many or fewer", 8, 1, 63, 1);
    private final NumberSetting delay = number("Delay", "Ticks between refills (1 tick = 50ms)", 2, 0, 20, 1);
    private final BoolSetting offhand = bool("Offhand", "Also refill the offhand stack", true);
    private final BoolSetting unstackable = bool("Unstackable", "Also replace used-up totems / tools in the same slot", false);

    private int timer;

    public AutoReplenish() { super("AutoReplenish", "Refills low hotbar stacks from your inventory", Category.PLAYER); }

    @Override
    public void onTick() {
        if (!inGame() || timer-- > 0) return;
        if (mc.currentScreen != null || mc.player.currentScreenHandler != mc.player.playerScreenHandler) return;
        if (!mc.player.currentScreenHandler.getCursorStack().isEmpty()) return;
        var inv = mc.player.getInventory();
        for (int i = 0; i < 9; i++) if (refill(inv.getStack(i), InvUtil.toScreenSlot(i))) return;
        if (offhand.get()) refill(mc.player.getOffHandStack(), 45);
    }

    /** Returns true if it moved something (one refill per run). */
    private boolean refill(ItemStack target, int targetSlot) {
        if (target.isEmpty()) return false;
        if (target.isStackable()) {
            if (target.getCount() > threshold.getInt() || target.getCount() >= target.getMaxCount()) return false;
        } else if (!unstackable.get()) return false;
        var inv = mc.player.getInventory();
        for (int j = 9; j < 36; j++) {
            ItemStack s = inv.getStack(j);
            if (s.isEmpty() || !ItemStack.areItemsAndComponentsEqual(s, target)) continue;
            int sync = mc.player.playerScreenHandler.syncId;
            int from = InvUtil.toScreenSlot(j);
            mc.interactionManager.clickSlot(sync, from, 0, SlotActionType.PICKUP, mc.player);
            mc.interactionManager.clickSlot(sync, targetSlot, 0, SlotActionType.PICKUP, mc.player);
            if (!mc.player.currentScreenHandler.getCursorStack().isEmpty())
                mc.interactionManager.clickSlot(sync, from, 0, SlotActionType.PICKUP, mc.player);
            timer = delay.getInt();
            return true;
        }
        return false;
    }
}
