package dev.shatter.modules.mace;

import dev.shatter.Shatter;
import dev.shatter.mixin.MinecraftClientAccessor;
import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.BoolSetting;
import dev.shatter.setting.KeySetting;
import dev.shatter.setting.ModeSetting;
import dev.shatter.setting.NumberSetting;
import dev.shatter.util.ItemUse;
import net.minecraft.client.util.InputUtil;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;

/**
 * Spear tricks (1.21.11 spears):
 *  - Charge Key: hold it -> switches to your spear and charges (like holding right click); let go -> back to your item.
 *  - Lunge Key: press it -> switches to your spear, jabs (Lunge enchant dashes you forward) and switches back.
 */
public class SpearSwap extends Module {
    private final KeySetting chargeKey = key("Charge Key", "Hold: spear charge attack, release: switch back");
    private final KeySetting lungeKey = key("Lunge Key", "Press: spear jab / lunge, then switch back");
    private final ModeSetting prefer = mode("Prefer", "Which spear to pick", "Lunge", "Lunge", "Best Material", "Any");
    private final NumberSetting swapBackDelay = number("Swap Back Delay", "Ticks before switching back after a jab (1 tick = 50ms)", 2, 0, 20, 1);
    private final BoolSetting swapBack = bool("Swap Back", "Go back to your old slot", true);

    private int prevSlot = -1, backTimer = -1;
    private boolean charging;

    public SpearSwap() { super("SpearSwap", "Spear charge / lunge on a key, then back to your item", Category.MACE); }

    private int findSpear() {
        int best = -1, bestScore = -1;
        for (int i = 0; i < 9; i++) {
            ItemStack s = mc.player.getInventory().getStack(i);
            if (!s.isIn(ItemTags.SPEARS)) continue;
            String id = s.getItem().toString();
            int score = 1;
            if (prefer.is("Lunge")) score += AutoMace.level(s, Enchantments.LUNGE) * 10;
            if (!prefer.is("Any")) score += id.contains("netherite") ? 6 : id.contains("diamond") ? 5 : id.contains("iron") ? 4 : id.contains("copper") ? 3 : id.contains("stone") ? 2 : 0;
            if (score > bestScore) { bestScore = score; best = i; }
        }
        return best;
    }

    private boolean select() {
        int spear = findSpear();
        if (spear == -1) { Shatter.notify("No spear in hotbar"); return false; }
        var inv = mc.player.getInventory();
        if (prevSlot == -1) prevSlot = inv.getSelectedSlot();
        inv.setSelectedSlot(spear);
        return true;
    }

    @Override
    public void onKeyPressed(int key) {
        if (!inGame() || key < 0 || mc.currentScreen != null) return;
        if (key == lungeKey.get()) {
            if (!select()) return;
            ((MinecraftClientAccessor) mc).shatter$doAttack();
            backTimer = swapBackDelay.getInt();
        } else if (key == chargeKey.get() && !charging) {
            if (!select()) return;
            charging = true;
        }
    }

    @Override
    public void onTick() {
        if (!inGame()) return;
        if (charging) {
            boolean held = chargeKey.get() >= 0 && InputUtil.isKeyPressed(mc.getWindow(), chargeKey.get());
            if (held && mc.player.getMainHandStack().isIn(ItemTags.SPEARS)) {
                mc.options.useKey.setPressed(true);
            } else {
                mc.options.useKey.setPressed(false);
                charging = false;
                backTimer = 1;
            }
        }
        if (backTimer >= 0 && --backTimer < 0) {
            if (swapBack.get() && prevSlot != -1) mc.player.getInventory().setSelectedSlot(prevSlot);
            prevSlot = -1;
        }
    }

    @Override public void onDisable() {
        if (charging && inGame()) mc.options.useKey.setPressed(false);
        charging = false;
    }
}
