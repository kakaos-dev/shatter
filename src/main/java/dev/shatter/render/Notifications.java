package dev.shatter.render;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;

/** Small toast messages in the bottom-right corner. */
public final class Notifications {
    private static final long DURATION = 2600;
    private static final List<Entry> entries = new ArrayList<>();

    private record Entry(String text, long time) {}

    private Notifications() {}

    public static void push(String text) {
        synchronized (entries) {
            entries.add(new Entry(text, System.currentTimeMillis()));
            while (entries.size() > 5) entries.remove(0);
        }
    }

    public static void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        int sw = mc.getWindow().getScaledWidth(), sh = mc.getWindow().getScaledHeight();
        long now = System.currentTimeMillis();
        synchronized (entries) {
            entries.removeIf(e -> now - e.time > DURATION);
            int y = sh - 34;
            for (int i = entries.size() - 1; i >= 0; i--) {
                Entry e = entries.get(i);
                long age = now - e.time;
                float a = age < 150 ? age / 150f : age > DURATION - 300 ? (DURATION - age) / 300f : 1f;
                int w = Render2D.width(e.text) + 16;
                int x = sw - w - 6 + (int) ((1 - a) * 20);
                Render2D.roundRect(ctx, x, y, w, 16, 4, Theme.withAlpha(0xFF14121F, (int) (230 * a)));
                Render2D.hGradient(ctx, x, y + 15, x + w, y + 16, Theme.withAlpha(Theme.accent1(), (int) (255 * a)), Theme.withAlpha(Theme.accent2(), (int) (255 * a)));
                if (a > 0.1f) Render2D.text(ctx, e.text, x + 8, y + 4, Theme.withAlpha(0xFFFFFF, (int) (255 * a)));
                y -= 20;
            }
        }
    }
}
