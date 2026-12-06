package dev.shatter.render;

import net.minecraft.client.gui.DrawContext;

import java.util.Random;

/** Slow floating light motes - the "mystic" background used by the ClickGUI and main menu. */
public final class Particles {
    private static final class P { float x, y, vx, vy, size, phase, speed; }

    private final P[] ps;
    private final Random rnd = new Random();
    private int w, h;
    private long last = System.nanoTime();

    public Particles(int count) {
        ps = new P[count];
        for (int i = 0; i < count; i++) ps[i] = new P();
    }

    private void reset(P p, boolean anywhere) {
        p.x = rnd.nextFloat() * w;
        p.y = anywhere ? rnd.nextFloat() * h : h + 10;
        p.vx = (rnd.nextFloat() - 0.5f) * 6f;
        p.vy = -(4f + rnd.nextFloat() * 10f);
        p.size = 1.2f + rnd.nextFloat() * rnd.nextFloat() * 4.5f;
        p.phase = rnd.nextFloat() * 6.28f;
        p.speed = 0.6f + rnd.nextFloat() * 1.6f;
    }

    public void render(DrawContext ctx, int width, int height, float alpha) {
        if (!Theme.particles() || alpha <= 0.01f) return;
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - last) / 1e9f);
        last = now;
        if (width != w || height != h) {
            w = width; h = height;
            for (P p : ps) reset(p, true);
        }
        double t = now / 1e9;
        for (int i = 0; i < ps.length; i++) {
            P p = ps[i];
            p.x += (p.vx + (float) Math.sin(t * 0.5 + p.phase) * 3f) * dt;
            p.y += p.vy * dt;
            if (p.y < -10 || p.x < -10 || p.x > w + 10) reset(p, false);
            float tw = 0.45f + 0.55f * (float) Math.sin(t * p.speed + p.phase);
            int a = (int) (alpha * 255 * Math.max(0, tw) * 0.85f);
            int color = Theme.withAlpha(Theme.accent((i % 7) / 6f), a);
            Render2D.glow(ctx, p.x, p.y, p.size * 3.2f, Theme.withAlpha(color, a / 3));
            Render2D.circle(ctx, p.x, p.y, p.size * 0.45f, Theme.withAlpha(Render2D.lerpColor(color, 0xFFFFFFFF, 0.5f), a));
        }
    }
}
