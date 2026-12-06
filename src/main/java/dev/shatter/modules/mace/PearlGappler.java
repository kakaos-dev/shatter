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

/** Escape combo on one key: throw an ender pearl, then eat a golden apple right away. */
public class PearlGappler extends Module {
    private final KeySetting comboKey = key("Combo Key", "Pearl + gapple");
    private final NumberSetting gappleDelay = number("Gapple Delay", "Ticks after the pearl before eating (1 tick = 50ms)", 1, 0, 20, 1);
    private final BoolSetting enchantedFirst = bool("Enchanted First", "Use enchanted golden apples first", true);
    private final BoolSetting swapBack = bool("Swap Back", "Go back to your old slot when done", true);

    private int timer = -1, eatTicks, backSlot = -1;
    private boolean eating;

    public PearlGappler() { super("PearlGappler", "Pearl away and eat a gapple on one key", Category.MACE); }

    @Override
    public void onKeyPressed(int key) {
        if (!inGame() || key < 0 || key != comboKey.get() || timer >= 0 || eating || mc.currentScreen != null) return;
        int pearl = InvUtil.findHotbar(Items.ENDER_PEARL);
        if (pearl == -1) { Shatter.notify("No ender pearl in hotbar"); return; }
        backSlot = mc.player.getInventory().getSelectedSlot();
        ItemUse.use(pearl, null, null, false);
        timer = gappleDelay.getInt();
        if (timer == 0) startEat();
    }

    private void startEat() {
        timer = -1;
        int g = enchantedFirst.get() ? InvUtil.findHotbar(Items.ENCHANTED_GOLDEN_APPLE) : -1;
        if (g == -1) g = InvUtil.findHotbar(Items.GOLDEN_APPLE);
        if (g == -1) g = InvUtil.findHotbar(Items.ENCHANTED_GOLDEN_APPLE);
        if (g == -1) { Shatter.notify("No golden apple in hotbar"); finish(); return; }
        mc.player.getInventory().setSelectedSlot(g);
        mc.options.useKey.setPressed(true);
        eating = true;
        eatTicks = 0;
    }

    private void finish() {
        mc.options.useKey.setPressed(false);
        if (swapBack.get() && backSlot != -1) mc.player.getInventory().setSelectedSlot(backSlot);
        backSlot = -1;
        eating = false;
    }

    @Override
    public void onTick() {
        if (!inGame()) { timer = -1; eating = false; return; }
        if (timer > 0 && --timer == 0) startEat();
        if (eating) {
            var held = mc.player.getMainHandStack();
            boolean gap = held.isOf(Items.GOLDEN_APPLE) || held.isOf(Items.ENCHANTED_GOLDEN_APPLE);
            if (!gap || ++eatTicks > 40) finish();
            else mc.options.useKey.setPressed(true);
        }
    }

    @Override public void onDisable() { if (eating && inGame()) finish(); }
}
