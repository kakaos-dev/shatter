package dev.shatter.modules.client;

import dev.shatter.module.Category;
import dev.shatter.module.Module;
import dev.shatter.render.Theme;
import dev.shatter.setting.BoolSetting;
import dev.shatter.setting.ColorSetting;

/** Always-on settings for the look of SHATTER. */
public class InterfaceModule extends Module {
    private static final boolean P = dev.shatter.module.ModuleManager.PAID;
    public final dev.shatter.setting.ModeSetting theme = P
        ? mode("Theme", "Color theme", "Amethyst", "Amethyst", "Crimson", "Ocean", "Mint", "Custom", "Rainbow", "Sakura", "Gold", "Void", "Toxic")
        : mode("Theme", "Color theme", "Amethyst", "Amethyst", "Crimson", "Ocean", "Mint", "Custom");
    public final dev.shatter.setting.NumberSetting rainbowSpeed = number("Rainbow Speed", "How fast the Rainbow theme cycles", 1, 0.2, 5, 0.1).visibleWhen(() -> P && this.theme.is("Rainbow"));
    public final ColorSetting accent1 = color("Accent 1", "First gradient color (Custom theme)", Theme.DEFAULT_ACCENT1).visibleWhen(() -> this.theme.is("Custom"));
    public final ColorSetting accent2 = color("Accent 2", "Second gradient color (Custom theme)", Theme.DEFAULT_ACCENT2).visibleWhen(() -> this.theme.is("Custom"));
    public final BoolSetting animations = bool("Animations", "Smooth GUI animations", true);
    public final dev.shatter.setting.ModeSetting font = mode("Font", "Smooth = sharp modern font. Minecraft = pixel font", "Smooth", "Smooth", "Minecraft");
    public final BoolSetting menuStyle = bool("Menu Style", "SHATTER look for Singleplayer, Multiplayer and Options", true);
    public final BoolSetting particles = bool("Particles", "Floating light particles in menus", true);
    public final dev.shatter.setting.NumberSetting guiScale = number("GUI Scale", "Size of the ClickGUI", 1.0, 0.6, 1.6, 0.05);
    public final BoolSetting blur = bool("GUI Dim", "Darken the game behind the ClickGUI", true);
    { if (P) section("PREMIUM"); }
    public final BoolSetting customPanel = bool("Custom Panels", "Your own panel color (Premium)", false).visibleWhen(() -> P);
    public final ColorSetting panelColor = color("Panel Color", "Color of the GUI panels", 0xFF100F1C).visibleWhen(() -> P && this.customPanel.get());
    public final dev.shatter.setting.NumberSetting panelOpacity = number("Panel Opacity", "How see-through the panels are", 0.93, 0.3, 1, 0.01).visibleWhen(() -> P);

    public InterfaceModule() {
        super("Interface", "Colors and menu options", Category.CLIENT);
        setEnabledSilently(true);
    }

    public int[] colors() {
        return switch (theme.get()) {
            case "Crimson" -> new int[]{0xFFFF4D6D, 0xFFFF9E57};
            case "Ocean" -> new int[]{0xFF3FA9FF, 0xFF48E5C2};
            case "Mint" -> new int[]{0xFF5CFFB0, 0xFFC6FF6B};
            case "Custom" -> new int[]{accent1.get() | 0xFF000000, accent2.get() | 0xFF000000};
            case "Sakura" -> new int[]{0xFFFF9EC7, 0xFFFFD6E8};
            case "Gold" -> new int[]{0xFFFFC14D, 0xFFFF7A3D};
            case "Void" -> new int[]{0xFF6A5CFF, 0xFF1DE9FF};
            case "Toxic" -> new int[]{0xFF7CFF4D, 0xFF00C2A8};
            case "Rainbow" -> {
                float t = (System.currentTimeMillis() % (long) (6000 / rainbowSpeed.get())) / (float) (6000 / rainbowSpeed.get());
                yield new int[]{java.awt.Color.HSBtoRGB(t, 0.6f, 1f), java.awt.Color.HSBtoRGB((t + 0.15f) % 1f, 0.6f, 1f)};
            }
            default -> new int[]{Theme.DEFAULT_ACCENT1, Theme.DEFAULT_ACCENT2};
        };
    }

    /** Panel body / header colors (Premium can change them). */
    public int[] panel() {
        int base = P && customPanel.get() ? panelColor.get() : 0x100F1C;
        int a = (int) ((P ? panelOpacity.get() : 0.93) * 255);
        int header = dev.shatter.render.Render2D.lerpColor(base | 0xFF000000, 0xFFFFFFFF, 0.04f);
        return new int[]{(a << 24) | (base & 0xFFFFFF), (Math.min(255, a + 10) << 24) | (header & 0xFFFFFF)};
    }

    @Override public boolean isToggleable() { return false; }
    @Override public boolean showInArrayList() { return false; }
    @Override public void setEnabled(boolean value) { /* always on */ }
}
