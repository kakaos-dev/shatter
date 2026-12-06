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

/** A glowing ribbon that follows you (and other players) as you move. */
public class Trails extends Module {
    private final NumberSetting length = number("Length", "Seconds the trail stays", 1.2, 0.3, 4, 0.1);
    private final NumberSetting width = number("Width", "Line thickness", 2, 0.5, 5, 0.25);
    private final NumberSetting height = number("Height", "How high above your feet", 0.15, 0, 1.8, 0.05);
    private final BoolSetting others = bool("Other Players", "Trails for other players too", false);
    private final BoolSetting glow = bool("Glow", "Soft glow around the trail", true);

    private record Pt(Vec3d pos, long time) {}
    private final Map<UUID, Deque<Pt>> trails = new HashMap<>();

    public Trails() { super("Trails", "Glowing trail behind you", Category.RENDER); }

    @Override public void onDisable() { trails.clear(); }

    @Override
    public void onRender2D(DrawContext ctx, float tickDelta) {
        if (!inGame() || mc.options.hudHidden) return;
        long now = System.currentTimeMillis();
        long life = (long) (length.get() * 1000);
        Set<UUID> seen = new HashSet<>();
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p != mc.player && !others.get()) continue;
            if (p.isSpectator() || p.isInvisible()) continue;
            seen.add(p.getUuid());
            Deque<Pt> q = trails.computeIfAbsent(p.getUuid(), k -> new ArrayDeque<>());
            Vec3d pos = p.getLerpedPos(tickDelta).add(0, height.get(), 0);
            if (q.isEmpty() || q.peekLast().pos().squaredDistanceTo(pos) > 0.0025) q.addLast(new Pt(pos, now));
            while (!q.isEmpty() && now - q.peekFirst().time() > life) q.pollFirst();
        }
        trails.keySet().retainAll(seen);
        Projection.setup(tickDelta);
        Vec3d cam = mc.gameRenderer.getCamera().getCameraPos();
        for (Deque<Pt> q : trails.values()) {
            Pt prev = null;
            float[] ps = null;
            int i = 0, n = q.size();
            for (Pt pt : q) {
                float[] s = pt.pos().squaredDistanceTo(cam) < 0.6 ? null : Projection.project(pt.pos());
                if (s != null && s[2] == 0) s = null;
                if (prev != null && ps != null && s != null) {
                    float age = 1 - (now - pt.time()) / (float) life;
                    float t = i / (float) Math.max(1, n - 1);
                    int c = Theme.accent(t);
                    int a = (int) (255 * age * age);
                    if (glow.get()) Render2D.line(ctx, ps[0], ps[1], s[0], s[1], width.get().floatValue() * 3.2f, Theme.withAlpha(c, a / 7));
                    Render2D.line(ctx, ps[0], ps[1], s[0], s[1], width.get().floatValue(), Theme.withAlpha(c, a));
                }
                prev = pt;
                ps = s;
                i++;
            }
        }
    }

    @Override public boolean isWorldOverlay() { return true; }
}
