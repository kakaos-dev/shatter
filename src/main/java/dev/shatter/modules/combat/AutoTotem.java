package dev.shatter.modules.combat;

import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.BoolSetting;
import dev.shatter.setting.ModeSetting;
import dev.shatter.setting.NumberSetting;
import dev.shatter.util.InvUtil;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Items;

/**
 * Keeps a Totem of Undying in your offhand.
 * Uses the vanilla "swap with offhand" click (like pressing F in the inventory): 1 packet, very fast.
 */
public class AutoTotem extends Module {
    private final ModeSetting mode = mode("Mode", "Strict = always a totem. Smart = only when health is low or offhand is empty", "Strict", "Strict", "Smart");
    private final NumberSetting health = number("Health", "Smart mode: equip below this health (hearts x2)", 14, 1, 36, 1).visibleWhen(() -> mode.is("Smart"));
    private final NumberSetting delay = number("Delay", "Ticks to wait between swaps (0 = instant)", 0, 0, 10, 1);
    private final BoolSetting hotbarFirst = bool("Hotbar First", "Prefer totems from the hotbar", false);

    private int cooldown;
    private int totemCount;

    public AutoTotem() {
        super("AutoTotem", "Puts a totem in your offhand", Category.COMBAT);
    }

    @Override
    public void onEnable() { cooldown = 0; }

    @Override
    public void onTick() {
        if (!inGame()) return;
        var p = mc.player;
        totemCount = InvUtil.count(Items.TOTEM_OF_UNDYING);
        if (cooldown > 0) { cooldown--; return; }
        if (p.isDead() || p.isSpectator()) return;
        if (p.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) return;
        // Offhand module decides what goes in the offhand (it still uses totems when you're low)
        if (dev.shatter.Shatter.modules().get(Offhand.class).isEnabled()) return;

        // Works with no screen or your own inventory open. While a chest etc. is open we wait.
        if (mc.player.currentScreenHandler != mc.player.playerScreenHandler) return;
        if (mc.currentScreen instanceof net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen) return;
        if (!mc.player.currentScreenHandler.getCursorStack().isEmpty()) return; // something on the mouse

        if (mode.is("Smart")) {
            float hp = p.getHealth() + p.getAbsorptionAmount();
            boolean danger = hp <= health.get() || p.fallDistance > 5 || p.isGliding();
            if (!danger && !p.getOffHandStack().isEmpty()) return;
        }

        int slot = InvUtil.find(Items.TOTEM_OF_UNDYING, hotbarFirst.get());
        if (slot == -1 || slot == PlayerInventory.OFF_HAND_SLOT) return;
        InvUtil.swapWithOffhand(slot);
        cooldown = delay.getInt();
    }

    public int getTotemCount() { return totemCount; }

    @Override
    public String getInfo() { return String.valueOf(totemCount); }
}
