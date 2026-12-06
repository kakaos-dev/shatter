package dev.shatter.modules.combat;

import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.setting.BoolSetting;
import dev.shatter.setting.NumberSetting;
import dev.shatter.util.BlockUtil;
import dev.shatter.util.InvUtil;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/** Surrounds your feet with obsidian so crystals can't hit your legs. */
public class Surround extends Module {
    private final NumberSetting blocksPerTick = number("Blocks/Tick", "How many blocks per tick", 4, 1, 8, 1);
    private final BoolSetting center = bool("Center", "Move to the middle of the block first", true);
    private final BoolSetting floor = bool("Floor", "Also place below you if needed", true);
    private final BoolSetting disableOnJump = bool("Disable On Jump", "Turn off when you jump or move up", true);
    private final BoolSetting echest = bool("Use EChest", "Use ender chests when out of obsidian", true);

    private double startY;

    public Surround() { super("Surround", "Puts obsidian around your feet", Category.COMBAT); }

    @Override
    public void onEnable() {
        if (!inGame()) return;
        startY = mc.player.getY();
        if (center.get()) {
            BlockPos p = mc.player.getBlockPos();
            mc.player.setPosition(p.getX() + 0.5, mc.player.getY(), p.getZ() + 0.5);
            mc.player.setVelocity(0, mc.player.getVelocity().y, 0);
        }
    }

    @Override
    public void onTick() {
        if (!inGame()) return;
        if (disableOnJump.get() && mc.player.getY() > startY + 0.4) { setEnabled(false); return; }
        int slot = InvUtil.findHotbar(Items.OBSIDIAN);
        if (slot == -1 && echest.get()) slot = InvUtil.findHotbar(Items.ENDER_CHEST);
        if (slot == -1) return;
        BlockPos feet = BlockPos.ofFloored(mc.player.getX(), mc.player.getY() + 0.3, mc.player.getZ());
        int placed = 0;
        for (Direction d : Direction.Type.HORIZONTAL) {
            if (placed >= blocksPerTick.getInt()) break;
            BlockPos p = feet.offset(d);
            if (!BlockUtil.isReplaceable(p)) continue;
            if (floor.get() && BlockUtil.isReplaceable(p.down()) && BlockUtil.place(p.down(), slot, true)) placed++;
            if (placed < blocksPerTick.getInt() && BlockUtil.place(p, slot, true)) placed++;
        }
    }
}
