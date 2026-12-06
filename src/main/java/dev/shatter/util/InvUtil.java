package dev.shatter.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.SlotActionType;

/** Inventory helpers. Inventory index: 0-8 hotbar, 9-35 main, 36-39 armor, 40 offhand. */
public final class InvUtil {
    private InvUtil() {}

    private static MinecraftClient mc() { return MinecraftClient.getInstance(); }

    public static int count(Item item) {
        PlayerInventory inv = mc().player.getInventory();
        int n = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack s = inv.getStack(i);
            if (s.isOf(item)) n += s.getCount();
        }
        ItemStack off = mc().player.getOffHandStack();
        if (off.isOf(item)) n += off.getCount();
        return n;
    }

    /** Finds an item in hotbar + main inventory. Returns inventory index or -1. */
    public static int find(Item item, boolean hotbarFirst) {
        PlayerInventory inv = mc().player.getInventory();
        if (hotbarFirst) {
            for (int i = 0; i < 9; i++) if (inv.getStack(i).isOf(item)) return i;
            for (int i = 9; i < 36; i++) if (inv.getStack(i).isOf(item)) return i;
        } else {
            for (int i = 9; i < 36; i++) if (inv.getStack(i).isOf(item)) return i;
            for (int i = 0; i < 9; i++) if (inv.getStack(i).isOf(item)) return i;
        }
        return -1;
    }

    public static int findHotbar(Item item) {
        PlayerInventory inv = mc().player.getInventory();
        for (int i = 0; i < 9; i++) if (inv.getStack(i).isOf(item)) return i;
        return -1;
    }

    /** Inventory index -> slot id in the player's inventory screen. */
    public static int toScreenSlot(int invIndex) {
        if (invIndex < 9) return 36 + invIndex;          // hotbar
        if (invIndex < 36) return invIndex;               // main
        if (invIndex < 40) return 8 - (invIndex - 36);    // armor (feet=8 ... head=5)
        return 45;                                        // offhand
    }

    /** Swaps an inventory slot with the offhand in ONE click packet (same as pressing F on it). */
    public static void swapWithOffhand(int invIndex) {
        var p = mc().player;
        mc().interactionManager.clickSlot(p.playerScreenHandler.syncId, toScreenSlot(invIndex), PlayerInventory.OFF_HAND_SLOT, SlotActionType.SWAP, p);
    }
}
