package dev.shatter.modules.render;

import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.render.Projection;
import dev.shatter.render.Render2D;
import dev.shatter.render.Theme;
import dev.shatter.setting.BoolSetting;
import dev.shatter.setting.ModeSetting;
import dev.shatter.setting.NumberSetting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** When you hit something it "shatters": purple crystal shards burst out of it. */
public class HitEffects extends Module {
    private final ModeSetting mode = mode("Effect", "What appears when you hit", "Shards", "Shards", "Ring", "Both");
    private final NumberSetting amount = number("Shards", "How many shards per hit", 10, 3, 30, 1).visibleWhen(() -> !mode.is("Ring"));
    private final NumberSetting duration = number("Duration", "Seconds the effect lasts", 0.7, 0.2, 2, 0.1);
    private final BoolSetting crystals = bool("On Crystals", "Also when you break end crystals", false);

    private record Shard(Vec3d origin, Vec3d vel, long time, float spin, float colorT) {}
    private record Ring(Vec3d pos, long time) {}
    private final List<Shard> shards = new ArrayList<>();
    private final List<Ring> rings = new ArrayList<>();
    private final Random rnd = new Random();

    public HitEffects() { super("HitEffects", "Crystal shards burst out when you hit", Category.RENDER); }

    @Override
    public void onAttackPost(Entity target) {
        if (!(target instanceof LivingEntity) && !(crystals.get() && target instanceof net.minecraft.entity.decoration.EndCrystalEntity)) return;
        long now = System.currentTimeMillis();
        Vec3d c = target.getBoundingBox().getCenter();
        if (!mode.is("Ring")) {
            for (int i = 0; i < amount.getInt(); i++) {
                Vec3d v = new Vec3d(rnd.nextGaussian(), Math.abs(rnd.nextGaussian()) * 0.8 + 0.3, rnd.nextGaussian()).normalize().multiply(2.2 + rnd.nextDouble() * 2);
                shards.add(new Shard(c, v, now, rnd.nextFloat() * 6.28f, rnd.nextFloat()));
            }
        }
        if (!mode.is("Shards")) rings.add(new Ring(c, now));
        if (shards.size() > 400) shards.subList(0, shards.size() - 400).clear();
    }

    @Override public void onDisable() { shards.clear(); rings.clear(); }

    @Override
    public void onRender2D(DrawContext ctx, float tickDelta) {
        if (!inGame() || mc.options.hudHidden || (shards.isEmpty() && rings.isEmpty())) return;
        Projection.setup(tickDelta);
        long now = System.currentTimeMillis();
        float life = (float) (duration.get() * 1000);
        for (Iterator<Shard> it = shards.iterator(); it.hasNext(); ) {
            Shard s = it.next();
            float t = (now - s.time()) / life;
            if (t >= 1) { it.remove(); continue; }
            float sec = (now - s.time()) / 1000f;
            Vec3d p = s.origin().add(s.vel().multiply(sec * (1 - t * 0.5))).add(0, -4.5 * sec * sec, 0);
            float[] sc = Projection.project(p);
            if (sc[2] == 0) continue;
            float dist = (float) Math.max(1, p.distanceTo(mc.gameRenderer.getCamera().getCameraPos()));
            float size = Math.max(3f, 34f / dist) * (1 - t * 0.5f);
            float ang = s.spin() + sec * 9;
            float dx = (float) Math.cos(ang) * size, dy = (float) Math.sin(ang) * size;
            int a = (int) (255 * (1 - t));
            int col = Theme.withAlpha(Theme.accent(s.colorT()), a);
            Render2D.glow(ctx, sc[0], sc[1], size * 2.6f, Theme.withAlpha(Theme.accent2(), a / 3));
            Render2D.line(ctx, sc[0] - dx, sc[1] - dy, sc[0] + dx, sc[1] + dy, size * 0.9f, col);
            Render2D.line(ctx, sc[0] - dx * 0.4f, sc[1] - dy * 0.4f, sc[0] + dx * 0.4f, sc[1] + dy * 0.4f, size * 0.35f, Theme.withAlpha(0xFFFFFFFF, a));
        }
        for (Iterator<Ring> it = rings.iterator(); it.hasNext(); ) {
            Ring r = it.next();
            float t = (now - r.time()) / life;
            if (t >= 1) { it.remove(); continue; }
            double rad = 0.3 + t * 1.4;
            int a = (int) (230 * (1 - t));
            float[] prev = null;
            for (int i = 0; i <= 32; i++) {
                double ang = i / 32.0 * Math.PI * 2;
                float[] s = Projection.project(r.pos().add(Math.cos(ang) * rad, 0, Math.sin(ang) * rad));
                if (s[2] == 0) { prev = null; continue; }
                if (prev != null) Render2D.line(ctx, prev[0], prev[1], s[0], s[1], 1.6f, Theme.withAlpha(Theme.accent(i / 32f), a));
                prev = s;
            }
        }
    }

    @Override public boolean isWorldOverlay() { return true; }
}
