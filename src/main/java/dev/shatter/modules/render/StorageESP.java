package dev.shatter.modules.render;

import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.render.Projection;
import dev.shatter.render.Render2D;
import dev.shatter.setting.BoolSetting;
import dev.shatter.setting.NumberSetting;
import net.minecraft.block.entity.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.chunk.WorldChunk;

/** Highlights chests, shulkers, ender chests and barrels through walls (stash hunting). */
public class StorageESP extends Module {
    private final BoolSetting chests = bool("Chests", "Chests and trapped chests", true);
    private final BoolSetting shulkers = bool("Shulkers", "Shulker boxes", true);
    private final BoolSetting enderChests = bool("Ender Chests", "Ender chests", true);
    private final BoolSetting barrels = bool("Barrels", "Barrels", false);
    private final BoolSetting other = bool("Hoppers etc.", "Hoppers, droppers, dispensers, furnaces", false);
    private final NumberSetting range = number("Range", "Max distance in blocks", 64, 16, 160, 8);
    private final NumberSetting maxCount = number("Max", "Max boxes drawn (performance)", 150, 20, 500, 10);

    public StorageESP() { super("StorageESP", "See storage blocks through walls", Category.RENDER); }

    private int colorFor(BlockEntity be) {
        if (be instanceof ShulkerBoxBlockEntity) return shulkers.get() ? 0xFFFF6BD6 : 0;
        if (be instanceof EnderChestBlockEntity) return enderChests.get() ? 0xFFA45CFF : 0;
        if (be instanceof ChestBlockEntity) return chests.get() ? 0xFFFFB347 : 0; // also trapped chests
        if (be instanceof BarrelBlockEntity) return barrels.get() ? 0xFFC98B5A : 0;
        if (be instanceof HopperBlockEntity || be instanceof DispenserBlockEntity || be instanceof AbstractFurnaceBlockEntity)
            return other.get() ? 0xFFB0B0C0 : 0;
        return 0;
    }

    @Override
    public void onRender2D(DrawContext ctx, float tickDelta) {
        if (!inGame() || mc.options.hudHidden) return;
        Projection.setup(tickDelta);
        int cr = (int) Math.ceil(range.get() / 16.0);
        ChunkPos pc = mc.player.getChunkPos();
        double r2 = range.get() * range.get();
        int drawn = 0;
        for (int cx = pc.x - cr; cx <= pc.x + cr; cx++) {
            for (int cz = pc.z - cr; cz <= pc.z + cr; cz++) {
                WorldChunk chunk = mc.world.getChunkManager().getWorldChunk(cx, cz);
                if (chunk == null) continue;
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (drawn >= maxCount.getInt()) return;
                    int color = colorFor(be);
                    if (color == 0) continue;
                    BlockPos p = be.getPos();
                    if (mc.player.squaredDistanceTo(Vec3d.ofCenter(p)) > r2) continue;
                    if (box(ctx, p, color)) drawn++;
                }
            }
        }
    }

    /** Projects the block's 8 corners and draws the 2D bounds. */
    private boolean box(DrawContext ctx, BlockPos p, int color) {
        float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        for (int i = 0; i < 8; i++) {
            Vec3d c = new Vec3d(p.getX() + 0.0625 + (i & 1) * 0.875, p.getY() + ((i >> 1) & 1) * 0.875, p.getZ() + 0.0625 + ((i >> 2) & 1) * 0.875);
            float[] s = Projection.project(c);
            if (s[2] == 0) return false; // behind the camera
            minX = Math.min(minX, s[0]); minY = Math.min(minY, s[1]);
            maxX = Math.max(maxX, s[0]); maxY = Math.max(maxY, s[1]);
        }
        float w = maxX - minX, h = maxY - minY;
        if (w < 1 || h < 1 || w > 2000) return false;
        float r = Math.min(4, Math.min(w, h) / 3);
        Render2D.roundRect(ctx, minX, minY, w, h, r, (color & 0xFFFFFF) | 0x28000000);
        Render2D.roundOutline(ctx, minX, minY, w, h, r, (color & 0xFFFFFF) | 0xD0000000);
        return true;
    }

    @Override public boolean isWorldOverlay() { return true; }
}
