package dev.shatter.modules.player;

import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.BoolSetting;
import dev.shatter.setting.NumberSetting;
import net.minecraft.block.BlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;

/** Switches to the best tool while you mine, and back when you stop. */
public class AutoTool extends Module {
    private final BoolSetting swapBack = bool("Swap Back", "Go back to your old slot when you stop mining", true);
    private final NumberSetting backDelay = number("Back Delay", "Ticks after mining before swapping back (1 tick = 50ms)", 4, 0, 40, 1).visibleWhen(swapBack::get);
    private final BoolSetting antiBreak = bool("Anti Break", "Don't use tools that are about to break", true);
    private final NumberSetting minDurability = number("Min Durability", "Uses left to still use a tool", 10, 1, 100, 1).visibleWhen(antiBreak::get);
    private final BoolSetting ignoreSwords = bool("Keep Weapons", "Don't swap away from a sword or mace you hold", false);

    private int prevSlot = -1, idle;

    public AutoTool() { super("AutoTool", "Picks the best tool while you mine", Category.PLAYER); }

    private boolean usable(ItemStack s) {
        if (!antiBreak.get() || !s.isDamageable()) return true;
        return s.getMaxDamage() - s.getDamage() > minDurability.getInt();
    }

    @Override
    public void onTick() {
        if (!inGame()) return;
        var inv = mc.player.getInventory();
        boolean mining = mc.interactionManager.isBreakingBlock() && mc.crosshairTarget instanceof BlockHitResult bh && bh.getType() == HitResult.Type.BLOCK;
        if (!mining) {
            if (prevSlot != -1 && ++idle > backDelay.getInt()) {
                if (swapBack.get()) inv.setSelectedSlot(prevSlot);
                prevSlot = -1;
            }
            return;
        }
        idle = 0;
        if (ignoreSwords.get() && prevSlot == -1) {
            String id = mc.player.getMainHandStack().getItem().toString();
            if (id.contains("sword") || id.contains("mace")) return;
        }
        BlockState state = mc.world.getBlockState(((BlockHitResult) mc.crosshairTarget).getBlockPos());
        int cur = inv.getSelectedSlot();
        int best = cur;
        float bestScore = score(inv.getStack(cur), state);
        for (int i = 0; i < 9; i++) {
            ItemStack s = inv.getStack(i);
            if (!usable(s)) continue;
            float sc = score(s, state);
            if (sc > bestScore + 0.01f) { bestScore = sc; best = i; }
        }
        if (best != cur) {
            if (prevSlot == -1) prevSlot = cur;
            inv.setSelectedSlot(best);
        }
    }

    private float score(ItemStack s, BlockState state) {
        if (s.isEmpty()) return 1f;
        float sp = s.getMiningSpeedMultiplier(state);
        if (state.isToolRequired() && !s.isSuitableFor(state)) sp *= 0.1f;
        return sp;
    }
}
