package dev.shatter.util;

import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/** Placing blocks against a neighbour, like a player would. */
public final class BlockUtil {
    private BlockUtil() {}

    private static MinecraftClient mc() { return MinecraftClient.getInstance(); }

    public static boolean isReplaceable(BlockPos pos) {
        BlockState s = mc().world.getBlockState(pos);
        return s.isReplaceable();
    }

    /** No entities (except items/xp) inside the block. */
    public static boolean isFree(BlockPos pos) {
        for (Entity e : mc().world.getOtherEntities(null, new Box(pos))) {
            if (e instanceof ItemEntity || e instanceof ExperienceOrbEntity || e.isSpectator()) continue;
            return false;
        }
        return true;
    }

    /** Finds a solid neighbour we can click on. */
    public static Direction findSide(BlockPos pos) {
        for (Direction d : Direction.values()) {
            BlockPos n = pos.offset(d);
            BlockState s = mc().world.getBlockState(n);
            if (!s.isReplaceable() && !s.getCollisionShape(mc().world, n).isEmpty()) return d;
        }
        return null;
    }

    /** Places the block in hotbar slot {@code slot} at pos. Switches back afterwards. */
    public static boolean place(BlockPos pos, int slot, boolean swing) {
        if (slot < 0 || !isReplaceable(pos) || !isFree(pos)) return false;
        Direction side = findSide(pos);
        if (side == null) return false;
        BlockPos neighbour = pos.offset(side);
        Direction face = side.getOpposite();
        Vec3d hit = Vec3d.ofCenter(neighbour).add(Vec3d.of(face.getVector()).multiply(0.5));
        if (mc().player.getEyePos().squaredDistanceTo(hit) > 4.5 * 4.5) return false;
        var inv = mc().player.getInventory();
        int prev = inv.getSelectedSlot();
        inv.setSelectedSlot(slot);
        mc().interactionManager.interactBlock(mc().player, Hand.MAIN_HAND, new BlockHitResult(hit, face, neighbour, false));
        if (swing) mc().player.swingHand(Hand.MAIN_HAND);
        inv.setSelectedSlot(prev);
        return true;
    }
}
