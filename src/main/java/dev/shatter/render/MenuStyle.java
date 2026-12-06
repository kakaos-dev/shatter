package dev.shatter.render;

import dev.shatter.Shatter;
import dev.shatter.modules.client.InterfaceModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.TitleScreen;

/** SHATTER look for vanilla menus (Singleplayer, Multiplayer, Options...) while you are not in a world. */
public final class MenuStyle {
    private static final Particles PARTICLES = new Particles(60);

    private MenuStyle() {}

    public static boolean active() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world != null || mc.currentScreen instanceof TitleScreen) return false;
        InterfaceModule m = Shatter.modules() == null ? null : Shatter.modules().get(InterfaceModule.class);
        return m != null && m.menuStyle.get();
    }

    public static void background(DrawContext ctx, int w, int h) {
        Render2D.vGradient(ctx, 0, 0, w, h, 0xFF0A0A10, 0xFF0E0C16);
        Render2D.glow(ctx, w * 0.82f, h * 1.05f, h * 0.75f, Theme.withAlpha(Theme.accent2(), 0x38));
        Render2D.glow(ctx, w * 0.1f, -h * 0.15f, h * 0.6f, Theme.withAlpha(Theme.accent1(), 0x2A));
        PARTICLES.render(ctx, w, h, 1f);
    }

    public static void button(DrawContext ctx, int x, int y, int w, int h, boolean active, boolean hovered, float alpha) {
        int a = (int) (255 * Math.max(0, Math.min(1, alpha)));
        float r = Math.min(6, h / 2f);
        if (!active) {
            Render2D.roundRect(ctx, x, y, w, h, r, Theme.withAlpha(0x15141F, (int) (a * 0.75f)));
            Render2D.roundOutline(ctx, x, y, w, h, r, Theme.withAlpha(0xFFFFFF, a / 12));
            return;
        }
        if (hovered) {
            Render2D.softShadow(ctx, x, y, w, h, 6, Theme.withAlpha(Theme.accent2(), a / 3));
            Render2D.gradientRoundRect(ctx, x, y, w, h, r,
                    Theme.withAlpha(Render2D.lerpColor(0xFF1A1730, Theme.accent1(), 0.75f), a),
                    Theme.withAlpha(Render2D.lerpColor(0xFF1A1730, Theme.accent2(), 0.75f), a));
            Render2D.roundOutline(ctx, x, y, w, h, r, Theme.withAlpha(0xFFFFFF, a / 3));
        } else {
            Render2D.roundRect(ctx, x, y, w, h, r, Theme.withAlpha(0x17152A, (int) (a * 0.92f)));
            Render2D.roundOutline(ctx, x, y, w, h, r, Theme.withAlpha(Render2D.lerpColor(0xFFFFFFFF, Theme.accent1(), 0.5f), a / 5));
        }
    }

    public static void textField(DrawContext ctx, int x, int y, int w, int h, boolean focused) {
        if (focused) Render2D.softShadow(ctx, x, y, w, h, 5, Theme.withAlpha(Theme.accent1(), 0x60));
        Render2D.roundRect(ctx, x, y, w, h, 5, 0xF0100E1C);
        Render2D.roundOutline(ctx, x, y, w, h, 5, focused ? Theme.withAlpha(Theme.accent1(), 0xE0) : 0x40FFFFFF);
    }

    public static void listBackground(DrawContext ctx, int x, int y, int w, int h) {
        Render2D.rect(ctx, x, y, x + w, y + h, 0x60080710);
    }

    public static void separators(DrawContext ctx, int x, int top, int bottom, int w) {
        Render2D.hGradientF(ctx, x, top - 1, x + w / 2f, top, Theme.withAlpha(Theme.accent1(), 0), Theme.withAlpha(Theme.accent1(), 0x90));
        Render2D.hGradientF(ctx, x + w / 2f, top - 1, x + w, top, Theme.withAlpha(Theme.accent2(), 0x90), Theme.withAlpha(Theme.accent2(), 0));
        Render2D.hGradientF(ctx, x, bottom, x + w / 2f, bottom + 1, Theme.withAlpha(Theme.accent1(), 0), Theme.withAlpha(Theme.accent1(), 0x90));
        Render2D.hGradientF(ctx, x + w / 2f, bottom, x + w, bottom + 1, Theme.withAlpha(Theme.accent2(), 0x90), Theme.withAlpha(Theme.accent2(), 0));
    }

    public static void selection(DrawContext ctx, int x, int y, int w, int h, boolean focused) {
        Render2D.roundRect(ctx, x, y, w, h, 5, Theme.withAlpha(Theme.accent1(), focused ? 0x30 : 0x18));
        Render2D.roundOutline(ctx, x, y, w, h, 5, Theme.withAlpha(Theme.accent1(), focused ? 0xD0 : 0x60));
    }
}
