package dev.shatter.modules.render;

import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.render.Projection;
import dev.shatter.render.Render2D;
import dev.shatter.render.Theme;
import dev.shatter.setting.BoolSetting;
import dev.shatter.setting.NumberSetting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

import java.util.*;

/** Glowing rings on the ground when you jump and land. */
public class JumpCircles extends Module {
    private final NumberSetting size = number("Size", "How big the ring gets", 1.4, 0.5, 3, 0.1);
    private final NumberSetting duration = number("Duration", "Seconds a ring lasts", 0.9, 0.3, 2.5, 0.1);
    private final BoolSetting onLand = bool("On Land", "Ring when you land too", true);
    private final BoolSetting others = bool("Other Players", "Rings for other players too", false);

    private record Circle(Vec3d pos, long time, float scale) {}
    private final List<Circle> circles = new ArrayList<>();
    private final Map<UUID, Boolean> wasOnGround = new HashMap<>();

    public JumpCircles() { super("JumpCircles", "Glowing rings when you jump and land", Category.RENDER); }

    @Override public void onDisable() { circles.clear(); wasOnGround.clear(); }

    @Override
    public void onTick() {
        if (!inGame()) return;
        long now = System.currentTimeMillis();
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p != mc.player && !others.get()) continue;
            boolean ground = p.isOnGround();
            Boolean was = wasOnGround.put(p.getUuid(), ground);
            if (was == null || was == ground) continue;
            if (!ground && p.getVelocity().y > 0.1) circles.add(new Circle(p.getEntityPos().add(0, 0.02, 0), now, 1f));
            else if (ground && onLand.get()) circles.add(new Circle(p.getEntityPos().add(0, 0.02, 0), now, 0.7f));
        }
        if (circles.size() > 60) circles.remove(0);
    }

    @Override
    public void onRender2D(DrawContext ctx, float tickDelta) {
        if (!inGame() || mc.options.hudHidden || circles.isEmpty()) return;
        Projection.setup(tickDelta);
        long now = System.currentTimeMillis();
        float life = (float) (duration.get() * 1000);
        for (Iterator<Circle> it = circles.iterator(); it.hasNext(); ) {
            Circle c = it.next();
            float t = (now - c.time()) / life;
            if (t >= 1) { it.remove(); continue; }
            float ease = 1 - (1 - t) * (1 - t) * (1 - t);
            double r = 0.15 + ease * size.get() * c.scale();
            int a = (int) (240 * (1 - t));
            for (int k = 0; k < 2; k++) {
                double rr = k == 0 ? r : r * 0.7;
                float[] prev = null;
                for (int i = 0; i <= 40; i++) {
                    double ang = i / 40.0 * Math.PI * 2 + t * 2;
                    float[] s = Projection.project(c.pos().add(Math.cos(ang) * rr, 0, Math.sin(ang) * rr));
                    if (s[2] == 0) { prev = null; continue; }
                    int col = Theme.withAlpha(Theme.wave(i / 40f), k == 0 ? a : a / 2);
                    if (prev != null) { if (k == 0) Render2D.line(ctx, prev[0], prev[1], s[0], s[1], 5f, Theme.withAlpha(col, a / 6)); Render2D.line(ctx, prev[0], prev[1], s[0], s[1], k == 0 ? 2.2f : 1.2f, col); }
                    prev = s;
                }
            }
        }
    }

    @Override public boolean isWorldOverlay() { return true; }
}
