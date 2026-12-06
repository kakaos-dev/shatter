package dev.shatter.modules.mace;

import dev.shatter.Shatter;
import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.BoolSetting;
import dev.shatter.setting.ModeSetting;
import dev.shatter.setting.NumberSetting;
import dev.shatter.util.ItemUse;
import dev.shatter.util.RotationUtil;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Hand;

/**
 * Mace PvP:
 *  - Swap: when you hit while falling, it swaps to your mace for that hit (smash attack) and back.
 *  - Auto Hit: while falling onto an enemy it hits them by itself at the best moment.
 */
public class AutoMace extends Module {
    { section("MODE"); }
    private final ModeSetting mode = mode("Mode", "Swap = only your own hits. Auto Hit = also attacks for you", "Auto Hit", "Swap", "Auto Hit");
    private final ModeSetting prefer = mode("Prefer", "Which mace if you have more (Density = damage, Breach = vs armor). DensityAware overrides this", "Density", "Density", "Breach", "Any");
    private final NumberSetting minFall = number("Min Fall", "Fall distance needed (smash needs > 1.5)", 1.6, 1.0, 10, 0.1);
    { section("AUTO HIT"); }
    private final NumberSetting range = number("Range", "Auto Hit reach", 3.2, 2, 4.5, 0.1).visibleWhen(() -> mode.is("Auto Hit"));
    private final NumberSetting hitDelay = number("Hit Delay", "Ticks to wait once in range before hitting (1 tick = 50ms)", 0, 0, 10, 1).visibleWhen(() -> mode.is("Auto Hit"));
    private final BoolSetting players = bool("Players Only", "Auto Hit only players", true).visibleWhen(() -> mode.is("Auto Hit"));
    private final BoolSetting onePerFall = bool("One Hit Per Fall", "Only one auto hit until you land again", true).visibleWhen(() -> mode.is("Auto Hit"));
    { section("SWAP"); }
    private final BoolSetting swapBack = bool("Swap Back", "Go back to your old slot after the hit", true);
    private final NumberSetting swapBackDelay = number("Swap Back Delay", "Ticks before swapping back", 2, 1, 20, 1).visibleWhen(swapBack::get);
    private final BoolSetting shieldBreaker = bool("Shield Breaker", "If the target blocks with a shield, hit with an axe first", true);

    private int returnSlot = -1;
    private int returnDelay, inRangeTicks;
    private boolean hitThisFall;

    public AutoMace() { super("AutoMace", "Smash hits with your mace while falling", Category.MACE); }

    public static AutoMace get() { return Shatter.modules() == null ? null : Shatter.modules().get(AutoMace.class); }

    private boolean falling() {
        var p = mc.player;
        return !p.isOnGround() && p.getVelocity().y < 0 && p.fallDistance >= minFall.get() && !p.isGliding() && !p.isTouchingWater();
    }

    public int findMace(Entity target) {
        String want = prefer.get();
        DensityAware da = DensityAware.get();
        if (da != null && da.isEnabled() && target instanceof LivingEntity le) want = da.choose(le, mc.player.fallDistance);
        int best = -1, bestScore = -1;
        for (int i = 0; i < 9; i++) {
            ItemStack s = mc.player.getInventory().getStack(i);
            if (!s.isOf(Items.MACE)) continue;
            int score = 1;
            if (want.equals("Density")) score += level(s, Enchantments.DENSITY) * 10;
            else if (want.equals("Breach")) score += level(s, Enchantments.BREACH) * 10;
            if (score > bestScore) { bestScore = score; best = i; }
        }
        return best;
    }

    static int level(ItemStack s, RegistryKey<Enchantment> key) {
        for (Object2IntMap.Entry<RegistryEntry<Enchantment>> e : s.getEnchantments().getEnchantmentEntries())
            if (e.getKey().matchesKey(key)) return e.getIntValue();
        return 0;
    }

    private void swapTo(int slot) {
        int cur = mc.player.getInventory().getSelectedSlot();
        if (cur == slot) return;
        if (returnSlot == -1) returnSlot = cur;
        mc.player.getInventory().setSelectedSlot(slot); // attackEntity syncs this to the server before the hit
        returnDelay = swapBackDelay.getInt();
    }

    /** Called right before ANY attack (yours, KillAura, Auto Hit). */
    @Override
    public void onAttack(Entity target) {
        if (!inGame() || !(target instanceof LivingEntity le) || !falling()) return;
        if (mc.player.getMainHandStack().isIn(ItemTags.AXES) && le.isBlocking()) return; // shield break hit
        int mace = findMace(target);
        if (mace != -1) swapTo(mace);
    }

    @Override
    public void onTick() {
        if (!inGame()) return;
        if (returnSlot != -1 && --returnDelay <= 0) {
            if (swapBack.get()) mc.player.getInventory().setSelectedSlot(returnSlot);
            returnSlot = -1;
        }
        if (mc.player.isOnGround()) { hitThisFall = false; inRangeTicks = 0; }
        if (!mode.is("Auto Hit") || (onePerFall.get() && hitThisFall) || !falling() || mc.currentScreen != null) return;
        LivingEntity best = target();
        if (best == null) { inRangeTicks = 0; return; }
        if (findMace(best) == -1) return;
        if (inRangeTicks++ < hitDelay.getInt()) return;
        if (shieldBreaker.get() && best.isBlocking()) {
            int axe = ItemUse.findHotbar(ItemTags.AXES);
            if (axe != -1) {
                swapTo(axe);
                dev.shatter.util.Attack.click(best);
                return; // mace hit next tick
            }
        }
        if (dev.shatter.util.Attack.click(best)) hitThisFall = true; // onAttack() swaps to the mace first
    }

    private LivingEntity target() {
        double r = range.get();
        LivingEntity best = null;
        for (Entity e : mc.world.getOtherEntities(mc.player, mc.player.getBoundingBox().expand(r), en -> en instanceof LivingEntity)) {
            LivingEntity le = (LivingEntity) e;
            if (!le.isAlive() || le.squaredDistanceTo(mc.player.getEyePos()) > r * r) continue;
            if (players.get() && !(le instanceof PlayerEntity)) continue;
            if (le instanceof PlayerEntity p && (p.isCreative() || p.isSpectator())) continue;
            if (best == null || le.squaredDistanceTo(mc.player) < best.squaredDistanceTo(mc.player)) best = le;
        }
        return best;
    }

    @Override public String getInfo() { return mode.get(); }
}
