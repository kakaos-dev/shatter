package dev.shatter.render;

import net.minecraft.client.MinecraftClient;

/** Frame-rate independent smoothing: same speed at 30 fps and 300 fps. */
public final class Anim {
    private Anim() {}

    /** Seconds since last frame (clamped). */
    public static float dt() {
        float ticks = MinecraftClient.getInstance().getRenderTickCounter().getDynamicDeltaTicks();
        return Math.max(0f, Math.min(0.1f, ticks / 20f));
    }

    /** Moves current toward target. rate ~ 10 = fast, 20 = snappy. */
    public static float smooth(float current, float target, float rate) {
        float k = 1f - (float) Math.exp(-rate * dt());
        float v = current + (target - current) * k;
        return Math.abs(target - v) < 0.002f ? target : v;
    }

    public static double smooth(double current, double target, float rate) {
        double k = 1.0 - Math.exp(-rate * dt());
        double v = current + (target - current) * k;
        return Math.abs(target - v) < 0.01 ? target : v;
    }

    public static float easeOutCubic(float t) {
        t = Math.max(0, Math.min(1, t));
        float f = 1 - t;
        return 1 - f * f * f;
    }

    public static float easeOutBack(float t) {
        t = Math.max(0, Math.min(1, t));
        float c1 = 1.4f, c3 = c1 + 1;
        return 1 + c3 * (float) Math.pow(t - 1, 3) + c1 * (float) Math.pow(t - 1, 2);
    }
}
