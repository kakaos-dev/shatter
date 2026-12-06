package dev.shatter.modules.mace;

import dev.shatter.Shatter;
import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.BoolSetting;
import dev.shatter.setting.KeySetting;
import dev.shatter.setting.NumberSetting;
import dev.shatter.util.InvUtil;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.screen.slot.SlotActionType;

/**
 * Swaps your chestplate and elytra.
 *  - Key: swap right now (and start flying if you are in the air).
 *  - Auto: elytra when you fall, chestplate again when you land (for mace / elytra PvP).
 */
public class ElytraSwap extends Module {
    private final KeySetting swapKey = key("Swap Key", "Swap chestplate <-> elytra");
    private final BoolSetting autoGlide = bool("Auto Glide", "After swapping to the elytra in the air, start gliding", true);
    private final BoolSetting firework = bool("Firework", "Use a firework right after you start gliding", false);
    { section("AUTO"); }
    private final BoolSetting autoElytra = bool("Auto Elytra", "Put the elytra on when you fall this far", false);
    private final NumberSetting fallDist = number("Fall Distance", "Blocks of falling before the elytra goes on", 4, 1, 30, 0.5).visibleWhen(autoElytra::get);
    private final BoolSetting autoChest = bool("Auto Chestplate", "Put the chestplate back on when you land", true);
    private final NumberSetting delay = number("Delay", "Ticks between swaps (1 tick = 50ms)", 4, 0, 20, 1);

    private int cooldown, glideTicks = -1;
    private boolean wasAirborne;

    public ElytraSwap() { super("ElytraSwap", "Chestplate <-> elytra in one key (or automatic)", Category.MACE); }

    private boolean wearingElytra() { return mc.player.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA); }

    private int findInv(boolean elytra) {
        var inv = mc.player.getInventory();
        int best = -1; float bestArmor = -1;
        for (int i = 0; i < 36; i++) {
            ItemStack s = inv.getStack(i);
            if (elytra) { if (s.isOf(Items.ELYTRA)) return i; continue; }
            if (!s.isIn(ItemTags.CHEST_ARMOR)) continue;
            float a = s.isOf(Items.NETHERITE_CHESTPLATE) ? 4 : s.isOf(Items.DIAMOND_CHESTPLATE) ? 3 : s.isOf(Items.IRON_CHESTPLATE) ? 2 : 1;
            if (a > bestArmor) { bestArmor = a; best = i; }
        }
        return best;
    }

    private boolean swap() {
        if (cooldown > 0 || mc.player.currentScreenHandler != mc.player.playerScreenHandler) return false;
        int from = findInv(!wearingElytra());
        if (from == -1) { Shatter.notify(wearingElytra() ? "No chestplate found" : "No elytra found"); cooldown = 10; return false; }
        var p = mc.player;
        int sync = p.playerScreenHandler.syncId;
        int slot = InvUtil.toScreenSlot(from);
        mc.interactionManager.clickSlot(sync, slot, 0, SlotActionType.PICKUP, p);
        mc.interactionManager.clickSlot(sync, 6, 0, SlotActionType.PICKUP, p);
        mc.interactionManager.clickSlot(sync, slot, 0, SlotActionType.PICKUP, p);
        cooldown = delay.getInt();
        if (wearingElytra() && !p.isOnGround() && autoGlide.get()) glideTicks = 1;
        return true;
    }

    @Override
    public void onKeyPressed(int key) {
        if (inGame() && key == swapKey.get() && key >= 0) { wasAirborne = false; swap(); }
    }

    @Override
    public void onTick() {
        if (!inGame()) return;
        if (cooldown > 0) cooldown--;
        var p = mc.player;
        if (glideTicks >= 0 && --glideTicks < 0) {
            if (wearingElytra() && !p.isOnGround() && !p.isGliding()) {
                p.networkHandler.sendPacket(new ClientCommandC2SPacket(p, ClientCommandC2SPacket.Mode.START_FALL_FLYING));
                if (firework.get()) {
                    int fw = InvUtil.findHotbar(Items.FIREWORK_ROCKET);
                    if (fw != -1) dev.shatter.util.ItemUse.use(fw, null, null, true);
                }
            }
        }
        if (wearingElytra() && !p.isOnGround()) wasAirborne = true;
        if (autoElytra.get() && !wearingElytra() && !p.isOnGround() && p.fallDistance >= fallDist.get() && !p.isTouchingWater()) {
            swap();
        } else if (autoChest.get() && wearingElytra() && p.isOnGround() && wasAirborne) {
            if (swap()) wasAirborne = false;
        }
    }
}
