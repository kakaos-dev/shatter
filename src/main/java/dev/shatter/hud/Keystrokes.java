package dev.shatter.hud;

import dev.shatter.render.Anim;
import dev.shatter.render.Render2D;
import dev.shatter.render.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;

import java.util.ArrayDeque;
import java.util.Deque;

/** W A S D / LMB RMB / JUMP boxes with CPS, like the mockup. */
public final class Keystrokes {
    private static final Deque<Long> left = new ArrayDeque<>(), right = new ArrayDeque<>();
    private static final float[] anim = new float[7];

    public static final int WIDTH = 15 * 3 + 2 * 2 + 12;

    private Keystrokes() {}

    public static void onClick(int button) {
        if (MinecraftClient.getInstance().currentScreen != null) return;
        long now = System.currentTimeMillis();
        if (button == 0) left.addLast(now);
        else if (button == 1) right.addLast(now);
    }

    private static int cps(Deque<Long> q) {
        long now = System.currentTimeMillis();
        while (!q.isEmpty() && now - q.peekFirst() > 1000) q.pollFirst();
        return q.size();
    }

    /** Draws the box at x,y. Returns its height. */
    public static int render(DrawContext ctx, int x, int y) {
        MinecraftClient mc = MinecraftClient.getInstance();
        var o = mc.options;
        int k = 15, g = 2; // key size, gap
        int w = k * 3 + g * 2 + 12;
        int h = 6 + k + g + k + g + k + g + 11 + g + 10 + 4;
        HudRenderer.box(ctx, x, y, w, h);
        int ix = x + 6, iy = y + 6;
        key(ctx, 0, o.forwardKey, "W", ix + k + g, iy, k, k);
        iy += k + g;
        key(ctx, 1, o.leftKey, "A", ix, iy, k, k);
        key(ctx, 2, o.backKey, "S", ix + k + g, iy, k, k);
        key(ctx, 3, o.rightKey, "D", ix + (k + g) * 2, iy, k, k);
        iy += k + g;
        int half = (k * 3 + g * 2 - g) / 2;
        key(ctx, 4, o.attackKey, "LMB", ix, iy, half, k);
        key(ctx, 5, o.useKey, "RMB", ix + half + g, iy, k * 3 + g * 2 - half - g, k);
        iy += k + g;
        key(ctx, 6, o.jumpKey, "JUMP", ix, iy, k * 3 + g * 2, 11);
        iy += 11 + g + 1;
        String c = cps(left) + " / " + cps(right) + " CPS";
        Render2D.text(ctx, c, x + (w - Render2D.width(c)) / 2, iy, 0xFFC9B8FF);
        return h;
    }

    private static void key(DrawContext ctx, int i, KeyBinding kb, String label, int x, int y, int w, int h) {
        anim[i] = Anim.smooth(anim[i], kb.isPressed() ? 1f : 0f, 22f);
        float a = anim[i];
        Render2D.roundRect(ctx, x, y, w, h, 4, 0xFF15141F);
        if (a > 0.01f) {
            Render2D.softShadow(ctx, x, y, w, h, 5, Theme.withAlpha(Theme.accent2(), (int) (0x70 * a)));
            Render2D.gradientRoundRect(ctx, x, y, w, h, 4, Render2D.lerpColor(0xFF15141F, Theme.accent1(), a), Render2D.lerpColor(0xFF15141F, Theme.accent2(), a));
        }
        Render2D.roundOutline(ctx, x, y, w, h, 4, 0x26FFFFFF);
        int tc = Render2D.lerpColor(0xFFB9B6CF, 0xFFFFFFFF, a);
        Render2D.text(ctx, "§l" + label, x + (w - Render2D.boldWidth(label)) / 2, y + (h - 8) / 2 + 1, tc);
    }
}
