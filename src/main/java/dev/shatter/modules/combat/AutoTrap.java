package dev.shatter.modules.combat;

import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.BoolSetting;
import dev.shatter.setting.ModeSetting;
import dev.shatter.setting.NumberSetting;
import dev.shatter.util.BlockUtil;
import dev.shatter.util.InvUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.ArrayList;
import java.util.List;

/** Builds an obsidian box around the closest enemy so they can't escape. */
public class AutoTrap extends Module {
    private final ModeSetting targets = mode("Targets", "Who to trap", "Players", "Players", "Players+Mobs");
    private final NumberSetting range = number("Range", "Max distance to the enemy", 4.5, 2, 6, 0.1);
    private final NumberSetting blocksPerTick = number("Blocks/Tick", "Blocks placed per tick", 2, 1, 6, 1);
    private final BoolSetting top = bool("Top", "Also cover their head", true);
    private final BoolSetting feet = bool("Feet Layer", "Also place at their feet level", true);
    private LivingEntity target;

    public AutoTrap() { super("AutoTrap", "Traps the enemy in obsidian", Category.COMBAT); }

    @Override
    public void onTick() {
        target = null;
        if (!inGame()) return;
        int slot = InvUtil.findHotbar(Items.OBSIDIAN);
        if (slot == -1) return;
        double r = range.get() + 1.5;
        LivingEntity best = null;
        for (Entity e : mc.world.getOtherEntities(mc.player, mc.player.getBoundingBox().expand(r), en -> en instanceof LivingEntity)) {
            LivingEntity le = (LivingEntity) e;
            if (!le.isAlive()) continue;
            if (le instanceof PlayerEntity p) { if (p.isCreative() || p.isSpectator()) continue; }
            else if (targets.is("Players")) continue;
            if (best == null || le.squaredDistanceTo(mc.player) < best.squaredDistanceTo(mc.player)) best = le;
        }
        if (best == null || best.squaredDistanceTo(mc.player) > r * r) return;
        target = best;
        BlockPos f = best.getBlockPos();
        List<BlockPos> plan = new ArrayList<>();
        for (Direction d : Direction.Type.HORIZONTAL) if (feet.get()) plan.add(f.offset(d));
        for (Direction d : Direction.Type.HORIZONTAL) plan.add(f.up().offset(d));
        if (top.get()) { plan.add(f.up(2).offset(Direction.NORTH)); plan.add(f.up(2)); }
        int placed = 0;
        for (BlockPos p : plan) {
            if (placed >= blocksPerTick.getInt()) break;
            if (!BlockUtil.isReplaceable(p)) continue;
            if (BlockUtil.place(p, slot, true)) placed++;
        }
    }

    @Override public String getInfo() { return target == null ? null : target.getName().getString(); }
}
