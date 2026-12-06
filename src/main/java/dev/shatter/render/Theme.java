package dev.shatter.render;

import dev.shatter.Shatter;
import dev.shatter.modules.client.InterfaceModule;

/** Brand colors. Accent colors can be changed in Client > Interface. */
public final class Theme {
    public static final int BACKGROUND = 0xFF0B0C11;
    public static final int PANEL = 0xEE100F1C;
    public static final int PANEL_HEADER = 0xF6161427;
    public static final int ROW_HOVER = 0x22FFFFFF;
    public static final int TEXT = 0xFFFFFFFF;
    public static final int TEXT_DIM = 0xFF8C8AA3;
    public static final int TEXT_MUTED = 0xFF5D5B72;
    public static final int BORDER = 0x40FFFFFF;
    public static final int DEFAULT_ACCENT1 = 0xFF8B74FF;
    public static final int DEFAULT_ACCENT2 = 0xFFD14BFF;

    private Theme() {}

    public static int accent1() {
        InterfaceModule m = Shatter.modules() == null ? null : Shatter.modules().get(InterfaceModule.class);
        return m == null ? DEFAULT_ACCENT1 : m.colors()[0];
    }

    public static int accent2() {
        InterfaceModule m = Shatter.modules() == null ? null : Shatter.modules().get(InterfaceModule.class);
        return m == null ? DEFAULT_ACCENT2 : m.colors()[1];
    }

    /** Accent gradient color at t (0..1). */
    public static int accent(float t) { return Render2D.lerpColor(accent1(), accent2(), t); }

    /** Animated wave along the gradient, used for text and bars. */
    public static int wave(float offset) {
        double time = (System.currentTimeMillis() % 4000L) / 4000.0;
        float t = (float) (0.5 + 0.5 * Math.sin((time + offset) * Math.PI * 2));
        return accent(t);
    }

    public static String name() {
        InterfaceModule m = Shatter.modules() == null ? null : Shatter.modules().get(InterfaceModule.class);
        return m == null ? "Amethyst" : m.theme.get();
    }

    public static boolean particles() {
        InterfaceModule m = Shatter.modules() == null ? null : Shatter.modules().get(InterfaceModule.class);
        return m == null || m.particles.get();
    }

    public static float guiScale() {
        InterfaceModule m = Shatter.modules() == null ? null : Shatter.modules().get(InterfaceModule.class);
        return m == null ? 1f : m.guiScale.getFloat();
    }

    public static boolean animations() {
        InterfaceModule m = Shatter.modules() == null ? null : Shatter.modules().get(InterfaceModule.class);
        return m == null || m.animations.get();
    }

    public static int panel() { InterfaceModule m = Shatter.modules() == null ? null : Shatter.modules().get(InterfaceModule.class); return m == null ? PANEL : m.panel()[0]; }
    public static int panelHeader() { InterfaceModule m = Shatter.modules() == null ? null : Shatter.modules().get(InterfaceModule.class); return m == null ? PANEL_HEADER : m.panel()[1]; }

    public static int withAlpha(int color, int alpha) { return (color & 0x00FFFFFF) | (Math.max(0, Math.min(255, alpha)) << 24); }
}
