package dev.shatter.modules.render;

import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.render.Projection;
import dev.shatter.render.Render2D;
import dev.shatter.render.Theme;
import dev.shatter.render.WorldDraw;
import dev.shatter.setting.BoolSetting;
import dev.shatter.setting.ColorSetting;
import dev.shatter.setting.NumberSetting;
import dev.shatter.setting.StringSetting;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

import java.util.*;

/**
 * Highlights the blocks you choose through walls (ores, spawners, portals...).
 * Type block ids separated by commas, e.g. "diamond_ore, ancient_debris, spawner".
 * Chunks are scanned a few at a time so it never lags.
 */
public class BlockESP extends Module {
    private final StringSetting blocks = text("Blocks", "Block ids, comma separated", "diamond_ore, deepslate_diamond_ore, ancient_debris, spawner");
    private final NumberSetting range = number("Range", "Chunks around you to scan", 4, 1, 10, 1);
    private final NumberSetting maxCount = number("Max", "Max boxes drawn (performance)", 200, 20, 1000, 10);
    private final BoolSetting fill = bool("Fill", "Light fill behind the outline", true);
    private final BoolSetting tracers = bool("Tracers", "Lines from the crosshair to found blocks", false);
    private final BoolSetting themeColor = bool("Theme Color", "Use the SHATTER accent color", false);
    private final ColorSetting color = color("Color", "Box color", 0xFF4DE1FF).visibleWhen(() -> !this.themeColor.get());

    private final Map<Long, List<BlockPos>> found = new HashMap<>();
    private final Map<Long, Long> scannedAt = new HashMap<>();
    private Set<Block> targets = Set.of();
    private String lastText = "";

    public BlockESP() { super("BlockESP", "See chosen blocks (ores, spawners...) through walls", Category.RENDER); }

    @Override public void onEnable() { found.clear(); scannedAt.clear(); lastText = ""; }

    private void parse() {
        if (blocks.get().equals(lastText)) return;
        lastText = blocks.get();
        Set<Block> set = new HashSet<>();
        for (String s : lastText.split(",")) {
            s = s.trim().toLowerCase(Locale.ROOT);
            if (s.isEmpty()) continue;
            Identifier id = Identifier.tryParse(s.contains(":") ? s : "minecraft:" + s);
            if (id != null && Registries.BLOCK.containsId(id)) set.add(Registries.BLOCK.get(id));
        }
        targets = set;
        found.clear();
        scannedAt.clear();
    }

    @Override
    public void onTick() {
        if (!inGame()) return;
        parse();
        if (targets.isEmpty()) return;
        ChunkPos pc = mc.player.getChunkPos();
        int r = range.getInt();
        long now = mc.world.getTime();
        int budget = 3;
        // closest chunks first, rescan every 5 seconds
        for (int d = 0; d <= r && budget > 0; d++) {
            for (int cx = pc.x - d; cx <= pc.x + d && budget > 0; cx++) {
                for (int cz = pc.z - d; cz <= pc.z + d && budget > 0; cz++) {
                    if (Math.max(Math.abs(cx - pc.x), Math.abs(cz - pc.z)) != d) continue;
                    long key = ChunkPos.toLong(cx, cz);
                    Long t = scannedAt.get(key);
                    if (t != null && now - t < 100) continue;
                    WorldChunk chunk = mc.world.getChunkManager().getWorldChunk(cx, cz);
                    if (chunk == null) continue;
                    scan(chunk, key);
                    scannedAt.put(key, now);
                    budget--;
                }
            }
        }
        found.keySet().removeIf(k -> Math.max(Math.abs(ChunkPos.getPackedX(k) - pc.x), Math.abs(ChunkPos.getPackedZ(k) - pc.z)) > r + 1);
        scannedAt.keySet().removeIf(k -> !found.containsKey(k) && Math.max(Math.abs(ChunkPos.getPackedX(k) - pc.x), Math.abs(ChunkPos.getPackedZ(k) - pc.z)) > r + 1);
    }

    private void scan(WorldChunk chunk, long key) {
        List<BlockPos> list = new ArrayList<>();
        ChunkSection[] sections = chunk.getSectionArray();
        int bottom = chunk.getBottomSectionCoord();
        int bx = chunk.getPos().getStartX(), bz = chunk.getPos().getStartZ();
        for (int i = 0; i < sections.length; i++) {
            ChunkSection sec = sections[i];
            if (sec == null || sec.isEmpty() || !sec.hasAny(st -> targets.contains(st.getBlock()))) continue;
            int by = (bottom + i) << 4;
            for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                BlockState st = sec.getBlockState(x, y, z);
                if (targets.contains(st.getBlock())) list.add(new BlockPos(bx + x, by + y, bz + z));
            }
        }
        if (list.isEmpty()) found.remove(key); else found.put(key, list);
    }

    @Override
    public void onRender2D(DrawContext ctx, float tickDelta) {
        if (!inGame() || mc.options.hudHidden || found.isEmpty()) return;
        Projection.setup(tickDelta);
        int c = themeColor.get() ? Theme.accent2() : color.get();
        int drawn = 0;
        float cx = mc.getWindow().getScaledWidth() / 2f, cy = mc.getWindow().getScaledHeight() / 2f;
        for (List<BlockPos> list : found.values()) {
            for (BlockPos p : list) {
                if (drawn >= maxCount.getInt()) return;
                if (!targets.contains(mc.world.getBlockState(p).getBlock())) continue; // mined since the scan
                if (WorldDraw.box(ctx, new Box(p), (c & 0xFFFFFF) | 0xE0000000, 1f, fill.get())) {
                    drawn++;
                    if (tracers.get()) {
                        float[] s = Projection.project(Vec3d.ofCenter(p));
                        Render2D.line(ctx, cx, cy, s[0], s[1], 0.8f, (c & 0xFFFFFF) | 0x90000000);
                    }
                }
            }
        }
    }

    @Override public String getInfo() {
        int n = 0;
        for (List<BlockPos> l : found.values()) n += l.size();
        return String.valueOf(n);
    }

    @Override public boolean isWorldOverlay() { return true; }
}
