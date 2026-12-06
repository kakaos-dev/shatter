package dev.shatter.gui.menu;

import dev.shatter.Shatter;
import dev.shatter.render.Render2D;
import dev.shatter.render.Textures;
import dev.shatter.render.Theme;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerWarningScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Minimalist, left-aligned SHATTER main menu with the glowing shard. */
public class ShatterMenuScreen extends Screen {
    private record Item(String label, Runnable action) {}

    private final List<Item> items = new ArrayList<>();
    private float[] anim = new float[0];
    private int selected = 0;
    private int[] itemY = new int[0];
    private float scale;
    private int itemX, itemH;
    private int vanillaX, vanillaY, vanillaW;
    private final long openedAt = System.currentTimeMillis();
    private final dev.shatter.render.Particles particles = new dev.shatter.render.Particles(90);

    public ShatterMenuScreen() {
        super(Text.literal("SHATTER"));
    }

    @Override
    protected void init() {
        items.clear();
        items.add(new Item("Singleplayer", () -> client.setScreen(new SelectWorldScreen(this))));
        items.add(new Item("Multiplayer", () -> client.setScreen(client.options.skipMultiplayerWarning
                ? new MultiplayerScreen(this) : new MultiplayerWarningScreen(this))));
        Screen mods = modMenuScreen();
        if (mods != null) items.add(new Item("Mods", () -> client.setScreen(modMenuScreen())));
        items.add(new Item("Options", () -> client.setScreen(new OptionsScreen(this, client.options))));
        items.add(new Item("Quit", () -> client.scheduleStop()));
        anim = new float[items.size()];
        itemY = new int[items.size()];
        selected = Math.min(selected, items.size() - 1);

        scale = Math.max(1.5f, Math.min(3.2f, height / 175f));
        itemH = (int) (height * 0.095f);
        itemX = (int) (width * 0.047f);
        int totalH = itemH * items.size();
        int top = Math.max((int) (height * 0.18f) + 24, (height - totalH) / 2 + itemH / 4);
        for (int i = 0; i < items.size(); i++) itemY[i] = top + i * itemH;
    }

    /** ModMenu support without depending on it. */
    private Screen modMenuScreen() {
        if (!FabricLoader.getInstance().isModLoaded("modmenu")) return null;
        try {
            Class<?> c = Class.forName("com.terraformersmc.modmenu.gui.ModsScreen");
            return (Screen) c.getConstructor(Screen.class).newInstance(this);
        } catch (Throwable t) {
            return null;
        }
    }

    @Override public boolean shouldCloseOnEsc() { return false; }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        Render2D.vGradient(ctx, 0, 0, width, height, 0xFF0A0A10, 0xFF0D0C14);
        // hero shard with glow, gently floating
        float t = (System.currentTimeMillis() - openedAt) / 1000f;
        int size = (int) (height * 1.05f);
        int cx = (int) (width * 0.60f), cy = (int) (height * 0.5f + Math.sin(t * 1.1) * height * 0.008);
        int fade = (int) Math.min(255, (System.currentTimeMillis() - openedAt) / 2.5);
        Render2D.texture(ctx, Textures.HERO.id(), cx - size / 2, cy - size / 2, size, size, 1024, 1024, Theme.withAlpha(0xFFFFFF, fade));
        // pulsing light behind the shard
        float pulse = 0.75f + 0.25f * (float) Math.sin(t * 1.6);
        Render2D.glow(ctx, cx, cy, size * 0.42f, Theme.withAlpha(Theme.accent2(), (int) (0x38 * pulse * fade / 255f)));
        // left side darkening so the menu text stays readable
        Render2D.hGradient(ctx, 0, 0, (int) (width * 0.45f), height, 0xC00A0A10, 0x000A0A10);
        particles.render(ctx, width, height, Math.min(1f, fade / 255f));
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        // top-left logo
        int lx = itemX, ly = (int) (height * 0.075f);
        boolean smooth = Render2D.smooth();
        int logoS = smooth ? 22 : (int) (8 * scale * 1.15f);
        Render2D.glow(ctx, lx + logoS / 2f, ly + logoS / 2f, logoS * 1.3f, Theme.withAlpha(Theme.accent2(), 0x70));
        Render2D.texture(ctx, Textures.LOGO_OUTLINE.id(), lx, ly, logoS, logoS, 64, 64, 0xFFFFFFFF);
        if (smooth) {
            var f = dev.shatter.render.font.Fonts.LOGO_BIG;
            float ty = ly + logoS / 2f - f.capHeight() / 2f - 0.5f;
            float lw = Render2D.gradientWidth(f, "SHATTER", 3f);
            for (int g = 0; g < 4; g++) Render2D.glow(ctx, lx + logoS + 10 + lw * (g + 0.5f) / 4, ty + f.capHeight() / 2, f.capHeight() * 1.6f, Theme.withAlpha(Theme.accent2(), 0x22));
            f.drawGlow(ctx, "SHATTER", lx + logoS + 10, ty, Theme.withAlpha(Theme.accent2(), 0xA0), 1f);
            Render2D.gradientText(ctx, f, "SHATTER", lx + logoS + 10, ty, true, false, 3f, 0xFFD9CCFF, Theme.accent2());
        } else {
            var m0 = ctx.getMatrices();
            float ls = scale * 0.85f;
            m0.pushMatrix();
            m0.translate(lx + logoS + 8, ly + (logoS - 8 * ls) / 2f + 1);
            m0.scale(ls, ls);
            Render2D.gradientText(ctx, "SHATTER", 0, 0, true, false, 3, 0xFFB59CFF, Theme.accent2());
            m0.popMatrix();
        }

        // vanilla menu link (top-right)
        String van = "Vanilla menu \u00BB";
        vanillaW = Render2D.width(van);
        vanillaX = width - vanillaW - 12;
        vanillaY = (int) (height * 0.06f);
        boolean vh = Render2D.hovered(mx, my, vanillaX - 3, vanillaY - 3, vanillaW + 6, 15);
        Render2D.text(ctx, van, vanillaX, vanillaY, vh ? 0xFFE2D9FF : 0xFF8A84A6);
        if (vh) Render2D.rect(ctx, vanillaX, vanillaY + 10, vanillaX + vanillaW, vanillaY + 11, 0x80E2D9FF);

        // menu items
        int hovered = -1;
        for (int i = 0; i < items.size(); i++) if (Render2D.hovered(mx, my, itemX - 6, itemY[i] - 4, width * 0.4f, itemH - 2)) hovered = i;
        if (hovered != -1 && (mx != lastMx || my != lastMy)) selected = hovered;
        lastMx = mx;
        lastMy = my;
        for (int i = 0; i < items.size(); i++) {
            anim[i] = Render2D.approach(anim[i], i == selected ? 1f : 0f, Math.min(1f, delta * 0.35f + 0.08f));
            float a = anim[i];
            int y = itemY[i];
            int textH = (int) (8 * scale);
            // accent bar
            if (a > 0.02f) Render2D.vGradient(ctx, itemX, y - 2, itemX + 2, y + textH + 2, Theme.withAlpha(Theme.accent1(), (int) (255 * a)), Theme.withAlpha(Theme.accent2(), (int) (255 * a)));
            // number
            String num = String.format(Locale.ROOT, "%02d", i + 1);
            int numColor = Render2D.lerpColor(0xFF4E4A63, 0xFFC9B8FF, a);
            Render2D.text(ctx, "§l" + num, itemX + 12, y + (textH - 8) / 2 + 1, numColor);
            // gem
            int gx = itemX + 32;
            if (a > 0.02f) {
                int gs = (int) (10 + 2 * a);
                Render2D.texture(ctx, Textures.GEM.id(), gx, y + (textH - gs) / 2, gs, gs, 48, 48, Theme.withAlpha(0xFFFFFF, (int) (255 * a)));
            }
            // label
            int color = Render2D.lerpColor(0xFF6A6682, 0xFFFFFFFF, a);
            float lxp = gx + 18 + 6 * a;
            if (smooth) {
                var mf = dev.shatter.render.font.Fonts.MENU;
                float my2 = y + textH / 2f - mf.capHeight() / 2f;
                if (a > 0.02f) {
                    Render2D.glow(ctx, lxp + mf.width(items.get(i).label) * 0.4f, y + textH / 2f, textH * 2.2f, Theme.withAlpha(Theme.accent1(), (int) (0x30 * a)));
                    mf.drawGlow(ctx, items.get(i).label, lxp, my2, Theme.withAlpha(Theme.accent2(), (int) (0xB0 * a)), 1.6f);
                }
                mf.draw(ctx, items.get(i).label, lxp, my2, color);
            } else {
                Render2D.scaledText(ctx, Text.literal(items.get(i).label).formatted(Formatting.BOLD), lxp, y, scale, color, false);
            }
        }

        // footer
        int fy = height - (int) (height * 0.11f);
        String user = dev.shatter.modules.misc.NameProtect.protect(client.getSession().getUsername());
        int fx = itemX + Render2D.text(ctx, "Playing as ", itemX, fy, 0xFFCFC9E6);
        fx += Render2D.text(ctx, "§l" + user, fx, fy, 0xFFFFFFFF);
        Render2D.text(ctx, " · Free", fx, fy, 0xFFCFC9E6);
        String ver = "SHATTER CLIENT " + Shatter.VERSION + " · MC " + SharedConstants.getGameVersion().name() + " · BY " + Shatter.AUTHOR.toUpperCase();
        spaced(ctx, ver, itemX, fy + 14, 0xFF6A6682);
        String legal = "Not an official Minecraft product";
        Render2D.text(ctx, legal, width - Render2D.width(legal) - 8, height - 14, 0xFF4E4A63);
    }

    private int lastMx = -1, lastMy = -1;

    private static void spaced(DrawContext ctx, String s, int x, int y, int color) {
        for (char c : s.toCharArray()) x += Render2D.text(ctx, String.valueOf(c), x, y, color) + 1;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        if (click.button() == 0) {
            if (Render2D.hovered(mx, my, vanillaX - 3, vanillaY - 3, vanillaW + 6, 15)) {
                Shatter.config().setCustomMainMenu(false);
                client.setScreen(new TitleScreen());
                return true;
            }
            for (int i = 0; i < items.size(); i++) {
                if (Render2D.hovered(mx, my, itemX - 6, itemY[i] - 4, width * 0.4f, itemH - 2)) {
                    selected = i;
                    items.get(i).action.run();
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int k = input.key();
        if (k == GLFW.GLFW_KEY_DOWN || k == GLFW.GLFW_KEY_S) { selected = (selected + 1) % items.size(); return true; }
        if (k == GLFW.GLFW_KEY_UP || k == GLFW.GLFW_KEY_W) { selected = (selected - 1 + items.size()) % items.size(); return true; }
        if (k == GLFW.GLFW_KEY_ENTER || k == GLFW.GLFW_KEY_KP_ENTER || k == GLFW.GLFW_KEY_SPACE) { items.get(selected).action.run(); return true; }
        return super.keyPressed(input);
    }
}
