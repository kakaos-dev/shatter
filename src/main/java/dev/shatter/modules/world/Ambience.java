package dev.shatter.modules.world;

import dev.shatter.Shatter;
import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.render.Render2D;
import dev.shatter.render.Theme;
import dev.shatter.setting.BoolSetting;
import dev.shatter.setting.ColorSetting;
import dev.shatter.setting.ModeSetting;
import dev.shatter.setting.NumberSetting;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributes;

/**
 * Ambience: paints the sky, fog and clouds (client side only).
 * Theme = SHATTER purple, Aurora = slowly shifting colors, Custom = your own colors.
 * Day and night still work (colors get darker at night) unless you turn that off.
 */
public class Ambience extends Module {
    private final ModeSetting style = mode("Style", "Theme = SHATTER colors, Aurora = slowly changing, Custom = pick colors", "Theme", "Theme", "Aurora", "Sunset", "Custom");
    private final ColorSetting skyColor = color("Sky Color", "Custom sky color", 0xFF2A1B4D).visibleWhen(() -> style().equals("Custom"));
    private final ColorSetting fogColor = color("Fog Color", "Custom fog / horizon color", 0xFF8B74FF).visibleWhen(() -> style().equals("Custom"));
    private final BoolSetting dayNight = bool("Day/Night", "Darker colors at night like vanilla", true);
    private final BoolSetting clouds = bool("Tint Clouds", "Clouds take the fog color", true);
    private final NumberSetting stars = number("Stars", "Star brightness (0 = vanilla)", 0.6, 0, 1, 0.05);
    private final BoolSetting noFog = bool("No Fog", "See much further (removes distance fog)", false);
    private final NumberSetting speed = number("Aurora Speed", "How fast Aurora changes colors", 1, 0.2, 5, 0.1).visibleWhen(() -> style().equals("Aurora"));

    public Ambience() { super("Ambience", "Custom sky, fog and cloud colors", Category.WORLD); }

    private String style() { return style.get(); }

    public static Ambience get() { return Shatter.modules() == null ? null : Shatter.modules().get(Ambience.class); }

    private int[] colors() {
        switch (style.get()) {
            case "Custom": return new int[]{skyColor.get(), fogColor.get()};
            case "Sunset": return new int[]{0xFF3B1E5E, 0xFFFF7A59};
            case "Aurora": {
                double t = System.currentTimeMillis() / 1000.0 * speed.get() * 0.15;
                float a = (float) (Math.sin(t) * 0.5 + 0.5), b = (float) (Math.sin(t * 0.7 + 2) * 0.5 + 0.5);
                int sky = Render2D.lerpColor(0xFF1B1446, 0xFF0E3A4F, a);
                int fog = Render2D.lerpColor(0xFF8B74FF, 0xFF3EF2C0, b);
                return new int[]{sky, fog};
            }
            default: return new int[]{Render2D.lerpColor(0xFF120A26, Theme.accent1(), 0.35f), Render2D.lerpColor(Theme.accent1(), 0xFF2A1A48, 0.35f)};
        }
    }

    /** Factor 0..1: how bright vanilla's value is (night = dark). */
    private static float brightness(Object vanilla) {
        if (!(vanilla instanceof Integer v)) return 1f;
        int r = (v >> 16) & 0xFF, g = (v >> 8) & 0xFF, b = v & 0xFF;
        return Math.min(1f, Math.max(r, Math.max(g, b)) / 255f * 1.15f);
    }

    private static int scale(int color, float f) {
        int r = (int) (((color >> 16) & 0xFF) * f), g = (int) (((color >> 8) & 0xFF) * f), b = (int) ((color & 0xFF) * f);
        return (color & 0xFF000000) | (r << 16) | (g << 8) | b;
    }

    private static int keepAlpha(Object vanilla, int rgb) {
        int a = vanilla instanceof Integer v ? v & 0xFF000000 : 0xFF000000;
        return a | (rgb & 0xFFFFFF);
    }

    /** Called from the attribute interpolator mixin. Returns the replacement value or null. */
    public Object override(EnvironmentAttribute<?> attr, Object vanilla) {
        if (!isEnabled()) return null;
        if (attr == EnvironmentAttributes.SKY_COLOR_VISUAL) {
            int c = colors()[0];
            return keepAlpha(vanilla, dayNight.get() ? scale(c, brightness(vanilla)) : c);
        }
        if (attr == EnvironmentAttributes.FOG_COLOR_VISUAL) {
            int c = colors()[1];
            return keepAlpha(vanilla, dayNight.get() ? scale(c, Math.max(0.12f, brightness(vanilla))) : c);
        }
        if (attr == EnvironmentAttributes.CLOUD_COLOR_VISUAL && clouds.get() && vanilla instanceof Integer v) {
            int c = Render2D.lerpColor(0xFFFFFFFF, colors()[1], 0.45f);
            if (dayNight.get()) c = scale(c, brightness(v | 0xFF000000));
            return (v & 0xFF000000) | (c & 0xFFFFFF);
        }
        if (attr == EnvironmentAttributes.SUNRISE_SUNSET_COLOR_VISUAL && vanilla instanceof Integer v) {
            return (v & 0xFF000000) | (colors()[1] & 0xFFFFFF);
        }
        if (attr == EnvironmentAttributes.STAR_BRIGHTNESS_VISUAL && stars.get() > 0 && vanilla instanceof Float f) {
            return Math.max(f, stars.get().floatValue());
        }
        if (noFog.get() && (attr == EnvironmentAttributes.FOG_START_DISTANCE_VISUAL || attr == EnvironmentAttributes.FOG_END_DISTANCE_VISUAL)) {
            return attr == EnvironmentAttributes.FOG_START_DISTANCE_VISUAL ? 1000f : 2000f;
        }
        return null;
    }
}
