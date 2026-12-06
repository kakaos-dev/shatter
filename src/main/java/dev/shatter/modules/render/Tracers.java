package dev.shatter.modules.render;

import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.render.Projection;
import dev.shatter.render.Render2D;
import dev.shatter.render.Theme;
import dev.shatter.setting.BoolSetting;
import dev.shatter.setting.NumberSetting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

/** Glowing lines from your crosshair to players (and more). */
public class Tracers extends Module {
    private final BoolSetting players = bool("Players", "Lines to players", true);
    private final BoolSetting crystals = bool("Crystals", "Lines to end crystals", false);
    private final BoolSetting hostiles = bool("Hostiles", "Lines to monsters", false);
    private final NumberSetting range = number("Range", "Max distance", 128, 16, 256, 8);
    private final NumberSetting width = number("Width", "Line thickness", 1.0, 0.5, 3, 0.25);

    public Tracers() { super("Tracers", "Lines to players", Category.RENDER); }

    @Override
    public void onRender2D(DrawContext ctx, float tickDelta) {
        if (!inGame() || mc.options.hudHidden) return;
        Projection.setup(tickDelta);
        float cx = mc.getWindow().getScaledWidth() / 2f, cy = mc.getWindow().getScaledHeight() / 2f;
        double r2 = range.get() * range.get();
        for (Entity e : mc.world.getEntities()) {
            if (e == mc.player || !e.isAlive()) continue;
            int color;
            if (e instanceof PlayerEntity && players.get()) color = Theme.accent2();
            else if (e instanceof EndCrystalEntity && crystals.get()) color = 0xFFFF4DD8;
            else if (e instanceof Monster && hostiles.get()) color = 0xFFFF5555;
            else continue;
            double d2 = e.squaredDistanceTo(mc.player);
            if (d2 > r2) continue;
            Vec3d pos = e.getLerpedPos(tickDelta).add(0, e.getHeight() / 2, 0);
            float[] s = Projection.project(pos);
            float fade = (float) Math.max(0.35, 1 - Math.sqrt(d2) / range.get());
            int c = Theme.withAlpha(color, (int) (220 * fade));
            Render2D.line(ctx, cx, cy, s[0], s[1], width.getFloat() * 2.5f, Theme.withAlpha(color, (int) (40 * fade)));
            Render2D.line(ctx, cx, cy, s[0], s[1], width.getFloat(), c);
            if (s[2] > 0) Render2D.glow(ctx, s[0], s[1], 6, Theme.withAlpha(color, (int) (160 * fade)));
        }
    }

    @Override public boolean isWorldOverlay() { return true; }
}
