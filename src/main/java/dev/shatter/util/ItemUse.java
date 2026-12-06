package dev.shatter.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Hand;

/** Using items from the hotbar (throwing, eating...) with optional silent rotation. */
public final class ItemUse {
    private ItemUse() {}

    private static MinecraftClient mc() { return MinecraftClient.getInstance(); }

    /**
     * Selects {@code slot}, right clicks once and (optionally) goes back to the old slot.
     * If yaw/pitch are given, the server is told we look there for this throw; the camera snaps back.
     */
    public static boolean use(int slot, Float yaw, Float pitch, boolean swapBack) {
        var p = mc().player;
        if (p == null || slot < 0 || slot > 8) return false;
        var inv = p.getInventory();
        int prev = inv.getSelectedSlot();
        float oy = p.getYaw(), op = p.getPitch();
        inv.setSelectedSlot(slot);
        if (yaw != null) p.setYaw(yaw);
        if (pitch != null) p.setPitch(pitch);
        mc().interactionManager.interactItem(p, Hand.MAIN_HAND);
        p.swingHand(Hand.MAIN_HAND);
        p.setYaw(oy);
        p.setPitch(op);
        if (swapBack) inv.setSelectedSlot(prev);
        return true;
    }

    public static int findHotbar(TagKey<Item> tag) {
        var inv = mc().player.getInventory();
        for (int i = 0; i < 9; i++) if (inv.getStack(i).isIn(tag)) return i;
        return -1;
    }

    public static int findHotbar(java.util.function.Predicate<ItemStack> test) {
        var inv = mc().player.getInventory();
        for (int i = 0; i < 9; i++) if (test.test(inv.getStack(i))) return i;
        return -1;
    }
}
