package dev.shatter.modules.player;

import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.BoolSetting;
import dev.shatter.setting.NumberSetting;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.Set;

/** Eats food from your hotbar when you are hungry (or a gapple when low). */
public class AutoEat extends Module {
    private static final Set<net.minecraft.item.Item> BAD = Set.of(Items.ROTTEN_FLESH, Items.SPIDER_EYE, Items.POISONOUS_POTATO,
            Items.PUFFERFISH, Items.CHORUS_FRUIT, Items.SUSPICIOUS_STEW);

    private final NumberSetting hunger = number("Hunger", "Eat at or below this hunger (20 = full)", 14, 1, 19, 1);
    private final BoolSetting gapples = bool("Gapple Low HP", "Eat a golden apple when health is low", true);
    private final NumberSetting health = number("Health", "Gapple below this health", 10, 1, 19, 1).visibleWhen(gapples::get);

    private boolean eating;
    private int prevSlot = -1;
    private int timer;

    public AutoEat() { super("AutoEat", "Eats automatically", Category.PLAYER); }

    public boolean isEating() { return eating; }

    @Override
    public void onTick() {
        if (!inGame()) return;
        var p = mc.player;
        if (eating) {
            timer++;
            ItemStack held = p.getMainHandStack();
            boolean done = !held.contains(DataComponentTypes.FOOD) || timer > 60
                    || !wantsToEat() && timer > 35;
            if (done) { stop(); return; }
            mc.options.useKey.setPressed(true);
            return;
        }
        if (mc.currentScreen != null || p.isUsingItem() || !wantsToEat()) return;
        int slot = findFood();
        if (slot == -1) return;
        prevSlot = p.getInventory().getSelectedSlot();
        p.getInventory().setSelectedSlot(slot);
        eating = true;
        timer = 0;
        mc.options.useKey.setPressed(true);
    }

    private boolean wantsToEat() {
        var p = mc.player;
        boolean lowHp = gapples.get() && p.getHealth() <= health.get();
        return p.getHungerManager().getFoodLevel() <= hunger.get() || lowHp;
    }

    private int findFood() {
        var p = mc.player;
        boolean lowHp = gapples.get() && p.getHealth() <= health.get();
        int best = -1, bestScore = -1;
        for (int i = 0; i < 9; i++) {
            ItemStack s = p.getInventory().getStack(i);
            var food = s.get(DataComponentTypes.FOOD);
            if (food == null || BAD.contains(s.getItem())) continue;
            boolean gap = s.isOf(Items.GOLDEN_APPLE) || s.isOf(Items.ENCHANTED_GOLDEN_APPLE);
            if (gap && !lowHp) continue; // save gapples for fights
            int score = gap && lowHp ? 100 : food.nutrition();
            if (score > bestScore) { bestScore = score; best = i; }
        }
        return best;
    }

    private void stop() {
        eating = false;
        mc.options.useKey.setPressed(false);
        if (prevSlot != -1) mc.player.getInventory().setSelectedSlot(prevSlot);
        prevSlot = -1;
    }

    @Override
    public void onDisable() { if (eating && inGame()) stop(); eating = false; }
}
