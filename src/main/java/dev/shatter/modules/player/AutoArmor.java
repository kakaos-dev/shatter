package dev.shatter.modules.player;

import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.BoolSetting;
import dev.shatter.setting.NumberSetting;
import dev.shatter.util.InvUtil;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.EquippableComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.screen.slot.SlotActionType;

/** Puts on your best armor automatically. */
public class AutoArmor extends Module {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private final NumberSetting delay = number("Delay", "Ticks between swaps", 2, 0, 10, 1);
    private final BoolSetting keepElytra = bool("Keep Elytra", "Don't swap your elytra for a chestplate", true);
    private final BoolSetting blastPriority = bool("Blast Prot", "Prefer Blast Protection (crystal PvP)", true);
    private int cooldown;

    public AutoArmor() { super("AutoArmor", "Equips your best armor", Category.PLAYER); }

    @Override
    public void onTick() {
        if (!inGame() || cooldown-- > 0) return;
        var p = mc.player;
        if (p.currentScreenHandler != p.playerScreenHandler || !p.currentScreenHandler.getCursorStack().isEmpty()) return;
        if (mc.currentScreen instanceof net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen) return;
        for (int i = 0; i < SLOTS.length; i++) {
            EquipmentSlot slot = SLOTS[i];
            ItemStack worn = p.getEquippedStack(slot);
            if (slot == EquipmentSlot.CHEST && keepElytra.get() && worn.isOf(Items.ELYTRA)) continue;
            if (EnchantmentHelper.hasAnyEnchantmentsWith(worn, net.minecraft.component.EnchantmentEffectComponentTypes.PREVENT_ARMOR_CHANGE)) continue;
            float bestScore = score(worn, slot);
            int best = -1;
            for (int s = 0; s < 36; s++) {
                ItemStack st = p.getInventory().getStack(s);
                EquippableComponent eq = st.get(DataComponentTypes.EQUIPPABLE);
                if (eq == null || eq.slot() != slot || st.isOf(Items.ELYTRA)) continue;
                float sc = score(st, slot);
                if (sc > bestScore) { bestScore = sc; best = s; }
            }
            if (best == -1) continue;
            int armorScreenSlot = 5 + i; // head=5, chest=6, legs=7, feet=8
            int from = InvUtil.toScreenSlot(best);
            int sync = p.playerScreenHandler.syncId;
            if (worn.isEmpty()) {
                mc.interactionManager.clickSlot(sync, from, 0, SlotActionType.QUICK_MOVE, p);
            } else {
                mc.interactionManager.clickSlot(sync, from, 0, SlotActionType.PICKUP, p);
                mc.interactionManager.clickSlot(sync, armorScreenSlot, 0, SlotActionType.PICKUP, p);
                mc.interactionManager.clickSlot(sync, from, 0, SlotActionType.PICKUP, p);
            }
            cooldown = delay.getInt();
            return; // one piece per tick
        }
    }

    private float score(ItemStack st, EquipmentSlot slot) {
        if (st.isEmpty()) return 0;
        final float[] v = {0, 0};
        st.applyAttributeModifiers(slot, (attr, mod) -> {
            if (attr.matches(EntityAttributes.ARMOR)) v[0] += (float) mod.value();
            else if (attr.matches(EntityAttributes.ARMOR_TOUGHNESS)) v[1] += (float) mod.value();
        });
        float score = v[0] * 10 + v[1] * 4;
        for (Object2IntMap.Entry<RegistryEntry<Enchantment>> e : st.getEnchantments().getEnchantmentEntries()) {
            if (e.getKey().matchesKey(Enchantments.PROTECTION)) score += e.getIntValue() * 3;
            else if (e.getKey().matchesKey(Enchantments.BLAST_PROTECTION)) score += e.getIntValue() * (blastPriority.get() ? 5 : 2);
        }
        return score + 0.01f; // worn item wins ties
    }
}
