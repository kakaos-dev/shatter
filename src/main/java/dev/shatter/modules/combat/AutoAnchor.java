package dev.shatter.modules.combat;

import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.BoolSetting;
import dev.shatter.setting.ModeSetting;
import dev.shatter.setting.NumberSetting;
import dev.shatter.util.CrystalDamage;
import dev.shatter.util.InvUtil;
import dev.shatter.util.RotationUtil;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.RespawnAnchorBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Respawn-anchor PvP (overworld / end): place an anchor next to the enemy, charge it with
 * glowstone and blow it up - all in one tick. Same safety checks as AutoCrystal.
 */
public class AutoAnchor extends Module {
    { section("TARGETING"); }
    private final ModeSetting targets = mode("Targets", "Who to attack (Mobs is good for practice)", "Players", "Players", "Players+Mobs");
    private final NumberSetting targetRange = number("Target Range", "Max distance to an enemy", 10, 4, 16, 0.5);
    private final NumberSetting placeRange = number("Place Range", "How far you place anchors", 4.5, 1, 6, 0.1);
    { section("DAMAGE"); }
    private final NumberSetting minDamage = number("Min Damage", "Min damage to the enemy", 7, 0, 36, 0.5);
    private final NumberSetting maxSelf = number("Max Self-Dmg", "Max damage to yourself", 8, 0, 36, 0.5);
    private final BoolSetting antiSuicide = bool("Anti-Suicide", "Never do something that would kill you", true);
    { section("ACTIONS"); }
    private final NumberSetting delay = number("Delay", "Ticks between anchors", 2, 0, 20, 1);
    private final BoolSetting rotate = bool("Rotate", "Look at the anchor (strict anticheats)", false);
    private final BoolSetting swapBack = bool("Swap Back", "Go back to your old slot", true);

    private LivingEntity target;
    private int timer;
    private boolean warnedNether;

    public AutoAnchor() { super("AutoAnchor", "Respawn anchor PvP (not in the Nether)", Category.COMBAT); }

    public LivingEntity getTarget() { return target; }

    @Override public void onEnable() { timer = 0; warnedNether = false; }

    @Override
    public void onTick() {
        target = null;
        if (!inGame() || mc.player.isDead()) return;
        if (mc.world.getRegistryKey() == World.NETHER) {
            if (!warnedNether) { dev.shatter.Shatter.notify("AutoAnchor: anchors don't explode in the Nether"); warnedNether = true; }
            return;
        }
        if (timer > 0) { timer--; return; }
        int anchorSlot = InvUtil.findHotbar(Items.RESPAWN_ANCHOR);
        int glowSlot = InvUtil.findHotbar(Items.GLOWSTONE);
        if (anchorSlot == -1 || glowSlot == -1) return;
        if (mc.player.isUsingItem()) return;

        List<LivingEntity> enemies = findTargets();
        if (enemies.isEmpty()) return;
        target = enemies.get(0);
        dev.shatter.util.CombatTracker.markTarget(target);

        BlockPos best = null;
        float bestDmg = 0;
        Vec3d eyes = mc.player.getEyePos();
        double r = placeRange.get();
        int ir = (int) Math.ceil(r);
        BlockPos c = mc.player.getBlockPos();
        for (int x = -ir; x <= ir; x++) for (int y = -ir; y <= ir; y++) for (int z = -ir; z <= ir; z++) {
            BlockPos p = c.add(x, y, z);
            Vec3d center = Vec3d.ofCenter(p);
            if (eyes.squaredDistanceTo(center) > r * r) continue;
            BlockState st = mc.world.getBlockState(p);
            boolean existing = st.isOf(Blocks.RESPAWN_ANCHOR);
            if (!existing && (!st.isReplaceable() || !dev.shatter.util.BlockUtil.isFree(p) || dev.shatter.util.BlockUtil.findSide(p) == null)) continue;
            boolean any = false;
            for (LivingEntity t : enemies) if (CrystalDamage.maxRaw(t, center, 5f) >= minDamage.get()) { any = true; break; }
            if (!any) continue;
            float dmg = 0;
            for (LivingEntity t : enemies) dmg = Math.max(dmg, CrystalDamage.damage(t, center, 5f));
            if (dmg < minDamage.get() || dmg <= bestDmg) continue;
            float self = CrystalDamage.damage(mc.player, center, 5f);
            if (self > maxSelf.get()) continue;
            if (antiSuicide.get() && self >= mc.player.getHealth() + mc.player.getAbsorptionAmount() - 0.5f) continue;
            bestDmg = dmg;
            best = p;
        }
        if (best == null) return;

        var inv = mc.player.getInventory();
        int prev = inv.getSelectedSlot();
        if (rotate.get()) RotationUtil.lookPacket(Vec3d.ofCenter(best));
        // 1) place (if there is no anchor yet)
        if (!mc.world.getBlockState(best).isOf(Blocks.RESPAWN_ANCHOR)) {
            if (!dev.shatter.util.BlockUtil.place(best, anchorSlot, true)) return;
        }
        BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(best).add(0, 0.5, 0), Direction.UP, best, false);
        // 2) charge with glowstone
        inv.setSelectedSlot(glowSlot);
        mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, hit);
        // 3) explode (use it with anything that is not glowstone)
        inv.setSelectedSlot(anchorSlot);
        mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, hit);
        mc.player.swingHand(Hand.MAIN_HAND);
        if (swapBack.get()) inv.setSelectedSlot(prev);
        timer = delay.getInt();
    }

    private List<LivingEntity> findTargets() {
        List<LivingEntity> list = new ArrayList<>();
        double r = targetRange.get();
        for (Entity ent : mc.world.getOtherEntities(mc.player, mc.player.getBoundingBox().expand(r), en -> en instanceof LivingEntity)) {
            LivingEntity e = (LivingEntity) ent;
            if (!e.isAlive() || e.squaredDistanceTo(mc.player) > r * r) continue;
            if (e instanceof PlayerEntity p) { if (p.isCreative() || p.isSpectator()) continue; }
            else if (targets.is("Players")) continue;
            if (e instanceof net.minecraft.entity.decoration.ArmorStandEntity) continue;
            list.add(e);
        }
        list.sort(Comparator.comparingDouble(e -> e.squaredDistanceTo(mc.player)));
        return list.size() > 3 ? list.subList(0, 3) : list;
    }

    @Override public String getInfo() { return target == null ? null : target.getName().getString(); }
}
